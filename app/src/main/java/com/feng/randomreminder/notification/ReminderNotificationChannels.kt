package com.feng.randomreminder.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object ReminderNotificationChannels {
    fun createReminderChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val notificationManager = context.getSystemService(NotificationManager::class.java)
            ?: return
        val channel = NotificationChannel(
            ReminderNotificationConfig.ReminderChannelId,
            "提醒通知",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "用于普通提醒通知"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        notificationManager.createNotificationChannel(channel)
    }
}
