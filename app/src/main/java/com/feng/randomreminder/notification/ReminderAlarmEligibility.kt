package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity

object ReminderAlarmEligibility {
    fun shouldShowNotification(
        reminder: ReminderEntity?,
        plan: ReminderPlanEntity?,
        reminderId: String,
        planId: String,
        isSnoozeAlarm: Boolean = false
    ): Boolean {
        if (reminder == null || plan == null) return false
        if (reminder.id != reminderId || plan.id != planId) return false
        if (plan.reminderId != reminderId) return false
        if (!reminder.enabled || reminder.deletedAt != null) return false
        return if (isSnoozeAlarm) {
            plan.status == ReminderPlanStatus.SNOOZED ||
                plan.status == ReminderPlanStatus.TRIGGERED
        } else {
            plan.status == ReminderPlanStatus.PENDING
        }
    }
}
