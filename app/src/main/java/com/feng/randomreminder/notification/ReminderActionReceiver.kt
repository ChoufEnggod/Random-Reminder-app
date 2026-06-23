package com.feng.randomreminder.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.feng.randomreminder.data.local.database.AppDatabase
import com.feng.randomreminder.data.repository.NotificationLogRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action.orEmpty()
        val reminderId = intent.getStringExtra(ReminderNotificationConfig.ExtraReminderId).orEmpty()
        val planId = intent.getStringExtra(ReminderNotificationConfig.ExtraPlanId)
        val notificationId = planId?.let(ReminderNotificationConfig::requestCodeForPlan)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (reminderId.isBlank()) {
                    ReminderScheduleDiagnostics.recordReceiverEvent(
                        event = "actionReceiverEvent=$action",
                        reminderId = reminderId,
                        planId = planId,
                        skipReason = "missing_reminder_id"
                    )
                    return@launch
                }

                notificationId?.let {
                    NotificationManagerCompat.from(appContext).cancel(it)
                }

                val database = AppDatabase.getInstance(appContext)
                val handler = ReminderNotificationActionHandler(
                    reminderDao = database.reminderDao(),
                    reminderPlanDao = database.reminderPlanDao(),
                    notificationLogRepository = NotificationLogRepository(database.notificationLogDao()),
                    snoozeScheduler = AndroidReminderSnoozeScheduler(appContext)
                )
                val result = handler.handle(intent.toActionInput(action, reminderId, planId))
                ReminderScheduleDiagnostics.recordReceiverEvent(
                    event = "actionReceiverEvent=${result.action}",
                    reminderId = reminderId,
                    planId = planId,
                    requestCode = notificationId,
                    skipReason = result.skipReason
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun Intent.toActionInput(
        action: String,
        reminderId: String,
        planId: String?
    ): ReminderNotificationActionInput =
        ReminderNotificationActionInput(
            action = action,
            reminderId = reminderId,
            planId = planId,
            titleSnapshot = getStringExtra(ReminderNotificationConfig.ExtraTitleSnapshot),
            contentSnapshot = getStringExtra(ReminderNotificationConfig.ExtraContentSnapshot),
            reminderTypeSnapshot = getStringExtra(ReminderNotificationConfig.ExtraReminderTypeSnapshot),
            repeatRuleSnapshot = getStringExtra(ReminderNotificationConfig.ExtraRepeatRuleSnapshot),
            scheduledAtMillis = getLongExtraOrNull(ReminderNotificationConfig.ExtraScheduledAtMillis),
            triggeredAtMillis = getLongExtraOrNull(ReminderNotificationConfig.ExtraTriggeredAtMillis)
        )

    private fun Intent.getLongExtraOrNull(key: String): Long? =
        if (hasExtra(key)) {
            getLongExtra(key, -1L).takeIf { it >= 0L }
        } else {
            null
        }
}
