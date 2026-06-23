package com.feng.randomreminder.history

import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.NotificationLogRecord

class MissedReminderReconciler(
    private val getTodayPendingPlans: suspend () -> List<ReminderPlanEntity>,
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
        val loggedPlanIds = getLogs().mapNotNullTo(mutableSetOf()) { it.planId }
        var recordedCount = 0
        var skippedCount = 0

        getTodayPendingPlans()
            .distinctBy { it.id }
            .filter { it.status == ReminderPlanStatus.PENDING }
            .filter { it.triggerAtMillis <= nowMillis - overdueGraceMillis }
            .forEach { plan ->
                if (plan.id in loggedPlanIds) {
                    skippedCount += 1
                    return@forEach
                }
                val reminder = getReminder(plan.reminderId)
                if (reminder == null || !reminder.enabled || reminder.deletedAt != null) {
                    skippedCount += 1
                    return@forEach
                }

                recordMissed(reminder, plan, nowMillis)
                loggedPlanIds += plan.id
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
