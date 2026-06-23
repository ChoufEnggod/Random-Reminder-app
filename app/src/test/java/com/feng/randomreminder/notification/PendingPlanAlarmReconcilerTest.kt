package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingPlanAlarmReconcilerTest {
    @Test
    fun futurePendingPlanIsRegisteredWithoutChangingPlan() = runTest {
        val plan = plan(triggerAtMillis = 20_000L)
        val registeredPlans = mutableListOf<ReminderPlanEntity>()

        val result = reconciler(
            registerPlan = {
                registeredPlans += it
                PlanAlarmRegistration(true)
            }
        ).reconcile(listOf(plan))

        assertEquals(1, result.registeredCount)
        assertEquals(listOf(20_000L), registeredPlans.map { it.triggerAtMillis })
        assertEquals(ReminderPlanStatus.PENDING, plan.status)
    }

    @Test
    fun recentOverduePlanGetsOneImmediateRetryWithoutMutatingStoredPlan() = runTest {
        val plan = plan(triggerAtMillis = 9_000L)
        val registeredPlans = mutableListOf<ReminderPlanEntity>()

        reconciler(
            registerPlan = {
                registeredPlans += it
                PlanAlarmRegistration(true)
            }
        ).reconcile(listOf(plan))

        assertEquals(
            listOf(10_000L + PendingPlanAlarmReconciler.ImmediateRetryDelayMillis),
            registeredPlans.map { it.triggerAtMillis }
        )
        assertEquals(9_000L, plan.triggerAtMillis)
    }

    @Test
    fun oldPausedDeletedMissingOrNonPendingPlansAreSkipped() = runTest {
        val registeredPlans = mutableListOf<ReminderPlanEntity>()
        val cases = listOf(
            Triple(plan(triggerAtMillis = 1_000L), reminder(), 4_000_000L),
            Triple(plan(), reminder(enabled = false), 10_000L),
            Triple(plan(), reminder(deletedAt = 5_000L), 10_000L),
            Triple(plan(), null, 10_000L),
            Triple(plan(status = ReminderPlanStatus.SKIPPED), reminder(), 10_000L)
        )

        cases.forEach { (plan, reminder, nowMillis) ->
            PendingPlanAlarmReconciler(
                getReminder = { reminder },
                registerPlan = {
                    registeredPlans += it
                    PlanAlarmRegistration(true)
                },
                clock = { nowMillis }
            ).reconcile(listOf(plan))
        }

        assertTrue(registeredPlans.isEmpty())
    }

    @Test
    fun duplicatePlanAndRandomCountAreNotExpanded() = runTest {
        val reminder = reminder(randomCount = 6)
        var registrations = 0
        val plan = plan()

        val result = PendingPlanAlarmReconciler(
            getReminder = { reminder },
            registerPlan = {
                registrations += 1
                PlanAlarmRegistration(true)
            },
            clock = { 10_000L }
        ).reconcile(listOf(plan, plan))

        assertEquals(1, result.candidateCount)
        assertEquals(1, registrations)
        assertEquals(6, reminder.randomCount)
    }

    private fun reconciler(
        registerPlan: (ReminderPlanEntity) -> PlanAlarmRegistration
    ) = PendingPlanAlarmReconciler(
        getReminder = { reminder() },
        registerPlan = registerPlan,
        clock = { 10_000L }
    )

    private fun reminder(
        enabled: Boolean = true,
        deletedAt: Long? = null,
        randomCount: Int? = null
    ) = ReminderEntity(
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

    private fun plan(
        triggerAtMillis: Long = 20_000L,
        status: String = ReminderPlanStatus.PENDING
    ) = ReminderPlanEntity(
        id = "plan-1",
        reminderId = "reminder-1",
        planDate = "2026-06-24",
        triggerAtMillis = triggerAtMillis,
        status = status,
        createdAt = 100L,
        updatedAt = 100L
    )
}
