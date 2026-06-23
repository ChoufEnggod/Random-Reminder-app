package com.feng.randomreminder.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val reminderType: String,
    val repeatRule: String,
    val fixedTime: Int?,
    val randomStartTime: Int?,
    val randomEndTime: Int?,
    val randomCount: Int?,
    val minIntervalMinutes: Int?,
    val enabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val alertMode: String = "NORMAL"
)
