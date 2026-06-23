package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity

class ReminderScheduler(
    private val alarmBackend: ReminderAlarmBackend,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    fun scheduleFuturePendingPlans(plans: List<ReminderPlanEntity>): ReminderScheduleResult {
        val now = clock()
        val notificationAllowed = alarmBackend.hasNotificationPermission()
        val reminderChannelAllowed = alarmBackend.isReminderChannelEnabled()
        val exactAlarmAllowed = alarmBackend.canScheduleExactAlarms()

        var scheduledCount = 0
        val seenPlanIds = mutableSetOf<String>()

        plans.forEach { plan ->
            val isFuture = plan.triggerAtMillis > now
            val skipReason = when {
                !notificationAllowed -> ReminderScheduleSkipReason.NotificationPermissionDenied
                !reminderChannelAllowed -> ReminderScheduleSkipReason.ReminderChannelDisabled
                !exactAlarmAllowed -> ReminderScheduleSkipReason.ExactAlarmDenied
                plan.status != ReminderPlanStatus.PENDING -> ReminderScheduleSkipReason.NotPending
                !isFuture -> ReminderScheduleSkipReason.PastOrNow
                !seenPlanIds.add(plan.id) -> ReminderScheduleSkipReason.DuplicatePlan
                else -> null
            }
            val shouldSchedule = skipReason == null
            val requestCode = ReminderNotificationConfig.requestCodeForPlan(plan.id)
            val scheduled = if (shouldSchedule) {
                alarmBackend.schedule(
                    plan = plan,
                    requestCode = requestCode
                )
            } else {
                false
            }
            if (scheduled) {
                scheduledCount += 1
            }
            ReminderScheduleDiagnostics.record(
                ReminderScheduleReport(
                    planId = plan.id,
                    reminderId = plan.reminderId,
                    triggerAtMillis = plan.triggerAtMillis,
                    nowMillis = now,
                    remainingMillis = plan.triggerAtMillis - now,
                    isFuture = isFuture,
                    notificationAllowed = notificationAllowed,
                    reminderChannelAllowed = reminderChannelAllowed,
                    exactAlarmAllowed = exactAlarmAllowed,
                    requestCode = requestCode,
                    scheduled = scheduled,
                    skipReason = if (shouldSchedule && !scheduled) {
                        ReminderScheduleSkipReason.AlarmManagerScheduleFailed
                    } else {
                        skipReason
                    }
                )
            )
        }

        return ReminderScheduleResult(
            scheduledCount = scheduledCount,
            notificationAllowed = notificationAllowed,
            reminderChannelAllowed = reminderChannelAllowed,
            exactAlarmAllowed = exactAlarmAllowed
        )
    }

    fun cancelPlans(plans: List<ReminderPlanEntity>): Int {
        val uniquePlans = plans.distinctBy { it.id }
        uniquePlans.forEach { plan ->
            alarmBackend.cancel(
                plan = plan,
                requestCode = ReminderNotificationConfig.requestCodeForPlan(plan.id)
            )
        }
        return uniquePlans.size
    }
}

interface ReminderAlarmBackend {
    fun hasNotificationPermission(): Boolean
    fun isReminderChannelEnabled(): Boolean
    fun canScheduleExactAlarms(): Boolean
    fun schedule(plan: ReminderPlanEntity, requestCode: Int): Boolean
    fun cancel(plan: ReminderPlanEntity, requestCode: Int)
}

data class ReminderScheduleResult(
    val scheduledCount: Int,
    val notificationAllowed: Boolean,
    val reminderChannelAllowed: Boolean,
    val exactAlarmAllowed: Boolean
)
