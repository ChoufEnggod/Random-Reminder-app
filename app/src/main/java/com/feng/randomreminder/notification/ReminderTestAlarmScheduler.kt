package com.feng.randomreminder.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object ReminderTestAlarmScheduler {
    private const val TestReminderId = "diagnostic-test-alarm"

    fun scheduleOneMinuteTestAlarm(context: Context): Boolean {
        val appContext = context.applicationContext
        ReminderNotificationChannels.createReminderChannel(appContext)

        val triggerAtMillis = System.currentTimeMillis() + 60_000L
        val planId = "diagnostic-test-${triggerAtMillis}"
        val requestCode = ReminderNotificationConfig.requestCodeForPlan(planId)
        val notificationAllowed = NotificationPermissionCompat.hasNotificationPermission(appContext)
        val channelAllowed = NotificationPermissionCompat.isReminderChannelEnabled(appContext)
        val exactAlarmAllowed = NotificationPermissionCompat.canScheduleExactAlarms(appContext)
        val alarmApi = alarmApiName()
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)
            ?: return record(
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                alarmApi = "none",
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = false,
                skipReason = "alarm_manager_missing"
            )

        if (!notificationAllowed) {
            return record(
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                alarmApi = "none",
                notificationAllowed = false,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = false,
                skipReason = "notification_permission_denied"
            )
        }
        if (!channelAllowed) {
            return record(
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                alarmApi = "none",
                notificationAllowed = notificationAllowed,
                channelAllowed = false,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = false,
                skipReason = "channel_disabled"
            )
        }
        if (!exactAlarmAllowed) {
            return record(
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                alarmApi = "none",
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = false,
                registered = false,
                skipReason = "exact_alarm_denied"
            )
        }

        val alarmIntent = Intent(appContext, ReminderAlarmReceiver::class.java)
            .putExtra(ReminderNotificationConfig.ExtraIsTestAlarm, true)
            .putExtra(ReminderNotificationConfig.ExtraReminderId, TestReminderId)
            .putExtra(ReminderNotificationConfig.ExtraPlanId, planId)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        val alarmPendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            appContext,
            requestCode,
            Intent(appContext, com.example.randomreminder.MainActivity::class.java)
                .putExtra(ReminderNotificationConfig.ExtraReminderId, TestReminderId)
                .putExtra(ReminderNotificationConfig.ExtraPlanId, planId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    alarmPendingIntent
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    alarmPendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    alarmPendingIntent
                )
            }
            record(
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                alarmApi = alarmApi,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = true,
                skipReason = null
            )
        } catch (_: SecurityException) {
            record(
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                alarmApi = alarmApi,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = false,
                skipReason = "security_exception"
            )
        } catch (_: RuntimeException) {
            record(
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                alarmApi = alarmApi,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = false,
                skipReason = "runtime_exception"
            )
        }
    }

    private fun record(
        planId: String,
        triggerAtMillis: Long,
        requestCode: Int,
        alarmApi: String,
        notificationAllowed: Boolean,
        channelAllowed: Boolean,
        exactAlarmAllowed: Boolean,
        registered: Boolean,
        skipReason: String?
    ): Boolean {
        ReminderScheduleDiagnostics.recordAlarmRegistration(
            planId = planId,
            reminderId = TestReminderId,
            triggerAtMillis = triggerAtMillis,
            requestCode = requestCode,
            pendingIntentType = "broadcast",
            alarmApi = alarmApi,
            canScheduleExactAlarms = exactAlarmAllowed,
            notificationAllowed = notificationAllowed,
            reminderChannelAllowed = channelAllowed,
            registered = registered,
            skipReason = skipReason
        )
        return registered
    }

    private fun alarmApiName(): String =
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP -> "setAlarmClock"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> "setExactAndAllowWhileIdle"
            else -> "setExact"
        }
}
