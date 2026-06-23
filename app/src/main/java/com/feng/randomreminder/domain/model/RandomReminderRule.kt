package com.feng.randomreminder.domain.model

data class RandomReminderRule(
    override val id: String,
    override val title: String,
    val startTime: TimeOfDay,
    val endTime: TimeOfDay,
    val triggerCount: Int,
    val minIntervalMinutes: Int,
    override val repeatRule: RepeatRule,
    override val isEnabled: Boolean,
    override val alertMode: AlertMode = AlertMode.NORMAL
) : ReminderRule {
    override val type: ReminderType = ReminderType.RANDOM
}
