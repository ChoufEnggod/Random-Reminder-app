package com.feng.randomreminder.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.randomreminder.MainActivity
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.database.AppDatabase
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
        val requestCode = planId?.let(ReminderNotificationConfig::requestCodeForPlan)
        val receivedAt = System.currentTimeMillis()
        ReminderScheduleDiagnostics.recordReceiverEvent(
            event = "received",
            reminderId = reminderId,
            planId = planId,
            requestCode = requestCode,
            nowMillis = receivedAt
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (reminderId.isNullOrBlank() || planId.isNullOrBlank()) {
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
                    showReminderNotificationIfValid(appContext, reminderId, planId)
                }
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
            ReminderNotificationConfig.ReminderChannelId
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("测试 Alarm")
            .setContentText("这是一条通过 AlarmManager 和 BroadcastReceiver 触发的测试通知。")
            .setContentIntent(clickPendingIntent)
            .setAutoCancel(true)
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
        planId: String
    ) {
        ReminderNotificationChannels.createReminderChannel(context)
        val requestCode = ReminderNotificationConfig.requestCodeForPlan(planId)
        val notificationAllowed = NotificationPermissionCompat.hasNotificationPermission(context)
        val channelAllowed = NotificationPermissionCompat.isReminderChannelEnabled(context)
        if (!notificationAllowed) {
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
        if (!channelAllowed) {
            ReminderScheduleDiagnostics.recordReceiverEvent(
                event = "skip",
                reminderId = reminderId,
                planId = planId,
                requestCode = requestCode,
                nowMillis = System.currentTimeMillis(),
                notificationAllowed = true,
                reminderChannelAllowed = false,
                skipReason = "channel_disabled"
            )
            return
        }

        val database = AppDatabase.getInstance(context)
        val reminder = database.reminderDao().getById(reminderId) ?: run {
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
        val plan = database.reminderPlanDao().getById(planId) ?: run {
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
                planId = planId
            )
        ) {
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
            ReminderNotificationConfig.ReminderChannelId
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(reminder.title)
            .setContentText(content)
            .setContentIntent(clickPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        try {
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
}
