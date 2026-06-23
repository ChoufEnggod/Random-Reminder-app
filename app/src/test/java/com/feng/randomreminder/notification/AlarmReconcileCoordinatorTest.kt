package com.feng.randomreminder.notification

import android.content.Intent
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.NotificationLogRecord
import com.feng.randomreminder.data.repository.NotificationLogSnapshot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmReconcileCoordinatorTest {
    @Test
    fun supportedSystemActionsStartTheSameReconcilePath() {
        assertTrue(isSupportedAlarmReconcileAction(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(isSupportedAlarmReconcileAction(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(isSupportedAlarmReconcileAction(Intent.ACTION_USER_UNLOCKED))
        assertFalse(isSupportedAlarmReconcileAction("other"))
    }

    @Test
    fun coordinatorRunsPendingPlanAndActiveSnoozeReconcile() = runTest {
        var planRegistrations = 0
        var snoozeRegistrations = 0
        val plan = plan(ReminderPlanStatus.PENDING)
        val snoozedPlan = plan(ReminderPlanStatus.SNOOZED)
        val coordinator = AlarmReconcileCoordinator(
            getPendingPlans = { listOf(plan) },
            pendingPlanReconciler = PendingPlanAlarmReconciler(
                getReminder = { reminder() },
                registerPlan = {
                    planRegistrations += 1
                    PlanAlarmRegistration(true)
                },
                clock = { 10_000L }
            ),
            snoozeAlarmReconciler = SnoozeAlarmReconciler(
                getLogs = { listOf(snoozeLog()) },
                getReminder = { reminder() },
                getPlan = { snoozedPlan },
                snoozeScheduler = object : ReminderSnoozeScheduler {
                    override fun schedule(
                        reminderId: String,
                        planId: String,
                        triggerAtMillis: Long,
                        snapshot: NotificationLogSnapshot
                    ): Boolean {
                        snoozeRegistrations += 1
                        return true
                    }
                },
                clock = { 10_000L }
            )
        )

        val result = coordinator.reconcile()

        assertEquals(1, planRegistrations)
        assertEquals(1, snoozeRegistrations)
        assertEquals(2, result.registeredCount)
    }

    @Test
    fun receiverWorkAlwaysFinishesAfterSuccessOrFailure() = runTest {
        var finishCount = 0
        var errorCount = 0

        runAlarmReconcileReceiverWork(
            reconcile = {},
            onError = { errorCount += 1 },
            onFinish = { finishCount += 1 }
        )
        runAlarmReconcileReceiverWork(
            reconcile = { error("database unavailable") },
            onError = { errorCount += 1 },
            onFinish = { finishCount += 1 }
        )

        assertEquals(2, finishCount)
        assertEquals(1, errorCount)
    }

    private fun reminder() = ReminderEntity(
        id = "reminder-1",
        title = "喝水",
        content = "",
        reminderType = "SCHEDULED",
        repeatRule = "DAILY",
        fixedTime = 540,
        randomStartTime = null,
        randomEndTime = null,
        randomCount = null,
        minIntervalMinutes = null,
        enabled = true,
        createdAt = 100L,
        updatedAt = 100L,
        deletedAt = null
    )

    private fun plan(status: String) = ReminderPlanEntity(
        id = "plan-1",
        reminderId = "reminder-1",
        planDate = "2026-06-24",
        triggerAtMillis = 20_000L,
        status = status,
        createdAt = 100L,
        updatedAt = 100L
    )

    private fun snoozeLog() = NotificationLogRecord(
        id = "log-1",
        reminderId = "reminder-1",
        planId = "plan-1",
        titleSnapshot = "喝水",
        contentSnapshot = null,
        reminderTypeSnapshot = "SCHEDULED",
        repeatRuleSnapshot = "DAILY",
        scheduledAtMillis = 5_000L,
        triggeredAtMillis = 6_000L,
        action = "snoozed",
        actionAtMillis = 7_000L,
        snoozeUntilMillis = 20_000L,
        createdAtMillis = 7_000L
    )
}
