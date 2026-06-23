package com.feng.randomreminder.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminder_plans",
    indices = [
        Index(value = ["reminderId", "planDate"])
    ]
)
data class ReminderPlanEntity(
    @PrimaryKey val id: String,
    val reminderId: String,
    val planDate: String,
    val triggerAtMillis: Long,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long
)
