package com.feng.randomreminder.data.mapper

import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.repository.ReminderRecord
import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.ReminderRule
import com.feng.randomreminder.domain.model.ReminderType
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.domain.model.TimeOfDay

fun ReminderRule.toEntity(
    id: String,
    content: String,
    createdAt: Long,
    updatedAt: Long,
    deletedAt: Long?
): ReminderEntity =
    when (this) {
        is ScheduledReminderRule -> ReminderEntity(
            id = id,
            title = title.trim(),
            content = content,
            reminderType = ReminderType.SCHEDULED.name,
            repeatRule = repeatRule.toStorageValue(),
            fixedTime = triggerTime.toMinuteOfDay(),
            randomStartTime = null,
            randomEndTime = null,
            randomCount = null,
            minIntervalMinutes = null,
            enabled = isEnabled,
            createdAt = createdAt,
            updatedAt = updatedAt,
            deletedAt = deletedAt
        )

        is RandomReminderRule -> ReminderEntity(
            id = id,
            title = title.trim(),
            content = content,
            reminderType = ReminderType.RANDOM.name,
            repeatRule = repeatRule.toStorageValue(),
            fixedTime = null,
            randomStartTime = startTime.toMinuteOfDay(),
            randomEndTime = endTime.toMinuteOfDay(),
            randomCount = triggerCount,
            minIntervalMinutes = minIntervalMinutes,
            enabled = isEnabled,
            createdAt = createdAt,
            updatedAt = updatedAt,
            deletedAt = deletedAt
        )
    }

fun ReminderEntity.toRecord(): ReminderRecord {
    val repeat = repeatRule.toRepeatRule()
    val rule = when (reminderType) {
        ReminderType.RANDOM.name -> RandomReminderRule(
            id = id,
            title = title,
            startTime = TimeOfDay.fromMinuteOfDay(randomStartTime ?: 0),
            endTime = TimeOfDay.fromMinuteOfDay(randomEndTime ?: 0),
            triggerCount = randomCount ?: 0,
            minIntervalMinutes = minIntervalMinutes ?: 0,
            repeatRule = repeat,
            isEnabled = enabled
        )

        else -> ScheduledReminderRule(
            id = id,
            title = title,
            triggerTime = TimeOfDay.fromMinuteOfDay(fixedTime ?: 0),
            repeatRule = repeat,
            isEnabled = enabled
        )
    }

    return ReminderRecord(
        id = id,
        title = title,
        content = content,
        rule = rule,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

private fun RepeatRule.toStorageValue(): String =
    when (this) {
        RepeatRule.Once -> "ONCE"
        RepeatRule.Daily -> "DAILY"
        is RepeatRule.Weekly -> "WEEKLY:${daysOfWeek.sorted().joinToString(",")}"
    }

private fun String.toRepeatRule(): RepeatRule =
    when {
        this == "ONCE" -> RepeatRule.Once
        this == "DAILY" -> RepeatRule.Daily
        startsWith("WEEKLY:") -> RepeatRule.Weekly(
            removePrefix("WEEKLY:")
                .split(",")
                .mapNotNull { it.toIntOrNull() }
                .filter { it in 1..7 }
                .toSet()
        )

        else -> RepeatRule.Daily
    }
