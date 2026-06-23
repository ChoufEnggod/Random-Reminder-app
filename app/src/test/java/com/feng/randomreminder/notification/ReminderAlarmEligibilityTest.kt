package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderAlarmEligibilityTest {
    @Test
    fun pendingPlanForEnabledReminderCanShowNotification() {
        assertTrue(
            ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder(),
                plan = plan(),
                reminderId = "reminder-1",
                planId = "plan-1"
            )
        )
    }

    @Test
    fun pausedReminderDoesNotShowNotification() {
        assertFalse(
            ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder(enabled = false),
                plan = plan(),
                reminderId = "reminder-1",
                planId = "plan-1"
            )
        )
    }

    @Test
    fun deletedReminderDoesNotShowNotification() {
        assertFalse(
            ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder(deletedAt = 200L),
                plan = plan(),
                reminderId = "reminder-1",
                planId = "plan-1"
            )
        )
    }

    @Test
    fun snoozedPlanCanShowSnoozeNotification() {
        assertTrue(
            ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder(),
                plan = plan(status = ReminderPlanStatus.SNOOZED),
                reminderId = "reminder-1",
                planId = "plan-1",
                isSnoozeAlarm = true
            )
        )
    }

    @Test
    fun pausedReminderDoesNotShowSnoozeNotification() {
        assertFalse(
            ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder(enabled = false),
                plan = plan(status = ReminderPlanStatus.SNOOZED),
                reminderId = "reminder-1",
                planId = "plan-1",
                isSnoozeAlarm = true
            )
        )
    }

    @Test
    fun deletedReminderDoesNotShowSnoozeNotification() {
        assertFalse(
            ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder(deletedAt = 200L),
                plan = plan(status = ReminderPlanStatus.SNOOZED),
                reminderId = "reminder-1",
                planId = "plan-1",
                isSnoozeAlarm = true
            )
        )
    }

    @Test
    fun canceledPlanDoesNotShowNotification() {
        assertFalse(
            ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder(),
                plan = plan(status = ReminderPlanStatus.CANCELED),
                reminderId = "reminder-1",
                planId = "plan-1"
            )
        )
    }

    @Test
    fun mismatchedPlanDoesNotShowNotification() {
        assertFalse(
            ReminderAlarmEligibility.shouldShowNotification(
                reminder = reminder(),
                plan = plan(reminderId = "other-reminder"),
                reminderId = "reminder-1",
                planId = "plan-1"
            )
        )
    }
}

private fun reminder(
    enabled: Boolean = true,
    deletedAt: Long? = null
): ReminderEntity =
    ReminderEntity(
        id = "reminder-1",
        title = "喝水",
        content = "喝一杯水",
        reminderType = "SCHEDULED",
        repeatRule = "DAILY",
        fixedTime = 9 * 60,
        randomStartTime = null,
        randomEndTime = null,
        randomCount = null,
        minIntervalMinutes = null,
        enabled = enabled,
        createdAt = 100L,
        updatedAt = 100L,
        deletedAt = deletedAt
    )

private fun plan(
    reminderId: String = "reminder-1",
    status: String = ReminderPlanStatus.PENDING
): ReminderPlanEntity =
    ReminderPlanEntity(
        id = "plan-1",
        reminderId = reminderId,
        planDate = "2026-06-23",
        triggerAtMillis = 1_000L,
        status = status,
        createdAt = 100L,
        updatedAt = 100L
    )
