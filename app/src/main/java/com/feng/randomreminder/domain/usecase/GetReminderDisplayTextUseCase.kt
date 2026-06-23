package com.feng.randomreminder.domain.usecase

import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.ReminderRule
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule

class GetReminderDisplayTextUseCase {
    operator fun invoke(rule: ReminderRule): String =
        when (rule) {
            is RandomReminderRule -> buildRandomReminderText(rule)
            is ScheduledReminderRule -> buildScheduledReminderText(rule)
        }

    private fun buildRandomReminderText(rule: RandomReminderRule): String =
        listOf(
            "${rule.startTime.toDisplayText()}-${rule.endTime.toDisplayText()}",
            "${rule.triggerCount}次",
            rule.repeatRule.toDisplayText(),
            rule.statusText()
        ).joinToString(" · ")

    private fun buildScheduledReminderText(rule: ScheduledReminderRule): String =
        listOf(
            rule.triggerTime.toDisplayText(),
            rule.repeatRule.toDisplayText(),
            rule.statusText()
        ).joinToString(" · ")

    private fun RepeatRule.toDisplayText(): String =
        when (this) {
            RepeatRule.Once -> "不重复"
            RepeatRule.Daily -> "每天"
            is RepeatRule.Weekly -> when (daysOfWeek) {
                setOf(1, 2, 3, 4, 5) -> "工作日"
                setOf(6, 7) -> "周末"
                else -> daysOfWeek
                    .sorted()
                    .joinToString(prefix = "每周", separator = "、") { it.toWeekdayText() }
            }
        }

    private fun Int.toWeekdayText(): String =
        when (this) {
            1 -> "一"
            2 -> "二"
            3 -> "三"
            4 -> "四"
            5 -> "五"
            6 -> "六"
            7 -> "日"
            else -> "?"
        }

    private fun ReminderRule.statusText(): String =
        if (isEnabled) "已启用" else "已暂停"
}
