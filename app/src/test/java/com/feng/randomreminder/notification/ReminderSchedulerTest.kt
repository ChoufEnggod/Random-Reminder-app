package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSchedulerTest {
    @Test
    fun pastPendingPlanIsNotScheduled() {
        ReminderScheduleDiagnostics.clear()
        val backend = FakeAlarmBackend()
        val scheduler = ReminderScheduler(backend, clock = { 1_000L })

        val result = scheduler.scheduleFuturePendingPlans(
            listOf(plan(id = "past", triggerAtMillis = 999L))
        )

        assertEquals(0, result.scheduledCount)
        assertEquals(emptyList<String>(), backend.scheduledPlanIds)
        assertEquals(
            ReminderScheduleSkipReason.PastOrNow,
            ReminderScheduleDiagnostics.latestReports().single().skipReason
        )
    }

    @Test
    fun futurePendingPlanIsScheduled() {
        ReminderScheduleDiagnostics.clear()
        val backend = FakeAlarmBackend()
        val scheduler = ReminderScheduler(backend, clock = { 1_000L })

        val result = scheduler.scheduleFuturePendingPlans(
            listOf(plan(id = "future", triggerAtMillis = 1_001L))
        )

        assertEquals(1, result.scheduledCount)
        assertEquals(listOf("future"), backend.scheduledPlanIds)
        assertEquals(true, ReminderScheduleDiagnostics.latestReports().single().scheduled)
    }

    @Test
    fun canceledPlanIsNotScheduled() {
        ReminderScheduleDiagnostics.clear()
        val backend = FakeAlarmBackend()
        val scheduler = ReminderScheduler(backend, clock = { 1_000L })

        scheduler.scheduleFuturePendingPlans(
            listOf(
                plan(
                    id = "canceled",
                    triggerAtMillis = 1_001L,
                    status = ReminderPlanStatus.CANCELED
                )
            )
        )

        assertEquals(emptyList<String>(), backend.scheduledPlanIds)
        assertEquals(
            ReminderScheduleSkipReason.NotPending,
            ReminderScheduleDiagnostics.latestReports().single().skipReason
        )
    }

    @Test
    fun exactAlarmDeniedDoesNotScheduleOrCrash() {
        ReminderScheduleDiagnostics.clear()
        val backend = FakeAlarmBackend(exactAlarmAllowed = false)
        val scheduler = ReminderScheduler(backend, clock = { 1_000L })

        val result = scheduler.scheduleFuturePendingPlans(
            listOf(plan(id = "future", triggerAtMillis = 1_001L))
        )

        assertEquals(false, result.exactAlarmAllowed)
        assertEquals(0, result.scheduledCount)
        assertEquals(emptyList<String>(), backend.scheduledPlanIds)
        assertEquals(
            ReminderScheduleSkipReason.ExactAlarmDenied,
            ReminderScheduleDiagnostics.latestReports().single().skipReason
        )
    }

    @Test
    fun notificationPermissionDeniedDoesNotScheduleAndReportsReason() {
        ReminderScheduleDiagnostics.clear()
        val backend = FakeAlarmBackend(notificationAllowed = false)
        val scheduler = ReminderScheduler(backend, clock = { 1_000L })

        val result = scheduler.scheduleFuturePendingPlans(
            listOf(plan(id = "future", triggerAtMillis = 1_001L))
        )

        assertEquals(false, result.notificationAllowed)
        assertEquals(0, result.scheduledCount)
        assertEquals(emptyList<String>(), backend.scheduledPlanIds)
        assertEquals(
            ReminderScheduleSkipReason.NotificationPermissionDenied,
            ReminderScheduleDiagnostics.latestReports().single().skipReason
        )
    }

    @Test
    fun duplicatePlanIsScheduledOnce() {
        ReminderScheduleDiagnostics.clear()
        val backend = FakeAlarmBackend()
        val scheduler = ReminderScheduler(backend, clock = { 1_000L })
        val samePlan = plan(id = "same", triggerAtMillis = 1_001L)

        scheduler.scheduleFuturePendingPlans(listOf(samePlan, samePlan))

        assertEquals(listOf("same"), backend.scheduledPlanIds)
        assertEquals(
            listOf(true, false),
            ReminderScheduleDiagnostics.latestReports().map { it.scheduled }
        )
        assertEquals(
            ReminderScheduleSkipReason.DuplicatePlan,
            ReminderScheduleDiagnostics.latestReports().last().skipReason
        )
    }

    @Test
    fun requestCodeIsStableAndDifferentForDifferentPlans() {
        val first = ReminderNotificationConfig.requestCodeForPlan("plan-a")
        val firstAgain = ReminderNotificationConfig.requestCodeForPlan("plan-a")
        val second = ReminderNotificationConfig.requestCodeForPlan("plan-b")

        assertEquals(first, firstAgain)
        assertNotEquals(first, second)
        assertTrue(first >= 0)
        assertTrue(second >= 0)
    }

    @Test
    fun notificationClickExtrasUseReminderAndPlanIds() {
        assertEquals("extra_reminder_id", ReminderNotificationConfig.ExtraReminderId)
        assertEquals("extra_plan_id", ReminderNotificationConfig.ExtraPlanId)
    }
}

private class FakeAlarmBackend(
    private val notificationAllowed: Boolean = true,
    private val reminderChannelAllowed: Boolean = true,
    private val exactAlarmAllowed: Boolean = true
) : ReminderAlarmBackend {
    val scheduledPlanIds = mutableListOf<String>()
    val canceledPlanIds = mutableListOf<String>()

    override fun hasNotificationPermission(): Boolean = notificationAllowed

    override fun isReminderChannelEnabled(): Boolean = reminderChannelAllowed

    override fun canScheduleExactAlarms(): Boolean = exactAlarmAllowed

    override fun schedule(plan: ReminderPlanEntity, requestCode: Int): Boolean {
        scheduledPlanIds += plan.id
        return true
    }

    override fun cancel(plan: ReminderPlanEntity, requestCode: Int) {
        canceledPlanIds += plan.id
    }
}

private fun plan(
    id: String,
    triggerAtMillis: Long,
    status: String = ReminderPlanStatus.PENDING,
    reminderId: String = "reminder-1"
): ReminderPlanEntity =
    ReminderPlanEntity(
        id = id,
        reminderId = reminderId,
        planDate = "2026-06-23",
        triggerAtMillis = triggerAtMillis,
        status = status,
        createdAt = 100L,
        updatedAt = 100L
    )
