package com.feng.randomreminder.history

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.NotificationLogRecord
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MissedReminderReconcilerTest {
    @Test
    fun expiredPendingPlanIsRecordedOnceAndMarkedSkipped() = runTest {
        val recorded = mutableListOf<String>()
        val marked = mutableListOf<String>()
        val reconciler = reconciler(
            logs = emptyList(),
            recordMissed = { _, plan, _ -> recorded += plan.id },
            markSkipped = { planId, _ -> marked += planId }
        )

        val result = reconciler.reconcile()

        assertEquals(listOf("plan-1"), recorded)
        assertEquals(listOf("plan-1"), marked)
        assertEquals(1, result.recordedCount)
    }

    @Test
    fun triggeredPlanWithoutFinalActionEventuallyBecomesMissed() = runTest {
        val recorded = mutableListOf<String>()
        val reconciler = reconciler(
            plans = listOf(plan(status = ReminderPlanStatus.TRIGGERED)),
            logs = listOf(log(NotificationLogAction.TRIGGERED)),
            recordMissed = { _, plan, _ -> recorded += plan.id }
        )

        val result = reconciler.reconcile()

        assertEquals(listOf("plan-1"), recorded)
        assertEquals(1, result.recordedCount)
    }

    @Test
    fun finalActionsPreventDuplicateMissed() = runTest {
        listOf(
            NotificationLogAction.COMPLETED,
            NotificationLogAction.SKIPPED,
            NotificationLogAction.SNOOZED,
            NotificationLogAction.MISSED
        ).forEach { action ->
            var recorded = false
            reconciler(
                plans = listOf(plan(status = ReminderPlanStatus.TRIGGERED)),
                logs = listOf(log(action)),
                recordMissed = { _, _, _ -> recorded = true }
            ).reconcile()
            assertTrue(!recorded)
        }
    }

    @Test
    fun bootGraceKeepsRecentOverduePlanEligibleForAlarmRecovery() = runTest {
        var recorded = false
        val recentPlan = plan(triggerAtMillis = 9_000L)
        val reconciler = reconciler(
            plans = listOf(recentPlan),
            recordMissed = { _, _, _ -> recorded = true },
            nowMillis = 10_000L
        )

        reconciler.reconcile(overdueGraceMillis = 30 * 60 * 1000L)

        assertTrue(!recorded)
    }

    @Test
    fun randomCountIsNotChangedOrExpanded() = runTest {
        val reminder = reminder(randomCount = 6)
        var recordCount = 0
        reconciler(
            reminder = reminder,
            recordMissed = { _, _, _ -> recordCount += 1 }
        ).reconcile()

        assertEquals(1, recordCount)
        assertEquals(6, reminder.randomCount)
    }

    private fun reconciler(
        plans: List<ReminderPlanEntity> = listOf(plan()),
        logs: List<NotificationLogRecord> = emptyList(),
        reminder: ReminderEntity? = reminder(),
        recordMissed: suspend (ReminderEntity, ReminderPlanEntity, Long) -> Unit = { _, _, _ -> },
        markSkipped: suspend (String, Long) -> Unit = { _, _ -> },
        nowMillis: Long = 10_000L
    ) = MissedReminderReconciler(
        getTodayPlans = { plans },
        getLogs = { logs },
        getReminder = { reminder },
        recordMissed = recordMissed,
        markPlanSkipped = markSkipped,
        clock = { nowMillis }
    )

    private fun reminder(randomCount: Int? = null) = ReminderEntity(
        id = "reminder-1",
        title = "喝水",
        content = "",
        reminderType = if (randomCount == null) "SCHEDULED" else "RANDOM",
        repeatRule = "DAILY",
        fixedTime = if (randomCount == null) 540 else null,
        randomStartTime = if (randomCount == null) null else 540,
        randomEndTime = if (randomCount == null) null else 1080,
        randomCount = randomCount,
        minIntervalMinutes = if (randomCount == null) null else 30,
        enabled = true,
        createdAt = 100L,
        updatedAt = 100L,
        deletedAt = null
    )

    private fun plan(
        triggerAtMillis: Long = 5_000L,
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

    private fun log(action: String) = NotificationLogRecord(
        id = "log-$action",
        reminderId = "reminder-1",
        planId = "plan-1",
        titleSnapshot = "喝水",
        contentSnapshot = null,
        reminderTypeSnapshot = "SCHEDULED",
        repeatRuleSnapshot = "DAILY",
        scheduledAtMillis = 5_000L,
        triggeredAtMillis = 5_000L,
        action = action,
        actionAtMillis = 6_000L,
        snoozeUntilMillis = null,
        createdAtMillis = 6_000L
    )
}
