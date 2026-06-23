package com.feng.randomreminder.domain.rule

import com.feng.randomreminder.domain.model.TimeOfDay

class RandomReminderValidator {
    fun validate(
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        triggerCount: Int,
        minIntervalMinutes: Int
    ): RandomReminderValidationResult {
        if (!startTime.isValid || !endTime.isValid) {
            return RandomReminderValidationResult.Invalid(RandomReminderValidationError.InvalidTime)
        }

        if (triggerCount < 1) {
            return RandomReminderValidationResult.Invalid(RandomReminderValidationError.InvalidTriggerCount)
        }

        if (endTime <= startTime) {
            return RandomReminderValidationResult.Invalid(RandomReminderValidationError.InvalidTimeRange)
        }

        if (minIntervalMinutes < 0) {
            return RandomReminderValidationResult.Invalid(RandomReminderValidationError.InvalidMinInterval)
        }

        val maxTriggerCount = maxTriggerCount(
            startTime = startTime,
            endTime = endTime,
            minIntervalMinutes = minIntervalMinutes
        )
        if (triggerCount > maxTriggerCount) {
            return RandomReminderValidationResult.Invalid(
                RandomReminderValidationError.RangeTooShort(maxTriggerCount)
            )
        }

        return RandomReminderValidationResult.Valid
    }

    fun canFit(
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        triggerCount: Int,
        minIntervalMinutes: Int
    ): Boolean {
        if (!startTime.isValid || !endTime.isValid) return false
        if (triggerCount < 1 || minIntervalMinutes < 0) return false
        if (endTime <= startTime) return false

        return triggerCount <= maxTriggerCount(
            startTime = startTime,
            endTime = endTime,
            minIntervalMinutes = minIntervalMinutes
        )
    }

    fun maxTriggerCount(
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        minIntervalMinutes: Int
    ): Int {
        if (!startTime.isValid || !endTime.isValid) return 0
        if (minIntervalMinutes < 0) return 0
        if (endTime <= startTime) return 0

        val rangeMinutes = endTime.toMinuteOfDay() - startTime.toMinuteOfDay()
        val effectiveInterval = minIntervalMinutes.coerceAtLeast(1)
        return 1 + (rangeMinutes - 1) / effectiveInterval
    }
}

sealed interface RandomReminderValidationResult {
    data object Valid : RandomReminderValidationResult
    data class Invalid(val error: RandomReminderValidationError) : RandomReminderValidationResult
}

sealed class RandomReminderValidationError(val message: String) {
    data object InvalidTime : RandomReminderValidationError("时间格式无效。")
    data object InvalidTriggerCount : RandomReminderValidationError("随机提醒次数必须至少为 1。")
    data object InvalidTimeRange : RandomReminderValidationError("结束时间必须晚于开始时间。")
    data object InvalidMinInterval : RandomReminderValidationError("最小间隔不能小于 0。")
    data class RangeTooShort(val maxTriggerCount: Int) : RandomReminderValidationError(
        "当前时间范围太短，无法生成这么多随机提醒。最多可生成 ${maxTriggerCount} 次。"
    )
}
