package com.feng.randomreminder.notification

object ReminderNotificationConfig {
    const val ReminderChannelNormalId = "reminder_alerts_normal"
    const val ReminderChannelVibrateId = "reminder_alerts_vibrate"
    const val ReminderChannelRingingId = "reminder_alerts_ringing"
    const val ReminderChannelId = ReminderChannelNormalId
    const val ExtraReminderId = "extra_reminder_id"
    const val ExtraPlanId = "extra_plan_id"
    const val ExtraIsTestAlarm = "extra_is_test_alarm"
    const val ExtraIsSnoozeAlarm = "extra_is_snooze_alarm"
    const val ExtraTitleSnapshot = "extra_title_snapshot"
    const val ExtraContentSnapshot = "extra_content_snapshot"
    const val ExtraReminderTypeSnapshot = "extra_reminder_type_snapshot"
    const val ExtraRepeatRuleSnapshot = "extra_repeat_rule_snapshot"
    const val ExtraScheduledAtMillis = "extra_scheduled_at_millis"
    const val ExtraTriggeredAtMillis = "extra_triggered_at_millis"
    const val ExtraSnoozeUntilMillis = "extra_snooze_until_millis"

    const val ActionComplete = "com.feng.randomreminder.notification.ACTION_COMPLETE"
    const val ActionSkip = "com.feng.randomreminder.notification.ACTION_SKIP"
    const val ActionSnooze = "com.feng.randomreminder.notification.ACTION_SNOOZE_10_MINUTES"

    fun requestCodeForPlan(planId: String): Int {
        val hash = planId.fold(17) { acc, char -> acc * 31 + char.code }
        return hash and Int.MAX_VALUE
    }

    fun actionRequestCode(planId: String, action: String): Int =
        requestCodeForPlan("$planId:$action")

    fun snoozeRequestCode(planId: String): Int =
        requestCodeForPlan("$planId:snooze-alarm")
}
