package com.feng.randomreminder.notification

import android.os.Build
import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.NotificationLogRecord
import com.feng.randomreminder.data.repository.NotificationLogSnapshot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SnoozeAlarmReconcilerTest {
    @Test
    fun futureActiveSnoozeIsRegisteredWithoutChangingPlan() = runTest {
        val plan = plan(status = ReminderPlanStatus.SNOOZED)
        val scheduler = RecordingSnoozeScheduler()
        val reconciler = reconciler(
            logs = listOf(snoozeLog(snoozeUntilMillis = 20_000L)),
            plan = plan,
            scheduler = scheduler,
            nowMillis = 10_000L
        )

        val result = reconciler.reconcile()

        assertEquals(1, result.registeredCount)
        assertEquals(listOf(20_000L), scheduler.triggerTimes)
        assertEquals(ReminderPlanStatus.SNOOZED, plan.status)
        assertEquals(0, scheduler.createdPlanCount)
    }

    @Test
    fun completedOrSkippedSnoozeIsNotRegistered() = runTest {
        listOf(NotificationLogAction.COMPLETED, NotificationLogAction.SKIPPED).forEach { laterAction ->
            val scheduler = RecordingSnoozeScheduler()
            val reconciler = reconciler(
                logs = listOf(
                    snoozeLog(id = "snooze", eventAtMillis = 1_000L, snoozeUntilMillis = 20_000L),
                    snoozeLog(id = "later", action = laterAction, eventAtMillis = 2_000L)
                ),
                scheduler = scheduler,
                nowMillis = 10_000L
            )

            reconciler.reconcile()

            assertTrue(scheduler.triggerTimes.isEmpty())
        }
    }

    @Test
    fun pausedDeletedOrNonSnoozedPlanIsNotRegistered() = runTest {
        val cases = listOf(
            reminder(enabled = false) to plan(status = ReminderPlanStatus.SNOOZED),
            reminder(deletedAt = 5_000L) to plan(status = ReminderPlanStatus.SNOOZED),
            reminder() to plan(status = ReminderPlanStatus.TRIGGERED)
        )

        cases.forEach { (reminder, plan) ->
            val scheduler = RecordingSnoozeScheduler()
            reconciler(
                logs = listOf(snoozeLog(snoozeUntilMillis = 20_000L)),
                reminder = reminder,
                plan = plan,
                scheduler = scheduler,
                nowMillis = 10_000L
            ).reconcile()

            assertTrue(scheduler.triggerTimes.isEmpty())
        }
    }

    @Test
    fun recentOverdueSnoozeGetsOneImmediateRetry() = runTest {
        val scheduler = RecordingSnoozeScheduler()
        val reconciler = reconciler(
            logs = listOf(snoozeLog(snoozeUntilMillis = 9_000L)),
            scheduler = scheduler,
            nowMillis = 10_000L
        )

        reconciler.reconcile()

        assertEquals(
            listOf(10_000L + SnoozeAlarmReconciler.ImmediateRetryDelayMillis),
            scheduler.triggerTimes
        )
    }

    @Test
    fun oldOverdueSnoozeIsNotRegistered() = runTest {
        val scheduler = RecordingSnoozeScheduler()
        val nowMillis = 4_000_000L
        val reconciler = reconciler(
            logs = listOf(snoozeLog(snoozeUntilMillis = 1_000L)),
            scheduler = scheduler,
            nowMillis = nowMillis
        )

        reconciler.reconcile()

        assertTrue(scheduler.triggerTimes.isEmpty())
    }

    @Test
    fun reconcileDoesNotChangeRandomCount() = runTest {
        val reminder = reminder(randomCount = 6)
        val scheduler = RecordingSnoozeScheduler()

        reconciler(
            logs = listOf(snoozeLog(snoozeUntilMillis = 20_000L)),
            reminder = reminder,
            scheduler = scheduler,
            nowMillis = 10_000L
        ).reconcile()

        assertEquals(6, reminder.randomCount)
        assertEquals(1, scheduler.triggerTimes.size)
    }

    @Test
    fun modernAndroidUsesSetAlarmClockForSnooze() {
        assertEquals("setAlarmClock", snoozeAlarmApiName(Build.VERSION_CODES.S))
    }

    private fun reconciler(
        logs: List<NotificationLogRecord>,
        reminder: ReminderEntity? = reminder(),
        plan: ReminderPlanEntity? = plan(status = ReminderPlanStatus.SNOOZED),
        scheduler: RecordingSnoozeScheduler,
        nowMillis: Long
    ): SnoozeAlarmReconciler =
        SnoozeAlarmReconciler(
            getLogs = { logs },
            getReminder = { id -> reminder?.takeIf { it.id == id } },
            getPlan = { id -> plan?.takeIf { it.id == id } },
            snoozeScheduler = scheduler,
            clock = { nowMillis }
        )

    private fun reminder(
        enabled: Boolean = true,
        deletedAt: Long? = null,
        randomCount: Int? = null
    ): ReminderEntity =
        ReminderEntity(
            id = "reminder-1",
            title = "喝水",
            content = "",
            reminderType = if (randomCount == null) "SCHEDULED" else "RANDOM",
            repeatRule = "DAILY",
            fixedTime = if (randomCount == null) 9 * 60 else null,
            randomStartTime = if (randomCount == null) null else 9 * 60,
            randomEndTime = if (randomCount == null) null else 18 * 60,
            randomCount = randomCount,
            minIntervalMinutes = if (randomCount == null) null else 30,
            enabled = enabled,
            createdAt = 100L,
            updatedAt = 100L,
            deletedAt = deletedAt
        )

    private fun plan(status: String): ReminderPlanEntity =
        ReminderPlanEntity(
            id = "plan-1",
            reminderId = "reminder-1",
            planDate = "2026-06-24",
            triggerAtMillis = 1_000L,
            status = status,
            createdAt = 100L,
            updatedAt = 100L
        )

    private fun snoozeLog(
        id: String = "log-1",
        action: String = NotificationLogAction.SNOOZED,
        eventAtMillis: Long = 1_000L,
        snoozeUntilMillis: Long? = null
    ): NotificationLogRecord =
        NotificationLogRecord(
            id = id,
            reminderId = "reminder-1",
            planId = "plan-1",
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
}

private class RecordingSnoozeScheduler : ReminderSnoozeScheduler {
    val triggerTimes = mutableListOf<Long>()
    var createdPlanCount = 0

    override fun schedule(
        reminderId: String,
        planId: String,
        triggerAtMillis: Long,
        snapshot: NotificationLogSnapshot
    ): Boolean {
        triggerTimes += triggerAtMillis
        return true
    }
}
