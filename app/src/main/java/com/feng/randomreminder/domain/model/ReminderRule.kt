package com.feng.randomreminder.domain.model

sealed interface ReminderRule {
    val id: String
    val title: String
    val repeatRule: RepeatRule
    val isEnabled: Boolean
    val type: ReminderType
}

data class ScheduledReminderRule(
    override val id: String,
    override val title: String,
    val triggerTime: TimeOfDay,
    override val repeatRule: RepeatRule,
    override val isEnabled: Boolean
) : ReminderRule {
    override val type: ReminderType = ReminderType.SCHEDULED
}
