package com.feng.randomreminder.ui.navigation

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.repository.NotificationLogRecord
import com.feng.randomreminder.data.repository.ReminderPlanRecord
import com.feng.randomreminder.data.repository.ReminderRecord
import com.feng.randomreminder.domain.model.AlertMode
import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.domain.model.TimeOfDay
import com.feng.randomreminder.ui.screens.home.TodayPlanDisplayStatus
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayPlanSummaryBuilderTest {
    private val zoneId = ZoneId.of("UTC")

    @Test
    fun combinesPlansAndSortsPendingBeforeActiveSnooze() {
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

        assertEquals(listOf("today-pending-reminder", "today-snooze-reminder"), summaries.map { it.itemId })
        assertTrue(summaries.first().isPending)
        assertTrue(summaries.last().isSnoozed)
        assertEquals("00:00", summaries.last().scheduledTimeText)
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
    fun laterCompletedActionReplacesActiveSnoozeWithCompletedState() {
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

        assertEquals(1, summaries.size)
        assertEquals(TodayPlanDisplayStatus.Completed, summaries.single().status)
        assertFalse(summaries.single().isSnoozed)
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
    fun multiplePlansForSameReminderAreMergedIntoOneCard() {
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

        assertEquals(1, summaries.size)
        assertEquals(2, summaries.single().plannedCount)
        assertTrue(summaries.single().isPending)
        assertFalse(summaries.single().isSnoozed)
    }

    @Test
    fun upgradedRandomReminderCountsOnlyEffectivePendingPlans() {
        val plans = (1..10).map { index ->
            plan(
                id = "random-plan-$index",
                triggerAtMillis = 1_000L + index * 1_000L
            )
        }
        val triggeredLogs = (1..5).map { index ->
            log(
                id = "triggered-log-$index",
                planId = "random-plan-$index",
                action = NotificationLogAction.TRIGGERED,
                eventAtMillis = 500L + index
            )
        }

        val summaries = buildTodayPlanSummaries(
            reminders = listOf(randomReminder(triggerCount = 10)),
            plans = plans,
            notificationLogs = triggeredLogs,
            planDate = PlanDate,
            nowMillis = 5_500L,
            zoneId = zoneId
        )

        assertEquals(1, summaries.size)
        assertEquals(5, summaries.single().plannedCount)
        assertEquals(0, summaries.single().completedCount)
        assertEquals(TodayPlanDisplayStatus.Pending, summaries.single().status)
    }

    @Test
    fun processedRandomPlansAreNeverCountedAsPendingAfterUpgrade() {
        val plans = listOf(
            plan(id = "triggered", triggerAtMillis = 8_000L),
            plan(id = "completed", triggerAtMillis = 9_000L),
            plan(id = "skipped", triggerAtMillis = 10_000L),
            plan(
                id = "snoozed",
                triggerAtMillis = 11_000L,
                status = ReminderPlanStatus.SNOOZED
            ),
            plan(
                id = "triggered-status",
                triggerAtMillis = 12_000L,
                status = ReminderPlanStatus.TRIGGERED
            ),
            plan(id = "pending-1", triggerAtMillis = 13_000L),
            plan(id = "pending-2", triggerAtMillis = 14_000L)
        )
        val logs = listOf(
            log(
                id = "triggered-log",
                planId = "triggered",
                action = NotificationLogAction.TRIGGERED,
                eventAtMillis = 1_000L
            ),
            log(
                id = "completed-log",
                planId = "completed",
                action = NotificationLogAction.COMPLETED,
                eventAtMillis = 2_000L
            ),
            log(
                id = "skipped-log",
                planId = "skipped",
                action = NotificationLogAction.SKIPPED,
                eventAtMillis = 3_000L
            ),
            log(
                id = "snoozed-log",
                planId = "snoozed",
                action = NotificationLogAction.SNOOZED,
                eventAtMillis = 4_000L,
                snoozeUntilMillis = 20_000L
            )
        )

        val summaries = buildTodayPlanSummaries(
            reminders = listOf(randomReminder(triggerCount = 7)),
            plans = plans,
            notificationLogs = logs,
            planDate = PlanDate,
            nowMillis = 7_000L,
            zoneId = zoneId
        )

        assertEquals(2, summaries.single().plannedCount)
        assertEquals(TodayPlanDisplayStatus.Pending, summaries.single().status)
    }

    @Test
    fun missedPlanIsShownAsExecutedToday() {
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

        assertEquals(1, summaries.size)
        assertEquals(TodayPlanDisplayStatus.Missed, summaries.single().status)
        assertFalse(summaries.single().isPending)
    }

    @Test
    fun todayPlansSortPendingBeforeCompletedRegardlessOfTime() {
        val summaries = buildTodayPlanSummaries(
            reminders = listOf(
                reminder(id = "completed-reminder"),
                reminder(id = "pending-reminder")
            ),
            plans = listOf(
                plan(
                    id = "completed-plan",
                    reminderId = "completed-reminder",
                    triggerAtMillis = 1_000L,
                    status = ReminderPlanStatus.TRIGGERED
                ),
                plan(
                    id = "pending-plan",
                    reminderId = "pending-reminder",
                    triggerAtMillis = 5_000L
                )
            ),
            notificationLogs = listOf(
                log(
                    reminderId = "completed-reminder",
                    planId = "completed-plan",
                    action = NotificationLogAction.COMPLETED,
                    eventAtMillis = 2_000L
                )
            ),
            planDate = PlanDate,
            nowMillis = 3_000L,
            zoneId = zoneId
        )

        assertEquals(
            listOf(TodayPlanDisplayStatus.Pending, TodayPlanDisplayStatus.Completed),
            summaries.map { it.status }
        )
    }

    @Test
    fun dailyScheduledReminderCalculatesTomorrowWhenTodayTimePassed() {
        val today = LocalDate.of(2026, 6, 24)
        val nowMillis = today.atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()

        val summaries = buildFuturePlanSummaries(
            reminders = listOf(reminder(triggerTime = TimeOfDay(9, 13))),
            plans = emptyList(),
            today = today,
            nowMillis = nowMillis,
            zoneId = zoneId
        )

        assertEquals(1, summaries.size)
        assertEquals("明日早上 09:13", summaries.single().scheduleText)
        assertEquals("每天 · 定时", summaries.single().detailText)
    }

    @Test
    fun planTabStartsDailyScheduledReminderFromTomorrowEvenWhenTodayTimeIsFuture() {
        val today = LocalDate.of(2026, 6, 24)
        val nowMillis = today.atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()

        val summaries = buildFuturePlanSummaries(
            reminders = listOf(reminder(triggerTime = TimeOfDay(11, 30))),
            plans = emptyList(),
            today = today,
            nowMillis = nowMillis,
            zoneId = zoneId
        )

        assertEquals("明日早上 11:30", summaries.single().scheduleText)
    }

    @Test
    fun onceReminderOnlyAppearsWhenFuturePendingPlanExists() {
        val today = LocalDate.of(2026, 6, 24)
        val tomorrowAtNine = today.plusDays(1)
            .atTime(9, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val onceReminder = reminder(repeatRule = RepeatRule.Once)

        assertTrue(
            buildFuturePlanSummaries(
                reminders = listOf(onceReminder),
                plans = emptyList(),
                today = today,
                nowMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                zoneId = zoneId
            ).isEmpty()
        )

        val summaries = buildFuturePlanSummaries(
            reminders = listOf(onceReminder),
            plans = listOf(
                plan(
                    triggerAtMillis = tomorrowAtNine,
                    planDate = today.plusDays(1).toString()
                )
            ),
            today = today,
            nowMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli(),
            zoneId = zoneId
        )

        assertEquals("明日早上 09:00", summaries.single().scheduleText)
    }

    @Test
    fun randomFuturePlansAreGroupedIntoOneReminderCard() {
        val today = LocalDate.of(2026, 6, 24)
        val nowMillis = today.atTime(8, 0).atZone(zoneId).toInstant().toEpochMilli()
        val tomorrow = today.plusDays(1)
        val first = tomorrow.atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val second = tomorrow.atTime(11, 0).atZone(zoneId).toInstant().toEpochMilli()

        val summaries = buildFuturePlanSummaries(
            reminders = listOf(randomReminder()),
            plans = listOf(
                plan(
                    id = "random-1",
                    triggerAtMillis = first,
                    planDate = tomorrow.toString()
                ),
                plan(
                    id = "random-2",
                    triggerAtMillis = second,
                    planDate = tomorrow.toString()
                )
            ),
            today = today,
            nowMillis = nowMillis,
            zoneId = zoneId
        )

        assertEquals(1, summaries.size)
        assertEquals("明日 09:00-18:00", summaries.single().scheduleText)
        assertEquals("每天 · 随机 · 2 次", summaries.single().detailText)
    }

    @Test
    fun repeatedRandomReminderDerivesTomorrowWithoutFuturePlanRows() {
        val today = LocalDate.of(2026, 6, 24)

        val summaries = buildFuturePlanSummaries(
            reminders = listOf(randomReminder(triggerCount = 5)),
            plans = emptyList(),
            today = today,
            nowMillis = today.atTime(20, 0).atZone(zoneId).toInstant().toEpochMilli(),
            zoneId = zoneId
        )

        assertEquals(1, summaries.size)
        assertEquals("明日 09:00-18:00", summaries.single().scheduleText)
        assertEquals("每天 · 随机 · 5 次", summaries.single().detailText)
    }

    @Test
    fun randomPlanScheduleUsesDateAndRangeWithoutTriggerTime() {
        val today = LocalDate.of(2026, 6, 24)

        assertEquals(
            "明日 10:00-23:00",
            formatRandomPlanSchedule(
                planDate = today.plusDays(1),
                today = today,
                startMinuteOfDay = 10 * 60,
                endMinuteOfDay = 23 * 60
            )
        )
        assertEquals(
            "后天 10:00-23:00",
            formatRandomPlanSchedule(
                planDate = today.plusDays(2),
                today = today,
                startMinuteOfDay = 10 * 60,
                endMinuteOfDay = 23 * 60
            )
        )
    }

    @Test
    fun formatsFuturePlanDatesForTomorrowDayAfterAndLater() {
        val today = LocalDate.of(2026, 6, 24)

        assertEquals(
            "明日早上 09:30",
            formatFuturePlanTime(
                triggerAtMillis = today.plusDays(1)
                    .atTime(9, 30)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli(),
                today = today,
                zoneId = zoneId
            )
        )
        assertEquals(
            "明日下午 14:00",
            formatFuturePlanTime(
                triggerAtMillis = today.plusDays(1)
                    .atTime(14, 0)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli(),
                today = today,
                zoneId = zoneId
            )
        )
        assertEquals(
            "明日晚间 20:15",
            formatFuturePlanTime(
                triggerAtMillis = today.plusDays(1)
                    .atTime(20, 15)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli(),
                today = today,
                zoneId = zoneId
            )
        )
        assertEquals(
            "后天 08:00",
            formatFuturePlanTime(
                triggerAtMillis = today.plusDays(2)
                    .atTime(8, 0)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli(),
                today = today,
                zoneId = zoneId
            )
        )
        assertEquals(
            "06月29日 18:45",
            formatFuturePlanTime(
                triggerAtMillis = today.plusDays(5)
                    .atTime(18, 45)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli(),
                today = today,
                zoneId = zoneId
            )
        )
    }

    private fun reminder(
        id: String = "reminder-1",
        enabled: Boolean = true,
        triggerTime: TimeOfDay = TimeOfDay(9, 0),
        repeatRule: RepeatRule = RepeatRule.Daily
    ): ReminderRecord =
        ReminderRecord(
            id = id,
            title = "喝水",
            content = "",
            rule = ScheduledReminderRule(
                id = id,
                title = "喝水",
                triggerTime = triggerTime,
                repeatRule = repeatRule,
                isEnabled = enabled,
                alertMode = AlertMode.NORMAL
            ),
            alertMode = AlertMode.NORMAL,
            createdAt = 100L,
            updatedAt = 100L
        )

    private fun randomReminder(
        id: String = "reminder-1",
        triggerCount: Int = 2
    ): ReminderRecord =
        ReminderRecord(
            id = id,
            title = "检测环境",
            content = "",
            rule = RandomReminderRule(
                id = id,
                title = "检测环境",
                startTime = TimeOfDay(9, 0),
                endTime = TimeOfDay(18, 0),
                triggerCount = triggerCount,
                minIntervalMinutes = 30,
                repeatRule = RepeatRule.Daily,
                isEnabled = true,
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
        status: String = ReminderPlanStatus.PENDING,
        planDate: String = PlanDate
    ): ReminderPlanRecord =
        ReminderPlanRecord(
            id = id,
            reminderId = reminderId,
            planDate = planDate,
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
