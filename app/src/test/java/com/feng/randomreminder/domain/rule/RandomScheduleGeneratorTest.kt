package com.feng.randomreminder.domain.rule

import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.TimeOfDay
import com.feng.randomreminder.domain.usecase.GetReminderDisplayTextUseCase
import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RandomScheduleGeneratorTest {
    private val validator = RandomReminderValidator()
    private val generator = RandomScheduleGenerator(validator)
    private val date = LocalDate.of(2026, 6, 23)

    @Test
    fun generate_returnsTwoRandomReminderTimes() {
        val result = generator.generate(
            date = date,
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(10, 0),
            triggerCount = 2,
            minIntervalMinutes = 10,
            random = Random(7)
        )

        assertTrue(result is RandomScheduleResult.Success)
        assertEquals(2, (result as RandomScheduleResult.Success).triggerTimes.size)
    }

    @Test
    fun validate_returnsErrorWhenEndTimeIsBeforeStartTime() {
        val result = validator.validate(
            startTime = TimeOfDay(18, 0),
            endTime = TimeOfDay(9, 0),
            triggerCount = 2,
            minIntervalMinutes = 10
        )

        assertEquals(
            RandomReminderValidationError.InvalidTimeRange,
            (result as RandomReminderValidationResult.Invalid).error
        )
    }

    @Test
    fun validate_returnsErrorWhenEndTimeEqualsStartTime() {
        val result = validator.validate(
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(9, 0),
            triggerCount = 1,
            minIntervalMinutes = 10
        )

        assertEquals(
            RandomReminderValidationError.InvalidTimeRange,
            (result as RandomReminderValidationResult.Invalid).error
        )
    }

    @Test
    fun validate_returnsErrorWhenTriggerCountIsLessThanOne() {
        val result = validator.validate(
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(18, 0),
            triggerCount = 0,
            minIntervalMinutes = 10
        )

        assertEquals(
            RandomReminderValidationError.InvalidTriggerCount,
            (result as RandomReminderValidationResult.Invalid).error
        )
    }

    @Test
    fun validate_returnsRangeTooShortWhenMinIntervalCannotFit() {
        val result = validator.validate(
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(9, 20),
            triggerCount = 3,
            minIntervalMinutes = 15
        )

        val error = (result as RandomReminderValidationResult.Invalid).error
        assertTrue(error is RandomReminderValidationError.RangeTooShort)
        assertEquals(2, (error as RandomReminderValidationError.RangeTooShort).maxTriggerCount)
        assertTrue(error.message.contains("当前时间范围太短，无法生成这么多随机提醒。"))
        assertTrue(error.message.contains("最多可生成 2 次"))
    }

    @Test
    fun validate_returnsValidWhenOneHourCanFitTwoTimesWithThirtyMinuteInterval() {
        val result = validator.validate(
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(10, 0),
            triggerCount = 2,
            minIntervalMinutes = 30
        )

        assertEquals(RandomReminderValidationResult.Valid, result)
    }

    @Test
    fun validate_returnsRangeTooShortWhenOneHourCannotFitThreeTimesWithThirtyMinuteInterval() {
        val result = validator.validate(
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(10, 0),
            triggerCount = 3,
            minIntervalMinutes = 30
        )

        val error = (result as RandomReminderValidationResult.Invalid).error
        assertTrue(error is RandomReminderValidationError.RangeTooShort)
        assertEquals(2, (error as RandomReminderValidationError.RangeTooShort).maxTriggerCount)
    }

    @Test
    fun generate_returnsTimesInsideRange() {
        val triggerTimes = generateValidTimes()

        assertTrue(triggerTimes.all { it.time >= TimeOfDay(9, 0) })
        assertTrue(triggerTimes.all { it.time < TimeOfDay(12, 0) })
    }

    @Test
    fun generate_neverReturnsEndTime() {
        val triggerTimes = generateValidTimes()

        assertTrue(triggerTimes.none { it.time == TimeOfDay(12, 0) })
    }

    @Test
    fun generate_returnsTimesThatRespectMinInterval() {
        val triggerTimes = generateValidTimes()
        val gaps = triggerTimes.zipWithNext { first, second ->
            second.time.toMinuteOfDay() - first.time.toMinuteOfDay()
        }

        assertTrue(gaps.all { it >= 20 })
    }

    @Test
    fun generate_returnsTimesSortedAscending() {
        val triggerTimes = generateValidTimes()
        val sortedTimes = triggerTimes.sortedBy { it.time }

        assertEquals(sortedTimes, triggerTimes)
    }

    @Test
    fun displayText_doesNotExposeGeneratedRandomTriggerTimes() {
        val triggerTimes = generateValidTimes()
        val rule = RandomReminderRule(
            id = "random-1",
            title = "喝水",
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(12, 0),
            triggerCount = 3,
            minIntervalMinutes = 20,
            repeatRule = RepeatRule.Daily,
            isEnabled = true
        )

        val displayText = GetReminderDisplayTextUseCase()(rule)

        assertTrue(displayText.contains("09:00-12:00"))
        assertTrue(displayText.contains("3次"))
        assertTrue(displayText.contains("每天"))
        assertTrue(displayText.contains("已启用"))

        val hiddenGeneratedTimes = triggerTimes
            .map { it.time.toDisplayText() }
            .filterNot { it == rule.startTime.toDisplayText() || it == rule.endTime.toDisplayText() }

        assertTrue(hiddenGeneratedTimes.isNotEmpty())
        hiddenGeneratedTimes.forEach { generatedTime ->
            assertFalse(displayText.contains(generatedTime))
        }
    }

    private fun generateValidTimes() =
        generator.generate(
            date = date,
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(12, 0),
            triggerCount = 3,
            minIntervalMinutes = 20,
            random = Random(12)
        ).let { result ->
            assertTrue(result is RandomScheduleResult.Success)
            (result as RandomScheduleResult.Success).triggerTimes
        }
}
