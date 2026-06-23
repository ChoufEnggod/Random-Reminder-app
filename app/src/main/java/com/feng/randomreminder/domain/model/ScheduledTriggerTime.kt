package com.feng.randomreminder.domain.model

import java.time.LocalDate

data class ScheduledTriggerTime(
    val date: LocalDate,
    val time: TimeOfDay
)
