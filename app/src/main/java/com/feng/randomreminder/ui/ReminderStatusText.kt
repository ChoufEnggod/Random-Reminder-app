package com.feng.randomreminder.ui

import com.feng.randomreminder.data.repository.ReminderRecord
import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import java.time.Instant
import java.time.ZoneId

fun ReminderRecord.isOnceReminderExpired(
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): Boolean {
    if (!rule.isEnabled || rule.repeatRule != RepeatRule.Once) return false
    val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    val createdDate = Instant.ofEpochMilli(createdAt).atZone(zoneId).toLocalDate()
    if (createdDate != today) return true

    val triggerMinuteOfDay = when (val currentRule = rule) {
        is ScheduledReminderRule -> currentRule.triggerTime.toMinuteOfDay()
        is RandomReminderRule -> currentRule.endTime.toMinuteOfDay()
    }
    val triggerAtMillis = today.atStartOfDay(zoneId)
        .plusMinutes(triggerMinuteOfDay.toLong())
        .toInstant()
        .toEpochMilli()
    return triggerAtMillis <= nowMillis
}
