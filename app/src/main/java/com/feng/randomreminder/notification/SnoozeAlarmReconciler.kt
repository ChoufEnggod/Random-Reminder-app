package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.NotificationLogRecord
import com.feng.randomreminder.data.repository.NotificationLogSnapshot

class SnoozeAlarmReconciler(
    private val getLogs: suspend () -> List<NotificationLogRecord>,
    private val getReminder: suspend (String) -> ReminderEntity?,
    private val getPlan: suspend (String) -> ReminderPlanEntity?,
    private val snoozeScheduler: ReminderSnoozeScheduler,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun reconcile(): SnoozeReconcileResult {
        val nowMillis = clock()
        val latestLogsByPlanId = getLogs()
            .asSequence()
            .filter { it.planId != null }
            .groupBy { it.planId!! }
            .mapValues { (_, logs) ->
                logs.maxWithOrNull(
                    compareBy<NotificationLogRecord> { it.actionAtMillis ?: it.triggeredAtMillis }
                        .thenBy { it.createdAtMillis }
                )
            }

        val candidates = latestLogsByPlanId.values
            .filterNotNull()
            .filter { it.action == NotificationLogAction.SNOOZED }
        ReminderScheduleDiagnostics.recordSnoozeReconcileStart(
            activeSnoozeCount = candidates.size,
            nowMillis = nowMillis
        )

        var registeredCount = 0
        var skippedCount = 0
        candidates.forEach { log ->
            val planId = log.planId ?: return@forEach
            val snoozeUntilMillis = log.snoozeUntilMillis
            val plan = getPlan(planId)
            val reminder = getReminder(log.reminderId)
            val skipReason = when {
                snoozeUntilMillis == null -> "missing_snooze_until"
                snoozeUntilMillis <= nowMillis - OverdueGraceMillis -> "overdue_outside_grace"
                plan == null -> "plan_missing"
                plan.reminderId != log.reminderId -> "plan_reminder_mismatch"
                plan.status != ReminderPlanStatus.SNOOZED -> "plan_status_${plan.status}"
                reminder == null -> "reminder_missing"
                reminder.deletedAt != null -> "reminder_deleted"
                !reminder.enabled -> "reminder_paused"
                else -> null
            }
            if (skipReason != null) {
                skippedCount += 1
                ReminderScheduleDiagnostics.recordSnoozeReconcileItem(
                    planId = planId,
                    reminderId = log.reminderId,
                    snoozeUntilMillis = snoozeUntilMillis,
                    registered = false,
                    skipReason = skipReason
                )
                return@forEach
            }

            val registrationAtMillis = if (snoozeUntilMillis!! <= nowMillis) {
                nowMillis + ImmediateRetryDelayMillis
            } else {
                snoozeUntilMillis
            }
            val registered = snoozeScheduler.schedule(
                reminderId = log.reminderId,
                planId = planId,
                triggerAtMillis = registrationAtMillis,
                snapshot = log.toSnapshot()
            )
            if (registered) registeredCount += 1 else skippedCount += 1
            ReminderScheduleDiagnostics.recordSnoozeReconcileItem(
                planId = planId,
                reminderId = log.reminderId,
                snoozeUntilMillis = snoozeUntilMillis,
                registered = registered,
                overdueImmediateRetry = snoozeUntilMillis <= nowMillis,
                skipReason = if (registered) null else "alarm_registration_failed"
            )
        }

        return SnoozeReconcileResult(
            candidateCount = candidates.size,
            registeredCount = registeredCount,
            skippedCount = skippedCount
        )
    }

    private fun NotificationLogRecord.toSnapshot(): NotificationLogSnapshot =
        NotificationLogSnapshot(
            reminderId = reminderId,
            planId = planId,
            titleSnapshot = titleSnapshot,
            contentSnapshot = contentSnapshot,
            reminderTypeSnapshot = reminderTypeSnapshot,
            repeatRuleSnapshot = repeatRuleSnapshot,
            scheduledAtMillis = scheduledAtMillis,
            triggeredAtMillis = triggeredAtMillis
        )

    companion object {
        const val OverdueGraceMillis = 30 * 60 * 1000L
        const val ImmediateRetryDelayMillis = 1_000L
    }
}

data class SnoozeReconcileResult(
    val candidateCount: Int,
    val registeredCount: Int,
    val skippedCount: Int
)
