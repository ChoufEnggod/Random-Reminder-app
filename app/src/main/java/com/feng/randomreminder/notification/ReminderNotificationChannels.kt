package com.feng.randomreminder.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.feng.randomreminder.domain.model.AlertMode

object ReminderNotificationChannels {
    fun createReminderChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val notificationManager = context.getSystemService(NotificationManager::class.java)
            ?: return
        notificationManager.createNotificationChannels(
            listOf(
                normalChannel(),
                vibrateChannel(),
                ringingChannel()
            )
        )
    }

    fun channelIdFor(alertMode: AlertMode): String =
        when (alertMode) {
            AlertMode.NORMAL -> ReminderNotificationConfig.ReminderChannelNormalId
            AlertMode.VIBRATE -> ReminderNotificationConfig.ReminderChannelVibrateId
            AlertMode.RING_AND_VIBRATE -> ReminderNotificationConfig.ReminderChannelRingingId
        }

    private fun normalChannel(): NotificationChannel =
        NotificationChannel(
            ReminderNotificationConfig.ReminderChannelNormalId,
            "普通提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "用于普通提醒通知"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            enableVibration(false)
            setSound(defaultNotificationSoundUri(), notificationAudioAttributes())
        }

    private fun vibrateChannel(): NotificationChannel =
        NotificationChannel(
            ReminderNotificationConfig.ReminderChannelVibrateId,
            "震动提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "用于震动提醒通知"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            setSound(null, null)
        }

    private fun ringingChannel(): NotificationChannel =
        NotificationChannel(
            ReminderNotificationConfig.ReminderChannelRingingId,
            "响铃加震动提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "用于响铃加震动提醒通知"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            setSound(defaultAlarmOrNotificationSoundUri(), notificationAudioAttributes())
        }
}

private fun defaultNotificationSoundUri() =
    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

private fun defaultAlarmOrNotificationSoundUri() =
    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ?: defaultNotificationSoundUri()

private fun notificationAudioAttributes(): AudioAttributes =
    AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
