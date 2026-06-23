package com.feng.randomreminder.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notification_logs",
    indices = [
        Index(value = ["reminderId", "planId"]),
        Index(value = ["triggeredAtMillis"])
    ]
)
data class NotificationLogEntity(
    @PrimaryKey val id: String,
    val reminderId: String,
    val planId: String?,
    val titleSnapshot: String,
    val contentSnapshot: String?,
    val reminderTypeSnapshot: String,
    val repeatRuleSnapshot: String,
    val scheduledAtMillis: Long?,
    val triggeredAtMillis: Long,
    val action: String,
    val actionAtMillis: Long?,
    val snoozeUntilMillis: Long?,
    val createdAtMillis: Long
)
