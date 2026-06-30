package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.dao.ReminderPlanDao
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.mapper.toEntity
import com.feng.randomreminder.data.mapper.toRecord
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.notification.ReminderScheduler
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReminderRepository(
    private val reminderDao: ReminderDao,
    private val reminderPlanDao: ReminderPlanDao,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val todayProvider: () -> LocalDate = { LocalDate.now(zoneId) },
    private val idProvider: () -> String = { java.util.UUID.randomUUID().toString() },
    private val reminderScheduler: ReminderScheduler? = null
) {
    var lastScheduleResult: com.feng.randomreminder.notification.ReminderScheduleResult? = null
        private set
    var lastCreatedPlanDate: LocalDate? = null
        private set

    private val reminderPlanRepository = ReminderPlanRepository(
        reminderDao = reminderDao,
        reminderPlanDao = reminderPlanDao,
        clock = clock,
        zoneId = zoneId
    )

    fun observeReminders(): Flow<List<ReminderRecord>> =
        reminderDao.observeAll().map { entities ->
            entities.map { it.toRecord() }
        }

    fun observeReminder(id: String): Flow<ReminderRecord?> =
        reminderDao.observeById(id).map { entity ->
            entity?.toRecord()
        }

    suspend fun createReminder(
        content: String,
        rule: com.feng.randomreminder.domain.model.ReminderRule
    ): String {
        val now = clock()
        val today = todayProvider()
        val currentTime = Instant.ofEpochMilli(now).atZone(zoneId).toLocalTime()
        val planDate = if (
            rule is ScheduledReminderRule &&
            rule.repeatRule == RepeatRule.Once &&
            rule.triggerTime.toMinuteOfDay() <= currentTime.hour * 60 + currentTime.minute
        ) {
            today.plusDays(1)
        } else {
            today
        }
        val createdAt = if (planDate == today) {
            now
        } else {
            planDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        }
        val id = idProvider()
        reminderDao.insert(
            rule.toEntity(
                id = id,
                content = content.trim(),
                createdAt = createdAt,
                updatedAt = now,
                deletedAt = null
            )
        )
        reminderPlanRepository.generatePlansForDate(planDate)
        lastCreatedPlanDate = planDate
        scheduleFuturePendingPlansForToday()
        return id
    }

    suspend fun updateReminder(
        id: String,
        content: String,
        rule: com.feng.randomreminder.domain.model.ReminderRule
    ) {
        val existing = reminderDao.getById(id) ?: return
        val now = clock()
        val today = todayProvider()
        reminderDao.update(
            rule.toEntity(
                id = id,
                content = content.trim(),
                createdAt = existing.createdAt,
                updatedAt = now,
                deletedAt = existing.deletedAt
            )
        )
        cancelPendingPlans(id = id, updatedAt = now)
        reminderPlanDao.cancelActivePlansForReminderDate(
            reminderId = id,
            planDate = today.toString(),
            updatedAt = now,
            canceledStatus = ReminderPlanStatus.CANCELED
        )
        reminderPlanRepository.generatePlansForDate(today)
        scheduleFuturePendingPlansForToday()
    }

    suspend fun softDeleteReminder(id: String) {
        val now = clock()
        reminderDao.softDeleteById(id = id, deletedAt = now)
        cancelPendingPlans(id = id, updatedAt = now)
    }

    suspend fun updateEnabled(id: String, enabled: Boolean) {
        val now = clock()
        reminderDao.updateEnabled(id = id, enabled = enabled, updatedAt = now)
        if (!enabled) {
            cancelPendingPlans(id = id, updatedAt = now)
        } else {
            reminderPlanRepository.generatePlansForDate(todayProvider())
            scheduleFuturePendingPlansForToday()
        }
    }

    private suspend fun cancelPendingPlans(id: String, updatedAt: Long) {
        val pendingPlans = reminderPlanDao.getFuturePendingPlansForReminder(
            reminderId = id,
            nowMillis = updatedAt,
            pendingStatus = ReminderPlanStatus.PENDING
        )
        reminderScheduler?.cancelPlans(pendingPlans)
        reminderPlanDao.cancelPendingPlansForReminder(
            reminderId = id,
            updatedAt = updatedAt,
            pendingStatus = ReminderPlanStatus.PENDING,
            canceledStatus = ReminderPlanStatus.CANCELED
        )
    }

    private suspend fun scheduleFuturePendingPlansForToday() {
        val scheduler = reminderScheduler ?: return
        val now = clock()
        val plans = reminderPlanDao.getSchedulablePendingPlansAfter(
            pendingStatus = ReminderPlanStatus.PENDING,
            nowMillis = now
        )
        lastScheduleResult = scheduler.scheduleFuturePendingPlans(plans)
    }
}
