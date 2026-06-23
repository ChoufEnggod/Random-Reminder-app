package com.feng.randomreminder.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.randomreminder.MainActivity
import com.example.randomreminder.R
import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.database.AppDatabase
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.NotificationLogRepository
import com.feng.randomreminder.domain.model.AlertMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val reminderId = intent.getStringExtra(ReminderNotificationConfig.ExtraReminderId)
        val planId = intent.getStringExtra(ReminderNotificationConfig.ExtraPlanId)
        val isTestAlarm = intent.getBooleanExtra(ReminderNotificationConfig.ExtraIsTestAlarm, false)
        val isSnoozeAlarm = intent.getBooleanExtra(ReminderNotificationConfig.ExtraIsSnoozeAlarm, false)
        val snoozeUntilMillis = intent
            .takeIf { it.hasExtra(ReminderNotificationConfig.ExtraSnoozeUntilMillis) }
            ?.getLongExtra(ReminderNotificationConfig.ExtraSnoozeUntilMillis, -1L)
            ?.takeIf { it >= 0L }
        val requestCode = planId?.let {
            if (isSnoozeAlarm) {
                ReminderNotificationConfig.snoozeRequestCode(it)
            } else {
                ReminderNotificationConfig.requestCodeForPlan(it)
            }
        }
        val receivedAt = System.currentTimeMillis()
        if (isSnoozeAlarm) {
            ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                event = "received",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                snoozeUntilMillis = snoozeUntilMillis
            )
        }
        ReminderScheduleDiagnostics.recordReceiverEvent(
            event = "received",
            reminderId = reminderId,
            planId = planId,
            requestCode = requestCode,
            nowMillis = receivedAt,
            isSnoozeAlarm = isSnoozeAlarm
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (reminderId.isNullOrBlank() || planId.isNullOrBlank()) {
                    if (isSnoozeAlarm) {
                        ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                            event = "skip",
                            reminderId = reminderId,
                            planId = planId,
                            requestCode = requestCode,
                            skipReason = "missing_extras"
                        )
                    }
                    ReminderScheduleDiagnostics.recordReceiverEvent(
                        event = "skip",
                        reminderId = reminderId,
                        planId = planId,
                        requestCode = requestCode,
                        nowMillis = System.currentTimeMillis(),
                        skipReason = "missing_extras"
                    )
                    return@launch
                }
                if (isTestAlarm) {
                    showTestNotification(appContext, reminderId, planId)
                } else {
                    showReminderNotificationIfValid(appContext, reminderId, planId, isSnoozeAlarm)
                }
            } catch (error: Throwable) {
                ReminderScheduleDiagnostics.recordReceiverError(
                    error = error,
                    reminderId = reminderId,
                    planId = planId,
                    isSnoozeAlarm = isSnoozeAlarm
                )
                ReminderScheduleDiagnostics.recordReceiverEvent(
                    event = "skip",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = requestCode,
                    isSnoozeAlarm = isSnoozeAlarm,
                    skipReason = "receiver_exception_${error.javaClass.simpleName}"
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showTestNotification(
        context: Context,
        reminderId: String,
        planId: String
    ) {
        ReminderNotificationChannels.createReminderChannel(context)
        val notificationId = ReminderNotificationConfig.requestCodeForPlan(planId)
        val notificationAllowed = NotificationPermissionCompat.hasNotificationPermission(context)
        val channelAllowed = NotificationPermissionCompat.isReminderChannelEnabled(context)
        if (!notificationAllowed) {
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = notificationId,
                nowMillis = System.currentTimeMillis(),
                notificationAllowed = false,
                reminderChannelAllowed = channelAllowed,
                notificationId = notificationId,
                skipReason = "notification_permission_denied"
            )
            return
        }
        if (!channelAllowed) {
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = notificationId,
                nowMillis = System.currentTimeMillis(),
                notificationAllowed = true,
                reminderChannelAllowed = false,
                notificationId = notificationId,
                skipReason = "channel_disabled"
            )
            return
        }

        val clickIntent = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(ReminderNotificationConfig.ExtraReminderId, reminderId)
            .putExtra(ReminderNotificationConfig.ExtraPlanId, planId)
        val clickPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            clickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(
            context,
            ReminderNotificationConfig.ReminderChannelNormalId
        )
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle("测试 Alarm")
            .setContentText("这是一条通过 AlarmManager 和 BroadcastReceiver 触发的测试通知。")
            .setContentIntent(clickPendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        ReminderScheduleDiagnostics.recordReceiverEvent(
            event = "notifyAttempt",
            reminderId = reminderId,
            planId = planId,
            requestCode = notificationId,
            nowMillis = System.currentTimeMillis(),
            notificationAllowed = notificationAllowed,
            reminderChannelAllowed = channelAllowed,
            notifyCalled = false,
            notificationId = notificationId
        )
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "notifyCalled",
                reminderId = reminderId,
                planId = planId,
                requestCode = notificationId,
                nowMillis = System.currentTimeMillis(),
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                notifyCalled = true,
                notificationId = notificationId
            )
        } catch (_: SecurityException) {
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = notificationId,
                nowMillis = System.currentTimeMillis(),
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                notifyCalled = false,
                notificationId = notificationId,
                skipReason = "notify_security_exception"
            )
        } catch (_: RuntimeException) {
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = notificationId,
                nowMillis = System.currentTimeMillis(),
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                notifyCalled = false,
                notificationId = notificationId,
                skipReason = "notify_failed"
            )
        }
    }

    private suspend fun showReminderNotificationIfValid(
        context: Context,
        reminderId: String,
        planId: String,
        isSnoozeAlarm: Boolean
    ) {
        ReminderNotificationChannels.createReminderChannel(context)
        val requestCode = ReminderNotificationConfig.requestCodeForPlan(planId)
        val notificationAllowed = NotificationPermissionCompat.hasNotificationPermission(context)
        if (!notificationAllowed) {
            val channelAllowed = NotificationPermissionCompat.isReminderChannelEnabled(context)
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "skip",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId),
                    skipReason = "notification_permission_denied"
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                notificationAllowed = false,
                reminderChannelAllowed = channelAllowed,
                skipReason = "notification_permission_denied"
            )
            return
        }

        val database = AppDatabase.getInstance(context)
        val reminder = database.reminderDao().getById(reminderId) ?: run {
            val channelAllowed = NotificationPermissionCompat.isReminderChannelEnabled(context)
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "skip",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId),
                    skipReason = "reminder_missing"
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                reminderExists = false,
                skipReason = "reminder_missing"
            )
            return
        }
        val alertMode = reminder.alertMode.toAlertMode()
        val channelId = ReminderNotificationChannels.channelIdFor(alertMode)
        val channelAllowed = NotificationPermissionCompat.isReminderChannelEnabled(context, channelId)
        if (!channelAllowed) {
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "skip",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId),
                    skipReason = "channel_disabled"
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                reminderExists = true,
                reminderEnabled = reminder.enabled,
                reminderDeleted = reminder.deletedAt != null,
                notificationAllowed = true,
                reminderChannelAllowed = false,
                skipReason = "channel_disabled"
            )
            return
        }
        val plan = database.reminderPlanDao().getById(planId) ?: run {
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "skip",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId),
                    skipReason = "plan_missing"
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                reminderExists = true,
                reminderEnabled = reminder.enabled,
                reminderDeleted = reminder.deletedAt != null,
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                planExists = false,
                skipReason = "plan_missing"
            )
            return
        }
        ReminderScheduleDiagnostics.recordReceiverEvent(
            event = "validated",
            reminderId = reminderId,
            planId = planId,
            requestCode = requestCode,
            nowMillis = System.currentTimeMillis(),
            planExists = true,
            planStatus = plan.status,
            reminderExists = true,
            reminderEnabled = reminder.enabled,
            reminderDeleted = reminder.deletedAt != null,
            notificationAllowed = notificationAllowed,
            reminderChannelAllowed = channelAllowed
        )
        if (
            !ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder,
                plan = plan,
                reminderId = reminderId,
                planId = planId,
                isSnoozeAlarm = isSnoozeAlarm
            )
        ) {
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "skip",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId),
                    skipReason = "not_eligible_status_${plan.status}"
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                planExists = true,
                planStatus = plan.status,
                reminderExists = true,
                reminderEnabled = reminder.enabled,
                reminderDeleted = reminder.deletedAt != null,
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                skipReason = "not_eligible"
            )
            return
        }

        val content = reminder.content.ifBlank { "有一条提醒到时间了。" }
        val triggeredAtMillis = System.currentTimeMillis()
        val clickIntent = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(ReminderNotificationConfig.ExtraReminderId, reminderId)
            .putExtra(ReminderNotificationConfig.ExtraPlanId, planId)
        val clickPendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            clickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            context,
            channelId
        )
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(reminder.title)
            .setContentText(content)
            .setContentIntent(clickPendingIntent)
            .setAutoCancel(true)
            .setOngoing(false)
            .setDefaults(defaultsFor(alertMode))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                android.R.drawable.checkbox_on_background,
                "完成",
                actionPendingIntent(
                    context = context,
                    action = ReminderNotificationConfig.ActionComplete,
                    reminder = reminder,
                    plan = plan,
                    triggeredAtMillis = triggeredAtMillis
                )
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "跳过",
                actionPendingIntent(
                    context = context,
                    action = ReminderNotificationConfig.ActionSkip,
                    reminder = reminder,
                    plan = plan,
                    triggeredAtMillis = triggeredAtMillis
                )
            )
            .addAction(
                android.R.drawable.ic_menu_recent_history,
                "稍后 10 分钟",
                actionPendingIntent(
                    context = context,
                    action = ReminderNotificationConfig.ActionSnooze,
                    reminder = reminder,
                    plan = plan,
                    triggeredAtMillis = triggeredAtMillis
                )
            )
            .build()

        try {
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "notifyAttempt",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId)
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "notifyAttempt",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                planExists = true,
                planStatus = plan.status,
                reminderExists = true,
                reminderEnabled = reminder.enabled,
                reminderDeleted = reminder.deletedAt != null,
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                notifyCalled = false,
                notificationId = requestCode
            )
            NotificationManagerCompat.from(context).notify(requestCode, notification)
            NotificationLogRepository(database.notificationLogDao()).recordTriggered(
                reminder = reminder,
                plan = plan,
                triggeredAtMillis = triggeredAtMillis
            )
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "notifyCalled",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId)
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "notificationLogInserted=true",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                planExists = true,
                planStatus = plan.status,
                reminderExists = true,
                reminderEnabled = reminder.enabled,
                reminderDeleted = reminder.deletedAt != null,
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                notificationId = requestCode
            )
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "notifyCalled",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                planExists = true,
                planStatus = plan.status,
                reminderExists = true,
                reminderEnabled = reminder.enabled,
                reminderDeleted = reminder.deletedAt != null,
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                notifyCalled = true,
                notificationId = requestCode
            )
        } catch (_: SecurityException) {
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "skip",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId),
                    skipReason = "notify_security_exception"
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                planExists = true,
                planStatus = plan.status,
                reminderExists = true,
                reminderEnabled = reminder.enabled,
                reminderDeleted = reminder.deletedAt != null,
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                notifyCalled = false,
                notificationId = requestCode,
                skipReason = "notify_security_exception"
            )
            return
        } catch (_: RuntimeException) {
            if (isSnoozeAlarm) {
                ReminderScheduleDiagnostics.recordSnoozeReceiverEvent(
                    event = "skip",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = ReminderNotificationConfig.snoozeRequestCode(planId),
                    skipReason = "notify_failed"
                )
            }
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                planExists = true,
                planStatus = plan.status,
                reminderExists = true,
                reminderEnabled = reminder.enabled,
                reminderDeleted = reminder.deletedAt != null,
                notificationAllowed = notificationAllowed,
                reminderChannelAllowed = channelAllowed,
                notifyCalled = false,
                notificationId = requestCode,
                skipReason = "notify_failed"
            )
            return
        }
        database.reminderPlanDao().markPlanStatus(
            id = planId,
            status = ReminderPlanStatus.TRIGGERED,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        reminder: ReminderEntity,
        plan: ReminderPlanEntity,
        triggeredAtMillis: Long
    ): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java)
            .setAction(action)
            .putExtra(ReminderNotificationConfig.ExtraReminderId, reminder.id)
            .putExtra(ReminderNotificationConfig.ExtraPlanId, plan.id)
            .putExtra(ReminderNotificationConfig.ExtraTitleSnapshot, reminder.title)
            .putExtra(ReminderNotificationConfig.ExtraContentSnapshot, reminder.content.ifBlank { null })
            .putExtra(ReminderNotificationConfig.ExtraReminderTypeSnapshot, reminder.reminderType)
            .putExtra(ReminderNotificationConfig.ExtraRepeatRuleSnapshot, reminder.repeatRule)
            .putExtra(ReminderNotificationConfig.ExtraScheduledAtMillis, plan.triggerAtMillis)
            .putExtra(ReminderNotificationConfig.ExtraTriggeredAtMillis, triggeredAtMillis)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)

        return PendingIntent.getBroadcast(
            context,
            ReminderNotificationConfig.actionRequestCode(plan.id, action),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun String.toAlertMode(): AlertMode =
        AlertMode.entries.firstOrNull { it.name == this } ?: AlertMode.NORMAL

    private fun defaultsFor(alertMode: AlertMode): Int =
        when (alertMode) {
            AlertMode.NORMAL -> NotificationCompat.DEFAULT_SOUND
            AlertMode.VIBRATE -> NotificationCompat.DEFAULT_VIBRATE
            AlertMode.RING_AND_VIBRATE -> NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE
        }
}
