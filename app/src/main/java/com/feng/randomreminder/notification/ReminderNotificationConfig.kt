package com.feng.randomreminder.notification

object ReminderNotificationConfig {
    const val ReminderChannelId = "reminder_notifications"
    const val ExtraReminderId = "extra_reminder_id"
    const val ExtraPlanId = "extra_plan_id"
    const val ExtraIsTestAlarm = "extra_is_test_alarm"

    fun requestCodeForPlan(planId: String): Int {
        val hash = planId.fold(17) { acc, char -> acc * 31 + char.code }
        return hash and Int.MAX_VALUE
    }
}
