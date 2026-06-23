package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.NotificationLogDao
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.NotificationLogEntity
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationLogRepositoryTest {
    @Test
    fun recordTriggeredStoresReminderSnapshot() = runTest {
        val dao = FakeNotificationLogDao()
        val repository = NotificationLogRepository(
            notificationLogDao = dao,
            clock = { 2_000L },
            idProvider = { "log-1" }
        )

        repository.recordTriggered(
            reminder = reminder(),
            plan = plan(),
            triggeredAtMillis = 2_000L
        )

        val log = dao.rows.single()
        assertEquals("log-1", log.id)
        assertEquals("reminder-1", log.reminderId)
        assertEquals("plan-1", log.planId)
        assertEquals("Drink water", log.titleSnapshot)
        assertEquals("Take a break", log.contentSnapshot)
        assertEquals("SCHEDULED", log.reminderTypeSnapshot)
        assertEquals("DAILY", log.repeatRuleSnapshot)
        assertEquals(1_500L, log.scheduledAtMillis)
        assertEquals(NotificationLogAction.TRIGGERED, log.action)
    }

    @Test
    fun repositoryReadsRealNotificationLogs() = runTest {
        val dao = FakeNotificationLogDao()
        dao.insert(
            notificationLog(
                id = "completed",
                action = NotificationLogAction.COMPLETED
            )
        )
        val repository = NotificationLogRepository(dao)

        val logs = repository.getLogs()

        assertEquals(1, logs.size)
        assertEquals("completed", logs.single().id)
        assertEquals(NotificationLogAction.COMPLETED, logs.single().action)
    }

    @Test
    fun recordMissedUsesOriginalScheduledTimeWithoutSchemaChanges() = runTest {
        val dao = FakeNotificationLogDao()
        val repository = NotificationLogRepository(
            notificationLogDao = dao,
            clock = { 5_000L },
            idProvider = { "missed-log" }
        )

        repository.recordMissed(
            reminder = reminder(),
            plan = plan(
                status = ReminderPlanStatus.PENDING,
                triggerAtMillis = 1_500L
            )
        )

        val log = dao.rows.single()
        assertEquals(NotificationLogAction.MISSED, log.action)
        assertEquals(1_500L, log.scheduledAtMillis)
        assertEquals(1_500L, log.triggeredAtMillis)
        assertEquals(5_000L, log.actionAtMillis)
    }
}

internal class FakeNotificationLogDao : NotificationLogDao {
    private val state = MutableStateFlow<List<NotificationLogEntity>>(emptyList())
    val rows: List<NotificationLogEntity> get() = state.value

    override suspend fun insert(log: NotificationLogEntity) {
        state.value = state.value.filterNot { it.id == log.id } + log
    }

    override fun observeAll(): Flow<List<NotificationLogEntity>> = state

    override suspend fun getAll(): List<NotificationLogEntity> =
        state.value.sortedWith(compareByDescending<NotificationLogEntity> { it.triggeredAtMillis }.thenByDescending { it.createdAtMillis })

    override suspend fun getById(id: String): NotificationLogEntity? =
        state.value.firstOrNull { it.id == id }
}

internal fun reminder(
    id: String = "reminder-1",
    enabled: Boolean = true,
    deletedAt: Long? = null
): ReminderEntity =
    ReminderEntity(
        id = id,
        title = "Drink water",
        content = "Take a break",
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

internal fun plan(
    id: String = "plan-1",
    reminderId: String = "reminder-1",
    status: String = ReminderPlanStatus.TRIGGERED,
    triggerAtMillis: Long = 1_500L
): ReminderPlanEntity =
    ReminderPlanEntity(
        id = id,
        reminderId = reminderId,
        planDate = "2026-06-24",
        triggerAtMillis = triggerAtMillis,
        status = status,
        createdAt = 100L,
        updatedAt = 100L
    )

internal fun notificationLog(
    id: String = "log-1",
    action: String = NotificationLogAction.TRIGGERED
): NotificationLogEntity =
    NotificationLogEntity(
        id = id,
        reminderId = "reminder-1",
        planId = "plan-1",
        titleSnapshot = "Drink water",
        contentSnapshot = "Take a break",
        reminderTypeSnapshot = "SCHEDULED",
        repeatRuleSnapshot = "DAILY",
        scheduledAtMillis = 1_500L,
        triggeredAtMillis = 2_000L,
        action = action,
        actionAtMillis = if (action == NotificationLogAction.TRIGGERED) null else 2_100L,
        snoozeUntilMillis = null,
        createdAtMillis = 2_000L
    )
