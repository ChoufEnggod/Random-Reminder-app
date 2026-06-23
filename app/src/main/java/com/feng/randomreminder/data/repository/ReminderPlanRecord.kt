package com.feng.randomreminder.data.repository

data class ReminderPlanRecord(
    val id: String,
    val reminderId: String,
    val planDate: String,
    val triggerAtMillis: Long,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long
)
