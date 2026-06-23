package com.feng.randomreminder.notification

import android.content.Context

data class ReminderPermissionState(
    val notificationPermissionGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val reminderChannelEnabled: Boolean
) {
    val isReady: Boolean
        get() = notificationPermissionGranted && exactAlarmGranted && reminderChannelEnabled

    val needsNotificationPermission: Boolean
        get() = !notificationPermissionGranted || !reminderChannelEnabled

    val needsExactAlarmPermission: Boolean
        get() = !exactAlarmGranted
}

object ReminderPermissionChecker {
    fun check(context: Context): ReminderPermissionState =
        ReminderPermissionState(
            notificationPermissionGranted = NotificationPermissionCompat.hasNotificationPermission(context),
            exactAlarmGranted = NotificationPermissionCompat.canScheduleExactAlarms(context),
            reminderChannelEnabled = NotificationPermissionCompat.isReminderChannelEnabled(context)
        )
}
