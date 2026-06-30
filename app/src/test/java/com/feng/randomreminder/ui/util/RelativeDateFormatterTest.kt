package com.feng.randomreminder.ui.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class RelativeDateFormatterTest {
    private val zoneId = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 7, 1)

    @Test
    fun formatsToday() {
        assertEquals(
            "今天 06:16",
            RelativeDateFormatter.formatDateTime(
                epochMillis = millis(2026, 7, 1, 6, 16),
                today = today,
                zoneId = zoneId
            )
        )
    }

    @Test
    fun formatsYesterday() {
        assertEquals(
            "昨天 22:07",
            RelativeDateFormatter.formatDateTime(
                epochMillis = millis(2026, 6, 30, 22, 7),
                today = today,
                zoneId = zoneId
            )
        )
    }

    @Test
    fun formatsDayBeforeYesterday() {
        assertEquals(
            "前天 18:32",
            RelativeDateFormatter.formatDateTime(
                epochMillis = millis(2026, 6, 29, 18, 32),
                today = today,
                zoneId = zoneId
            )
        )
    }

    @Test
    fun formatsEarlierDateInSameYear() {
        assertEquals(
            "06月28日 21:11",
            RelativeDateFormatter.formatDateTime(
                epochMillis = millis(2026, 6, 28, 21, 11),
                today = today,
                zoneId = zoneId
            )
        )
    }

    @Test
    fun formatsDateInDifferentYear() {
        assertEquals(
            "2025年12月31日 23:45",
            RelativeDateFormatter.formatDateTime(
                epochMillis = millis(2025, 12, 31, 23, 45),
                today = today,
                zoneId = zoneId
            )
        )
    }

    private fun millis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int
    ): Long =
        LocalDateTime.of(year, month, day, hour, minute)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
}
