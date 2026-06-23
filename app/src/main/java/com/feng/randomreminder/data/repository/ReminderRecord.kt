package com.feng.randomreminder.data.repository

import com.feng.randomreminder.domain.model.ReminderRule

data class ReminderRecord(
    val id: String,
    val title: String,
    val content: String,
    val rule: ReminderRule,
    val createdAt: Long,
    val updatedAt: Long
)
