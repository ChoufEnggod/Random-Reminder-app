package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.dao.ReminderPlanDao
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.FakeNotificationLogDao
import com.feng.randomreminder.data.repository.NotificationLogRepository
import com.feng.randomreminder.data.repository.NotificationLogSnapshot
import com.feng.randomreminder.data.repository.plan
import com.feng.randomreminder.data.repository.reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderNotificationActionHandlerTest {
    @Test
    fun completeActionWritesCompletedLog() = runTest {
        val fixture = ActionFixture()

        val result = fixture.handler.handle(fixture.input(ReminderNotificationConfig.ActionComplete))

        assertTrue(result.handled)
        assertEquals(NotificationLogAction.COMPLETED, fixture.logDao.rows.single().action)
        assertEquals(ReminderPlanStatus.TRIGGERED, fixture.planDao.rows.single().status)
    }

    @Test
    fun skipActionWritesSkippedLogAndMarksPlanSkipped() = runTest {
        val fixture = ActionFixture()

        fixture.handler.handle(fixture.input(ReminderNotificationConfig.ActionSkip))

        assertEquals(NotificationLogAction.SKIPPED, fixture.logDao.rows.single().action)
        assertEquals(ReminderPlanStatus.SKIPPED, fixture.planDao.rows.single().status)
    }

    @Test
    fun snoozeActionWritesSnoozedLogAndSchedulesTenMinutesLater() = runTest {
        val fixture = ActionFixture(nowMillis = 10_000L)

        val result = fixture.handler.handle(fixture.input(ReminderNotificationConfig.ActionSnooze))

        assertEquals(NotificationLogAction.SNOOZED, fixture.logDao.rows.single().action)
        assertEquals(610_000L, fixture.logDao.rows.single().snoozeUntilMillis)
        assertEquals(ReminderPlanStatus.SNOOZED, fixture.planDao.rows.single().status)
        assertTrue(result.snoozeScheduled)
        assertEquals(listOf(610_000L), fixture.snoozeScheduler.triggerTimes)
    }

    @Test
    fun deletedReminderActionDoesNotCrashAndUsesIntentSnapshot() = runTest {
        val fixture = ActionFixture(reminder = null)

        val result = fixture.handler.handle(fixture.input(ReminderNotificationConfig.ActionComplete))

        assertTrue(result.handled)
        assertEquals(NotificationLogAction.COMPLETED, fixture.logDao.rows.single().action)
        assertFalse(fixture.snoozeScheduler.triggerTimes.isNotEmpty())
    }

    @Test
    fun pausedReminderDoesNotScheduleSnoozeAlarm() = runTest {
        val fixture = ActionFixture(reminder = reminder(enabled = false))

        val result = fixture.handler.handle(fixture.input(ReminderNotificationConfig.ActionSnooze))

        assertTrue(result.handled)
        assertFalse(result.snoozeScheduled)
        assertEquals(emptyList<Long>(), fixture.snoozeScheduler.triggerTimes)
    }

    @Test
    fun deletedReminderDoesNotScheduleSnoozeAlarm() = runTest {
        val fixture = ActionFixture(reminder = reminder(deletedAt = 3_000L))

        val result = fixture.handler.handle(fixture.input(ReminderNotificationConfig.ActionSnooze))

        assertTrue(result.handled)
        assertFalse(result.snoozeScheduled)
        assertEquals(emptyList<Long>(), fixture.snoozeScheduler.triggerTimes)
    }

    @Test
    fun snoozeActionDoesNotCreateNewReminderPlan() = runTest {
        val fixture = ActionFixture(nowMillis = 10_000L)

        fixture.handler.handle(fixture.input(ReminderNotificationConfig.ActionSnooze))

        assertEquals(0, fixture.planDao.insertCount)
        assertEquals(1, fixture.planDao.rows.size)
    }

    @Test
    fun eligibilityBlocksPausedReminderNotification() {
        val eligible = ReminderAlarmEligibility.shouldShowNotification(
            reminder = reminder(enabled = false),
            plan = plan(status = ReminderPlanStatus.PENDING),
            reminderId = "reminder-1",
            planId = "plan-1"
        )

        assertFalse(eligible)
    }

    @Test
    fun eligibilityAllowsSnoozedTemporaryAlarmOnlyForSnoozedPlan() {
        val eligible = ReminderAlarmEligibility.shouldShowNotification(
            reminder = reminder(),
            plan = plan(status = ReminderPlanStatus.SNOOZED),
            reminderId = "reminder-1",
            planId = "plan-1",
            isSnoozeAlarm = true
        )

        assertTrue(eligible)
    }

    @Test
    fun snoozeRequestCodeDoesNotConflictWithPlanOrActions() {
        val planId = "plan-1"
        val snoozeRequestCode = ReminderNotificationConfig.snoozeRequestCode(planId)

        assertTrue(snoozeRequestCode >= 0)
        assertTrue(snoozeRequestCode != ReminderNotificationConfig.requestCodeForPlan(planId))
        assertTrue(snoozeRequestCode != ReminderNotificationConfig.actionRequestCode(planId, ReminderNotificationConfig.ActionComplete))
        assertTrue(snoozeRequestCode != ReminderNotificationConfig.actionRequestCode(planId, ReminderNotificationConfig.ActionSkip))
        assertTrue(snoozeRequestCode != ReminderNotificationConfig.actionRequestCode(planId, ReminderNotificationConfig.ActionSnooze))
    }
}

private class ActionFixture(
    reminder: ReminderEntity? = reminder(),
    plan: ReminderPlanEntity = plan(status = ReminderPlanStatus.TRIGGERED),
    nowMillis: Long = 2_000L
) {
    val reminderDao = ActionReminderDao(reminder)
    val planDao = ActionPlanDao(plan)
    val logDao = FakeNotificationLogDao()
    val snoozeScheduler = FakeSnoozeScheduler()
    val handler = ReminderNotificationActionHandler(
        reminderDao = reminderDao,
        reminderPlanDao = planDao,
        notificationLogRepository = NotificationLogRepository(
            notificationLogDao = logDao,
            clock = { nowMillis },
            idProvider = { "log-${logDao.rows.size + 1}" }
        ),
        snoozeScheduler = snoozeScheduler,
        clock = { nowMillis }
    )

    fun input(action: String): ReminderNotificationActionInput =
        ReminderNotificationActionInput(
            action = action,
            reminderId = "reminder-1",
            planId = "plan-1",
            titleSnapshot = "Snapshot title",
            contentSnapshot = "Snapshot content",
            reminderTypeSnapshot = "SCHEDULED",
            repeatRuleSnapshot = "DAILY",
            scheduledAtMillis = 1_500L,
            triggeredAtMillis = 1_600L
        )
}

private class FakeSnoozeScheduler : ReminderSnoozeScheduler {
    val triggerTimes = mutableListOf<Long>()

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

private class ActionReminderDao(
    private val row: ReminderEntity?
) : ReminderDao {
    override suspend fun insert(reminder: ReminderEntity) = Unit
    override suspend fun update(reminder: ReminderEntity) = Unit
    override fun observeAll(): Flow<List<ReminderEntity>> = MutableStateFlow(listOfNotNull(row))
    override fun observeById(id: String): Flow<ReminderEntity?> = MutableStateFlow(row)
    override suspend fun getById(id: String): ReminderEntity? = row?.takeIf { it.id == id }
    override suspend fun getActiveReminders(): List<ReminderEntity> = listOfNotNull(row).filter { it.enabled && it.deletedAt == null }
    override suspend fun softDeleteById(id: String, deletedAt: Long): Int = 0
    override suspend fun updateEnabled(id: String, enabled: Boolean, updatedAt: Long): Int = 0
}

private class ActionPlanDao(
    plan: ReminderPlanEntity
) : ReminderPlanDao {
    private val state = MutableStateFlow(listOf(plan))
    val rows: List<ReminderPlanEntity> get() = state.value
    var insertCount = 0

    override suspend fun insertAll(plans: List<ReminderPlanEntity>): List<Long> {
        insertCount += plans.size
        return emptyList()
    }
    override fun observePlansByDate(planDate: String, canceledStatus: String): Flow<List<ReminderPlanEntity>> = state
    override suspend fun getPlansByDate(planDate: String, canceledStatus: String): List<ReminderPlanEntity> =
        state.value.filter { it.planDate == planDate && it.status != canceledStatus }
    override fun observePendingPlansByDateAfter(planDate: String, pendingStatus: String, nowMillis: Long): Flow<List<ReminderPlanEntity>> =
        state.map { rows -> rows.filter { it.planDate == planDate && it.status == pendingStatus && it.triggerAtMillis > nowMillis } }
    override fun observePendingPlansAfterDate(afterDate: String, pendingStatus: String, nowMillis: Long): Flow<List<ReminderPlanEntity>> =
        state.map { rows -> rows.filter { it.planDate > afterDate && it.status == pendingStatus && it.triggerAtMillis > nowMillis } }
    override suspend fun getById(id: String): ReminderPlanEntity? = state.value.firstOrNull { it.id == id }
    override suspend fun getPendingPlansByDateAfter(planDate: String, pendingStatus: String, nowMillis: Long): List<ReminderPlanEntity> =
        state.value.filter { it.planDate == planDate && it.status == pendingStatus && it.triggerAtMillis > nowMillis }
    override suspend fun getSchedulablePendingPlansByDateAfter(planDate: String, pendingStatus: String, nowMillis: Long): List<ReminderPlanEntity> =
        getPendingPlansByDateAfter(planDate, pendingStatus, nowMillis)
    override suspend fun getSchedulablePendingPlansAfter(pendingStatus: String, nowMillis: Long): List<ReminderPlanEntity> =
        state.value.filter { it.status == pendingStatus && it.triggerAtMillis > nowMillis }
    override suspend fun getFuturePendingPlansForReminder(reminderId: String, pendingStatus: String, nowMillis: Long): List<ReminderPlanEntity> =
        state.value.filter { it.reminderId == reminderId && it.status == pendingStatus && it.triggerAtMillis > nowMillis }
    override suspend fun getActivePlansForReminderDate(reminderId: String, planDate: String, canceledStatus: String): List<ReminderPlanEntity> =
        state.value.filter { it.reminderId == reminderId && it.planDate == planDate && it.status != canceledStatus }
    override suspend fun cancelPendingPlansForReminder(reminderId: String, updatedAt: Long, pendingStatus: String, canceledStatus: String): Int = 0
    override suspend fun cancelActivePlansForReminderDate(reminderId: String, planDate: String, updatedAt: Long, canceledStatus: String): Int = 0
    override suspend fun markPlanStatus(id: String, status: String, updatedAt: Long): Int {
        var changed = 0
        state.value = state.value.map {
            if (it.id == id) {
                changed += 1
                it.copy(status = status, updatedAt = updatedAt)
            } else {
                it
            }
        }
        return changed
    }
}
