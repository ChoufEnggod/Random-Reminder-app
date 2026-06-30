package com.feng.randomreminder.ui.screens.editor

import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.domain.model.TimeOfDay
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderEditorFormTest {
    @Test
    fun createTimedReminderDefaultTimeUsesNextMinute() {
        val defaults = defaultReminderEditorTimes(LocalTime.of(17, 3, 42))

        assertEquals("17:04", defaults.fixedTime)
        assertNotEquals("09:00", defaults.fixedTime)
        assertNotEquals("17:13", defaults.fixedTime)
    }

    @Test
    fun createRandomReminderDefaultTimesUseNextMinuteAndOneHourLater() {
        val defaults = defaultReminderEditorTimes(LocalTime.of(17, 3, 42))

        assertEquals("17:04", defaults.randomStartTime)
        assertEquals("18:04", defaults.randomEndTime)
    }

    @Test
    fun createDefaultTimesClampSafelyAtEndOfDay() {
        val defaults = defaultReminderEditorTimes(LocalTime.of(23, 55, 0))

        assertEquals("23:56", defaults.fixedTime)
        assertEquals("23:56", defaults.randomStartTime)
        assertEquals("23:59", defaults.randomEndTime)
    }

    @Test
    fun randomDefaultTimesStayOrderedAtLastMinuteOfDay() {
        val defaults = defaultReminderEditorTimes(LocalTime.of(23, 59, 0))

        assertEquals("23:59", defaults.fixedTime)
        assertEquals("23:58", defaults.randomStartTime)
        assertEquals("23:59", defaults.randomEndTime)
    }

    @Test
    fun onceTimedReminderAcceptsPastOrCurrentMinuteForTomorrow() {
        val result = validateReminderForm(
            mode = ReminderEditorMode.Create,
            selectedType = ReminderScheduleType.Timed,
            title = "喝水",
            repeatRule = "仅一次",
            fixedTime = "18:56",
            startTime = "09:00",
            endTime = "18:00",
            randomCount = "3",
            minInterval = "30",
            isEnabled = true,
            now = LocalTime.of(18, 56, 5)
        )

        assertTrue(result is ReminderFormValidationResult.Valid)
        assertEquals("已安排至明天 18:56", result.message)
    }

    @Test
    fun repeatedTimedReminderAllowsPastTodayTimeForFutureOccurrences() {
        val result = validateReminderForm(
            mode = ReminderEditorMode.Create,
            selectedType = ReminderScheduleType.Timed,
            title = "喝水",
            repeatRule = "每天",
            fixedTime = "18:56",
            startTime = "09:00",
            endTime = "18:00",
            randomCount = "3",
            minInterval = "30",
            isEnabled = true,
            now = LocalTime.of(18, 57, 0)
        )

        assertTrue(result is ReminderFormValidationResult.Valid)
    }

    @Test
    fun editScheduledReminderUsesSavedFixedTime() {
        val scheduledRule = ScheduledReminderRule(
            id = "rule-1",
            title = "喝水",
            triggerTime = TimeOfDay(hour = 6, minute = 27),
            repeatRule = RepeatRule.Daily,
            isEnabled = true
        )
        val defaults = ReminderEditorDefaultTimes(
            fixedTime = "17:03",
            randomStartTime = "17:03",
            randomEndTime = "18:03"
        )

        val initialTimes = initialReminderEditorTimes(scheduledRule, defaults)

        assertEquals("06:27", initialTimes.fixedTime)
    }

    @Test
    fun editRandomReminderUsesSavedStartAndEndTimes() {
        val randomRule = RandomReminderRule(
            id = "rule-1",
            title = "站起来",
            startTime = TimeOfDay(hour = 8, minute = 11),
            endTime = TimeOfDay(hour = 13, minute = 47),
            triggerCount = 3,
            minIntervalMinutes = 30,
            repeatRule = RepeatRule.Daily,
            isEnabled = true
        )
        val defaults = ReminderEditorDefaultTimes(
            fixedTime = "17:03",
            randomStartTime = "17:03",
            randomEndTime = "18:03"
        )

        val initialTimes = initialReminderEditorTimes(randomRule, defaults)

        assertEquals("08:11", initialTimes.randomStartTime)
        assertEquals("13:47", initialTimes.randomEndTime)
    }

    @Test
    fun createWeeklyReminderDefaultsToCurrentWeekday() {
        val defaultDay = defaultReminderEditorWeeklyDayOfWeek(LocalDate.of(2026, 6, 25))

        val result = validateReminderForm(
            mode = ReminderEditorMode.Create,
            selectedType = ReminderScheduleType.Timed,
            title = "喝水",
            repeatRule = "每周",
            fixedTime = "10:30",
            startTime = "09:00",
            endTime = "18:00",
            randomCount = "3",
            minInterval = "30",
            weeklyDayOfWeek = defaultDay,
            isEnabled = true
        )

        assertTrue(result is ReminderFormValidationResult.Valid)
        val rule = (result as ReminderFormValidationResult.Valid).rule as ScheduledReminderRule
        assertEquals(RepeatRule.Weekly(setOf(4)), rule.repeatRule)
    }

    @Test
    fun weeklyReminderSavesSelectedWednesday() {
        val result = validateReminderForm(
            mode = ReminderEditorMode.Create,
            selectedType = ReminderScheduleType.Timed,
            title = "喝水",
            repeatRule = "每周",
            fixedTime = "10:30",
            startTime = "09:00",
            endTime = "18:00",
            randomCount = "3",
            minInterval = "30",
            weeklyDayOfWeek = 3,
            isEnabled = true
        )

        assertTrue(result is ReminderFormValidationResult.Valid)
        val rule = (result as ReminderFormValidationResult.Valid).rule as ScheduledReminderRule
        assertEquals(RepeatRule.Weekly(setOf(3)), rule.repeatRule)
    }

    @Test
    fun editWeeklyWednesdayReminderKeepsSavedWeekday() {
        val scheduledRule = ScheduledReminderRule(
            id = "rule-1",
            title = "喝水",
            triggerTime = TimeOfDay(hour = 6, minute = 27),
            repeatRule = RepeatRule.Weekly(setOf(3)),
            isEnabled = true
        )

        val initialDay = initialReminderEditorWeeklyDayOfWeek(
            initialRule = scheduledRule,
            defaultDayOfWeek = 4
        )

        assertEquals(3, initialDay)
    }

    @Test
    fun timePickerKeepsEveryMinuteWithoutFiveMinuteRounding() {
        assertEquals(ClockSelection(hour = 17, minute = 1), parseClockSelection("17:01"))
        assertEquals(ClockSelection(hour = 17, minute = 2), parseClockSelection("17:02"))
        assertEquals(ClockSelection(hour = 17, minute = 13), parseClockSelection("17:13"))
        assertEquals(ClockSelection(hour = 17, minute = 59), parseClockSelection("17:59"))
        assertEquals("17:59", formatClockTime(hour = 17, minute = 59))
    }

    @Test
    fun minuteWheelLoopsFrom59To00AndFrom00To59() {
        val minutes = (0..59).toList()

        assertEquals(0, minutes[60.toLoopedValueIndex(minutes.size)])
        assertEquals(59, minutes[(-1).toLoopedValueIndex(minutes.size)])
    }

    @Test
    fun hourWheelLoopsFrom23To00AndFrom00To23() {
        val hours = (0..23).toList()

        assertEquals(0, hours[24.toLoopedValueIndex(hours.size)])
        assertEquals(23, hours[(-1).toLoopedValueIndex(hours.size)])
    }

    @Test
    fun timedModeOnlyShowsFixedTimeField() {
        val fields = ReminderScheduleType.Timed.visibleFields()

        assertTrue(fields.showFixedTime)
        assertFalse(fields.showRandomStartTime)
        assertFalse(fields.showRandomEndTime)
        assertFalse(fields.showRandomCount)
        assertFalse(fields.showMinInterval)
    }

    @Test
    fun randomModeOnlyShowsRandomFields() {
        val fields = ReminderScheduleType.Random.visibleFields()

        assertFalse(fields.showFixedTime)
        assertTrue(fields.showRandomStartTime)
        assertTrue(fields.showRandomEndTime)
        assertTrue(fields.showRandomCount)
        assertTrue(fields.showMinInterval)
    }

    @Test
    fun repeatedTypeSwitchesKeepVisibleFieldsExclusive() {
        var selectedType: ReminderScheduleType

        repeat(5) {
            selectedType = ReminderScheduleType.Random
            assertFalse(selectedType.visibleFields().showFixedTime)
            assertTrue(selectedType.visibleFields().showRandomStartTime)

            selectedType = ReminderScheduleType.Timed
            assertTrue(selectedType.visibleFields().showFixedTime)
            assertFalse(selectedType.visibleFields().showRandomStartTime)
        }
    }

    @Test
    fun timedSaveIgnoresRandomFields() {
        val result = validateReminderForm(
            mode = ReminderEditorMode.Create,
            selectedType = ReminderScheduleType.Timed,
            title = "喝水",
            repeatRule = "每天",
            fixedTime = "10:30",
            startTime = "bad",
            endTime = "also-bad",
            randomCount = "not-a-number",
            minInterval = "-99",
            isEnabled = true
        )

        assertTrue(result is ReminderFormValidationResult.Valid)
        val rule = (result as ReminderFormValidationResult.Valid).rule as ScheduledReminderRule
        assertEquals(TimeOfDay(hour = 10, minute = 30), rule.triggerTime)
        assertEquals(RepeatRule.Daily, rule.repeatRule)
        assertTrue(rule.isEnabled)
    }

    @Test
    fun randomSaveIgnoresFixedTimeField() {
        val result = validateReminderForm(
            mode = ReminderEditorMode.Edit,
            selectedType = ReminderScheduleType.Random,
            title = "站起来",
            repeatRule = "工作日",
            fixedTime = "99:99",
            startTime = "09:00",
            endTime = "18:00",
            randomCount = "3",
            minInterval = "30",
            isEnabled = false
        )

        assertTrue(result is ReminderFormValidationResult.Valid)
        val rule = (result as ReminderFormValidationResult.Valid).rule as RandomReminderRule
        assertEquals(TimeOfDay(hour = 9, minute = 0), rule.startTime)
        assertEquals(TimeOfDay(hour = 18, minute = 0), rule.endTime)
        assertEquals(3, rule.triggerCount)
        assertEquals(30, rule.minIntervalMinutes)
        assertEquals(RepeatRule.Weekly(setOf(1, 2, 3, 4, 5)), rule.repeatRule)
        assertFalse(rule.isEnabled)
    }

    @Test
    fun randomSaveStillUsesDomainValidation() {
        val result = validateReminderForm(
            mode = ReminderEditorMode.Create,
            selectedType = ReminderScheduleType.Random,
            title = "散步",
            repeatRule = "每天",
            fixedTime = "09:00",
            startTime = "18:00",
            endTime = "09:00",
            randomCount = "3",
            minInterval = "30",
            isEnabled = true
        )

        assertTrue(result is ReminderFormValidationResult.Invalid)
        assertEquals("结束时间必须晚于开始时间。", result.message)
    }
}
