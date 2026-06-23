package com.feng.randomreminder.ui.navigation

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.repository.NotificationLogRecord
import com.feng.randomreminder.data.repository.ReminderPlanRecord
import com.feng.randomreminder.data.repository.ReminderRecord
import com.feng.randomreminder.domain.model.AlertMode
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.domain.model.TimeOfDay
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayPlanSummaryBuilderTest {
    private val zoneId = ZoneId.of("UTC")

    @Test
    fun combinesFuturePendingPlansAndActiveSnoozeInTimeOrder() {
        val summaries = buildTodayPlanSummaries(
            reminders = listOf(reminder("pending-reminder"), reminder("snooze-reminder")),
            plans = listOf(
                plan(
                    id = "pending-plan",
                    reminderId = "pending-reminder",
                    triggerAtMillis = 3_000L
                ),
                plan(
                    id = "snooze-plan",
                    reminderId = "snooze-reminder",
                    triggerAtMillis = 500L,
                    status = ReminderPlanStatus.SNOOZED
                )
            ),
            notificationLogs = listOf(
                log(
                    id = "snooze-log",
                    reminderId = "snooze-reminder",
                    planId = "snooze-plan",
                    action = NotificationLogAction.SNOOZED,
                    eventAtMillis = 1_000L,
                    snoozeUntilMillis = 2_000L
                )
            ),
            planDate = PlanDate,
            nowMillis = 1_500L,
            zoneId = zoneId
        )

        assertEquals(listOf("snooze-snooze-plan", "pending-pending-reminder"), summaries.map { it.itemId })
        assertTrue(summaries.first().isSnoozed)
        assertEquals("00:00", summaries.first().scheduledTimeText)
        assertTrue(summaries.last().isPending)
    }

    @Test
    fun expiredSnoozeIsNotShown() {
        val summaries = buildTodayPlanSummaries(
            reminders = listOf(reminder()),
            plans = listOf(plan(status = ReminderPlanStatus.SNOOZED)),
            notificationLogs = listOf(
                log(
                    action = NotificationLogAction.SNOOZED,
                    eventAtMillis = 1_000L,
                    snoozeUntilMillis = 2_000L
                )
            ),
            planDate = PlanDate,
            nowMillis = 2_000L,
            zoneId = zoneId
        )

        assertTrue(summaries.isEmpty())
    }

    @Test
    fun laterCompletedActionHidesActiveSnooze() {
        val summaries = buildTodayPlanSummaries(
            reminders = listOf(reminder()),
            plans = listOf(plan(status = ReminderPlanStatus.SNOOZED)),
            notificationLogs = listOf(
                log(
                    id = "snoozed",
                    action = NotificationLogAction.SNOOZED,
                    eventAtMillis = 1_000L,
                    snoozeUntilMillis = 5_000L
                ),
                log(
                    id = "completed",
                    action = NotificationLogAction.COMPLETED,
                    eventAtMillis = 2_000L
                )
            ),
            planDate = PlanDate,
            nowMillis = 3_000L,
            zoneId = zoneId
        )

        assertTrue(summaries.isEmpty())
    }

    @Test
    fun disabledOrMissingReminderDoesNotShowActiveSnooze() {
        val snoozePlan = plan(status = ReminderPlanStatus.SNOOZED)
        val snoozeLog = log(
            action = NotificationLogAction.SNOOZED,
            eventAtMillis = 1_000L,
            snoozeUntilMillis = 5_000L
        )

        val disabledSummaries = buildTodayPlanSummaries(
            reminders = listOf(reminder(enabled = false)),
            plans = listOf(snoozePlan),
            notificationLogs = listOf(snoozeLog),
            planDate = PlanDate,
            nowMillis = 2_000L,
            zoneId = zoneId
        )
        val deletedSummaries = buildTodayPlanSummaries(
            reminders = emptyList(),
            plans = listOf(snoozePlan),
            notificationLogs = listOf(snoozeLog),
            planDate = PlanDate,
            nowMillis = 2_000L,
            zoneId = zoneId
        )

        assertTrue(disabledSummaries.isEmpty())
        assertTrue(deletedSummaries.isEmpty())
    }

    @Test
    fun snoozedPlanIsNotCountedAsPendingPlan() {
        val summaries = buildTodayPlanSummaries(
            reminders = listOf(reminder()),
            plans = listOf(
                plan(id = "future", triggerAtMillis = 4_000L),
                plan(id = "snoozed", triggerAtMillis = 1_000L, status = ReminderPlanStatus.SNOOZED)
            ),
            notificationLogs = listOf(
                log(
                    planId = "snoozed",
                    action = NotificationLogAction.SNOOZED,
                    eventAtMillis = 1_500L,
                    snoozeUntilMillis = 3_000L
                )
            ),
            planDate = PlanDate,
            nowMillis = 2_000L,
            zoneId = zoneId
        )

        assertEquals(2, summaries.size)
        assertEquals(1, summaries.single { it.isPending }.plannedCount)
        assertFalse(summaries.single { it.isSnoozed }.isPending)
    }

    @Test
    fun missedOrExpiredPendingPlanIsNotShownToday() {
        val summaries = buildTodayPlanSummaries(
            reminders = listOf(reminder()),
            plans = listOf(plan(triggerAtMillis = 1_000L)),
            notificationLogs = listOf(
                log(
                    action = NotificationLogAction.MISSED,
                    eventAtMillis = 2_000L
                )
            ),
            planDate = PlanDate,
            nowMillis = 3_000L,
            zoneId = zoneId
        )

        assertTrue(summaries.isEmpty())
    }

    private fun reminder(
        id: String = "reminder-1",
        enabled: Boolean = true
    ): ReminderRecord =
        ReminderRecord(
            id = id,
            title = "喝水",
            content = "",
            rule = ScheduledReminderRule(
                id = id,
                title = "喝水",
                triggerTime = TimeOfDay(9, 0),
                repeatRule = RepeatRule.Daily,
                isEnabled = enabled,
                alertMode = AlertMode.NORMAL
            ),
            alertMode = AlertMode.NORMAL,
            createdAt = 100L,
            updatedAt = 100L
        )

    private fun plan(
        id: String = "plan-1",
        reminderId: String = "reminder-1",
        triggerAtMillis: Long = 4_000L,
        status: String = ReminderPlanStatus.PENDING
    ): ReminderPlanRecord =
        ReminderPlanRecord(
            id = id,
            reminderId = reminderId,
            planDate = PlanDate,
            triggerAtMillis = triggerAtMillis,
            status = status,
            createdAt = 100L,
            updatedAt = 100L
        )

    private fun log(
        id: String = "log-1",
        reminderId: String = "reminder-1",
        planId: String = "plan-1",
        action: String,
        eventAtMillis: Long,
        snoozeUntilMillis: Long? = null
    ): NotificationLogRecord =
        NotificationLogRecord(
            id = id,
            reminderId = reminderId,
            planId = planId,
            titleSnapshot = "喝水",
            contentSnapshot = null,
            reminderTypeSnapshot = "SCHEDULED",
            repeatRuleSnapshot = "DAILY",
            scheduledAtMillis = 500L,
            triggeredAtMillis = eventAtMillis,
            action = action,
            actionAtMillis = eventAtMillis,
            snoozeUntilMillis = snoozeUntilMillis,
            createdAtMillis = eventAtMillis
        )

    private companion object {
        const val PlanDate = "2026-06-24"
    }
}
