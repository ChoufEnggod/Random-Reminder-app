package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity

class PendingPlanAlarmReconciler(
    private val getReminder: suspend (String) -> ReminderEntity?,
    private val registerPlan: (ReminderPlanEntity) -> PlanAlarmRegistration,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun reconcile(plans: List<ReminderPlanEntity>): PendingPlanReconcileResult {
        val nowMillis = clock()
        val candidates = plans.distinctBy { it.id }
        ReminderScheduleDiagnostics.recordPlanReconcileStart(
            pendingPlanCount = candidates.size,
            nowMillis = nowMillis
        )
        var registeredCount = 0
        var skippedCount = 0

        candidates.forEach { plan ->
            val reminder = getReminder(plan.reminderId)
            val skipReason = when {
                plan.status != ReminderPlanStatus.PENDING -> "plan_status_${plan.status}"
                plan.triggerAtMillis <= nowMillis - OverdueGraceMillis -> "overdue_outside_grace"
                reminder == null -> "reminder_missing"
                reminder.deletedAt != null -> "reminder_deleted"
                !reminder.enabled -> "reminder_paused"
                else -> null
            }
            if (skipReason != null) {
                skippedCount += 1
                ReminderScheduleDiagnostics.recordPlanReconcileItem(
                    planId = plan.id,
                    reminderId = plan.reminderId,
                    triggerAtMillis = plan.triggerAtMillis,
                    nowMillis = nowMillis,
                    registered = false,
                    skipReason = skipReason
                )
                return@forEach
            }

            val overdueImmediateRetry = plan.triggerAtMillis <= nowMillis
            val registrationPlan = if (overdueImmediateRetry) {
                plan.copy(triggerAtMillis = nowMillis + ImmediateRetryDelayMillis)
            } else {
                plan
            }
            val registration = registerPlan(registrationPlan)
            if (registration.registered) registeredCount += 1 else skippedCount += 1
            ReminderScheduleDiagnostics.recordPlanReconcileItem(
                planId = plan.id,
                reminderId = plan.reminderId,
                triggerAtMillis = plan.triggerAtMillis,
                nowMillis = nowMillis,
                registered = registration.registered,
                overdueImmediateRetry = overdueImmediateRetry,
                skipReason = registration.skipReason
            )
        }

        return PendingPlanReconcileResult(
            candidateCount = candidates.size,
            registeredCount = registeredCount,
            skippedCount = skippedCount
        )
    }

    companion object {
        const val OverdueGraceMillis = 30 * 60 * 1000L
        const val ImmediateRetryDelayMillis = 1_000L
    }
}

data class PlanAlarmRegistration(
    val registered: Boolean,
    val skipReason: String? = null
)

data class PendingPlanReconcileResult(
    val candidateCount: Int,
    val registeredCount: Int,
    val skippedCount: Int
)

internal fun ReminderScheduler.registerForReconcile(
    plan: ReminderPlanEntity
): PlanAlarmRegistration {
    val result = scheduleFuturePendingPlans(listOf(plan))
    val skipReason = when {
        result.scheduledCount > 0 -> null
        !result.notificationAllowed -> "notification_permission_denied"
        !result.reminderChannelAllowed -> "channel_disabled"
        !result.exactAlarmAllowed -> "exact_alarm_denied"
        else -> "alarm_registration_failed"
    }
    return PlanAlarmRegistration(
        registered = result.scheduledCount > 0,
        skipReason = skipReason
    )
}
