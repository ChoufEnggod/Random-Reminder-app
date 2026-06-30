package com.feng.randomreminder.ui.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object RelativeDateFormatter {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val monthDayTimeFormatter = DateTimeFormatter.ofPattern("MM月dd日 HH:mm")
    private val yearMonthDayTimeFormatter = DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm")

    fun formatDateTime(
        epochMillis: Long,
        today: LocalDate = LocalDate.now(ZoneId.systemDefault()),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        val date = dateTime.toLocalDate()
        val timeText = dateTime.toLocalTime().format(timeFormatter)

        return when (date) {
            today -> "今天 $timeText"
            today.minusDays(1) -> "昨天 $timeText"
            today.minusDays(2) -> "前天 $timeText"
            else -> if (date.year == today.year) {
                dateTime.format(monthDayTimeFormatter)
            } else {
                dateTime.format(yearMonthDayTimeFormatter)
            }
        }
    }
}
