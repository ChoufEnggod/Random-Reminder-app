package com.feng.randomreminder.domain.rule

import com.feng.randomreminder.domain.model.ScheduledTriggerTime
import com.feng.randomreminder.domain.model.TimeOfDay
import java.time.LocalDate
import kotlin.random.Random

class RandomScheduleGenerator(
    private val validator: RandomReminderValidator = RandomReminderValidator()
) {
    fun generate(
        date: LocalDate,
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        triggerCount: Int,
        minIntervalMinutes: Int,
        random: Random = Random.Default
    ): RandomScheduleResult {
        val validationResult = validator.validate(
            startTime = startTime,
            endTime = endTime,
            triggerCount = triggerCount,
            minIntervalMinutes = minIntervalMinutes
        )

        if (validationResult is RandomReminderValidationResult.Invalid) {
            return RandomScheduleResult.Failure(validationResult.error)
        }

        val startMinute = startTime.toMinuteOfDay()
        val endMinute = endTime.toMinuteOfDay()
        val effectiveInterval = minIntervalMinutes.coerceAtLeast(1)
        val slackMinutes = endMinute - startMinute - 1 - effectiveInterval * (triggerCount - 1)

        val compressedOffsets = List(triggerCount) {
            random.nextInt(from = 0, until = slackMinutes + 1)
        }.sorted()

        val triggerTimes = compressedOffsets.mapIndexed { index, offset ->
            ScheduledTriggerTime(
                date = date,
                time = TimeOfDay.fromMinuteOfDay(startMinute + offset + index * effectiveInterval)
            )
        }

        return RandomScheduleResult.Success(triggerTimes)
    }
}

sealed interface RandomScheduleResult {
    data class Success(val triggerTimes: List<ScheduledTriggerTime>) : RandomScheduleResult
    data class Failure(val error: RandomReminderValidationError) : RandomScheduleResult
}
