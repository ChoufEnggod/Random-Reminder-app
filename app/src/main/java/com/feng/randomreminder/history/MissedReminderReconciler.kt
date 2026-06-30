package com.feng.randomreminder.history

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.NotificationLogRecord

class MissedReminderReconciler(
    private val getTodayPlans: suspend () -> List<ReminderPlanEntity>,
    private val getLogs: suspend () -> List<NotificationLogRecord>,
    private val getReminder: suspend (String) -> ReminderEntity?,
    private val recordMissed: suspend (ReminderEntity, ReminderPlanEntity, Long) -> Unit,
    private val markPlanSkipped: suspend (String, Long) -> Unit,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun reconcile(
        overdueGraceMillis: Long = 0L
    ): MissedReminderReconcileResult {
        val nowMillis = clock()
        val logsByPlanId = getLogs()
            .asSequence()
            .filter { it.planId != null }
            .groupBy { it.planId!! }
        var recordedCount = 0
        var skippedCount = 0

        getTodayPlans()
            .distinctBy { it.id }
            .filter {
                it.status == ReminderPlanStatus.PENDING ||
                    it.status == ReminderPlanStatus.TRIGGERED
            }
            .filter { it.triggerAtMillis <= nowMillis - overdueGraceMillis }
            .forEach { plan ->
                val reminder = getReminder(plan.reminderId)
                if (reminder == null || !reminder.enabled || reminder.deletedAt != null) {
                    skippedCount += 1
                    return@forEach
                }

                val planLogs = logsByPlanId[plan.id].orEmpty()
                if (
                    planLogs.any { it.action == NotificationLogAction.COMPLETED } ||
                    planLogs.any { it.action == NotificationLogAction.SKIPPED } ||
                    planLogs.any { it.action == NotificationLogAction.SNOOZED } ||
                    planLogs.any { it.action == NotificationLogAction.MISSED }
                ) {
                    skippedCount += 1
                    return@forEach
                }

                recordMissed(reminder, plan, nowMillis)
                markPlanSkipped(plan.id, nowMillis)
                recordedCount += 1
            }

        return MissedReminderReconcileResult(
            recordedCount = recordedCount,
            skippedCount = skippedCount
        )
    }
}

data class MissedReminderReconcileResult(
    val recordedCount: Int,
    val skippedCount: Int
)
