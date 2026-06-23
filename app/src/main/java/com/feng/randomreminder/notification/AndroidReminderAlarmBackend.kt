package com.feng.randomreminder.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity

class AndroidReminderAlarmBackend(
    private val context: Context
) : ReminderAlarmBackend {
    private val alarmManager: AlarmManager? =
        context.getSystemService(AlarmManager::class.java)

    override fun hasNotificationPermission(): Boolean =
        NotificationPermissionCompat.hasNotificationPermission(context)

    override fun isReminderChannelEnabled(): Boolean =
        NotificationPermissionCompat.isReminderChannelEnabled(context)

    override fun canScheduleExactAlarms(): Boolean =
        NotificationPermissionCompat.canScheduleExactAlarms(context)

    override fun schedule(plan: ReminderPlanEntity, requestCode: Int): Boolean {
        val notificationAllowed = hasNotificationPermission()
        val channelAllowed = isReminderChannelEnabled()
        val exactAlarmAllowed = canScheduleExactAlarms()
        val alarmManager = alarmManager ?: return plan.recordAlarmRegistration(
            requestCode = requestCode,
            notificationAllowed = notificationAllowed,
            channelAllowed = channelAllowed,
            exactAlarmAllowed = exactAlarmAllowed,
            registered = false,
            alarmApi = "none",
            skipReason = "alarm_manager_missing"
        )
        if (!notificationAllowed) return plan.recordAlarmRegistration(
            requestCode = requestCode,
            notificationAllowed = false,
            channelAllowed = channelAllowed,
            exactAlarmAllowed = exactAlarmAllowed,
            registered = false,
            alarmApi = "none",
            skipReason = "notification_permission_denied"
        )
        if (!channelAllowed) return plan.recordAlarmRegistration(
            requestCode = requestCode,
            notificationAllowed = notificationAllowed,
            channelAllowed = false,
            exactAlarmAllowed = exactAlarmAllowed,
            registered = false,
            alarmApi = "none",
            skipReason = "channel_disabled"
        )
        if (!exactAlarmAllowed) return plan.recordAlarmRegistration(
            requestCode = requestCode,
            notificationAllowed = notificationAllowed,
            channelAllowed = channelAllowed,
            exactAlarmAllowed = false,
            registered = false,
            alarmApi = "none",
            skipReason = "exact_alarm_denied"
        )

        val pendingIntent = plan.toPendingIntent(
            requestCode,
            PendingIntent.FLAG_UPDATE_CURRENT
        ) ?: return plan.recordAlarmRegistration(
            requestCode = requestCode,
            notificationAllowed = notificationAllowed,
            channelAllowed = channelAllowed,
            exactAlarmAllowed = exactAlarmAllowed,
            registered = false,
            alarmApi = "none",
            skipReason = "pending_intent_missing"
        )
        val alarmApi = alarmApiName()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    requestCode,
                    Intent(context, com.example.randomreminder.MainActivity::class.java)
                        .putExtra(ReminderNotificationConfig.ExtraReminderId, plan.reminderId)
                        .putExtra(ReminderNotificationConfig.ExtraPlanId, plan.id),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(plan.triggerAtMillis, showIntent),
                    pendingIntent
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    plan.triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    plan.triggerAtMillis,
                    pendingIntent
                )
            }
            plan.recordAlarmRegistration(
                requestCode = requestCode,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = true,
                alarmApi = alarmApi,
                skipReason = null
            )
        } catch (_: SecurityException) {
            plan.recordAlarmRegistration(
                requestCode = requestCode,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = false,
                alarmApi = alarmApi,
                skipReason = "security_exception"
            )
        } catch (_: RuntimeException) {
            plan.recordAlarmRegistration(
                requestCode = requestCode,
                notificationAllowed = notificationAllowed,
                channelAllowed = channelAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                registered = false,
                alarmApi = alarmApi,
                skipReason = "runtime_exception"
            )
        }
    }

    override fun cancel(plan: ReminderPlanEntity, requestCode: Int) {
        val alarmManager = alarmManager ?: return
        val pendingIntent = plan.toPendingIntent(
            requestCode = requestCode,
            flags = PendingIntent.FLAG_NO_CREATE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun ReminderPlanEntity.toPendingIntent(
        requestCode: Int,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .putExtra(ReminderNotificationConfig.ExtraReminderId, reminderId)
            .putExtra(ReminderNotificationConfig.ExtraPlanId, id)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)

        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ReminderPlanEntity.recordAlarmRegistration(
        requestCode: Int,
        notificationAllowed: Boolean,
        channelAllowed: Boolean,
        exactAlarmAllowed: Boolean,
        registered: Boolean,
        alarmApi: String,
        skipReason: String?
    ): Boolean {
        ReminderScheduleDiagnostics.recordAlarmRegistration(
            planId = id,
            reminderId = reminderId,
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
