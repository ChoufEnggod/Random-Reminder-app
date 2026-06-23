package com.feng.randomreminder.domain.model

sealed interface RepeatRule {
    data object Once : RepeatRule
    data object Daily : RepeatRule
    data class Weekly(val daysOfWeek: Set<Int>) : RepeatRule
}
