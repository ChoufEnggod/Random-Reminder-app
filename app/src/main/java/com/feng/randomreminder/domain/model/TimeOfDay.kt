package com.feng.randomreminder.domain.model

data class TimeOfDay(
    val hour: Int,
    val minute: Int
) : Comparable<TimeOfDay> {
    val isValid: Boolean
        get() = hour in 0..23 && minute in 0..59

    fun toMinuteOfDay(): Int = hour * MINUTES_PER_HOUR + minute

    fun toDisplayText(): String = "%02d:%02d".format(hour, minute)

    override fun compareTo(other: TimeOfDay): Int =
        toMinuteOfDay().compareTo(other.toMinuteOfDay())

    companion object {
        private const val MINUTES_PER_HOUR = 60

        fun fromMinuteOfDay(minuteOfDay: Int): TimeOfDay =
            TimeOfDay(
                hour = minuteOfDay / MINUTES_PER_HOUR,
                minute = minuteOfDay % MINUTES_PER_HOUR
            )
    }
}
