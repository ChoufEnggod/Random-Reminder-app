package com.feng.randomreminder.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.feng.randomreminder.data.repository.NotificationLogSnapshot

class AndroidReminderSnoozeScheduler(
    private val context: Context
) : ReminderSnoozeScheduler {
    private val alarmManager: AlarmManager? =
        context.getSystemService(AlarmManager::class.java)

    override fun schedule(
        reminderId: String,
        planId: String,
        triggerAtMillis: Long,
        snapshot: NotificationLogSnapshot
    ): Boolean {
        val nowMillis = System.currentTimeMillis()
        val requestCode = ReminderNotificationConfig.snoozeRequestCode(planId)
        val notificationAllowed = NotificationPermissionCompat.hasNotificationPermission(context)
        val channelAllowed = NotificationPermissionCompat.isReminderChannelEnabled(context)
        val exactAlarmAllowed = NotificationPermissionCompat.canScheduleExactAlarms(context)
        ReminderScheduleDiagnostics.recordSnoozeScheduleAttempt(
            planId = planId,
            reminderId = reminderId,
            snoozeUntilMillis = triggerAtMillis,
            nowMillis = nowMillis,
            requestCode = requestCode,
            notificationAllowed = notificationAllowed,
            reminderChannelAllowed = channelAllowed,
            canScheduleExactAlarms = exactAlarmAllowed
        )

        val alarmManager = alarmManager ?: return recordSnoozeRegistration(
            reminderId = reminderId,
            planId = planId,
            triggerAtMillis = triggerAtMillis,
            requestCode = requestCode,
            notificationAllowed = notificationAllowed,
            channelAllowed = channelAllowed,
            exactAlarmAllowed = exactAlarmAllowed,
            alarmApi = "none",
            registered = false,
            skipReason = "alarm_manager_missing"
        )
        if (!notificationAllowed) return recordSnoozeRegistration(
            reminderId = reminderId,
            planId = planId,
            triggerAtMillis = triggerAtMillis,
            requestCode = requestCode,
            notificationAllowed = false,
            channelAllowed = channelAllowed,
            exactAlarmAllowed = exactAlarmAllowed,
            alarmApi = "none",
            registered = false,
            skipReason = "notification_permission_denied"
        )
        if (!channelAllowed) return recordSnoozeRegistration(
            reminderId = reminderId,
            planId = planId,
            triggerAtMillis = triggerAtMillis,
            requestCode = requestCode,
            notificationAllowed = notificationAllowed,
            channelAllowed = false,
            exactAlarmAllowed = exactAlarmAllowed,
            alarmApi = "none",
            registered = false,
            skipReason = "channel_disabled"
        )
        if (!exactAlarmAllowed) return recordSnoozeRegistration(
            reminderId = reminderId,
            planId = planId,
            triggerAtMillis = triggerAtMillis,
            requestCode = requestCode,
            notificationAllowed = notificationAllowed,
            channelAllowed = channelAllowed,
            exactAlarmAllowed = false,
            alarmApi = "none",
            registered = false,
            skipReason = "exact_alarm_denied"
        )

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ReminderAlarmReceiver::class.java)
                .putExtra(ReminderNotificationConfig.ExtraReminderId, reminderId)
                .putExtra(ReminderNotificationConfig.ExtraPlanId, planId)
                .putExtra(ReminderNotificationConfig.ExtraIsSnoozeAlarm, true)
                .putExtra(ReminderNotificationConfig.ExtraTitleSnapshot, snapshot.titleSnapshot)
                .putExtra(ReminderNotificationConfig.ExtraContentSnapshot, snapshot.contentSnapshot)
                .putExtra(ReminderNotificationConfig.ExtraReminderTypeSnapshot, snapshot.reminderTypeSnapshot)
                .putExtra(ReminderNotificationConfig.ExtraRepeatRuleSnapshot, snapshot.repeatRuleSnapshot)
                .putExtra(ReminderNotificationConfig.ExtraScheduledAtMillis, snapshot.scheduledAtMillis ?: -1L)
                .putExtra(ReminderNotificationConfig.ExtraTriggeredAtMillis, snapshot.triggeredAtMillis)
                .putExtra(ReminderNotificationConfig.ExtraSnoozeUntilMillis, triggerAtMillis)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmApi = alarmApiName()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    requestCode,
                    Intent(context, com.example.randomreminder.MainActivity::class.java)
                        .putExtra(ReminderNotificationConfig.ExtraReminderId, reminderId)
                        .putExtra(ReminderNotificationConfig.ExtraPlanId, planId),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
            recordSnoozeRegistration(
                reminderId = reminderId,
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                alarmApi = alarmApi,
                registered = true,
                skipReason = null
            )
        } catch (_: SecurityException) {
            recordSnoozeRegistration(
                reminderId = reminderId,
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                alarmApi = alarmApi,
                registered = false,
                skipReason = "security_exception"
            )
        } catch (_: RuntimeException) {
            recordSnoozeRegistration(
                reminderId = reminderId,
                planId = planId,
                triggerAtMillis = triggerAtMillis,
                requestCode = requestCode,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                alarmApi = alarmApi,
                registered = false,
                skipReason = "runtime_exception"
            )
        }
    }

    private fun recordSnoozeRegistration(
        reminderId: String,
        planId: String,
        triggerAtMillis: Long,
        requestCode: Int,
        notificationAllowed: Boolean,
        channelAllowed: Boolean,
        exactAlarmAllowed: Boolean,
        alarmApi: String,
        registered: Boolean,
        skipReason: String?
    ): Boolean {
        ReminderScheduleDiagnostics.recordSnoozeAlarmRegistration(
            planId = planId,
            reminderId = reminderId,
            snoozeUntilMillis = triggerAtMillis,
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
