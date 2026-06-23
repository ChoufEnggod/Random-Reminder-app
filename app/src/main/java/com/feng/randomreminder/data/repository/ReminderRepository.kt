package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.dao.ReminderPlanDao
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.mapper.toEntity
import com.feng.randomreminder.data.mapper.toRecord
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
    private val idProvider: () -> String = { java.util.UUID.randomUUID().toString() }
) {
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
        val id = idProvider()
        reminderDao.insert(
            rule.toEntity(
                id = id,
                content = content.trim(),
                createdAt = now,
                updatedAt = now,
                deletedAt = null
            )
        )
        reminderPlanRepository.generatePlansForDate(todayProvider())
        return id
    }

    suspend fun updateReminder(
        id: String,
        content: String,
        rule: com.feng.randomreminder.domain.model.ReminderRule
    ) {
        val existing = reminderDao.getById(id) ?: return
        val now = clock()
        reminderDao.update(
            rule.toEntity(
                id = id,
                content = content.trim(),
                createdAt = existing.createdAt,
                updatedAt = now,
                deletedAt = existing.deletedAt
            )
        )
        cancelFuturePendingPlans(id = id, updatedAt = now)
        reminderPlanRepository.generatePlansForDate(todayProvider())
    }

    suspend fun softDeleteReminder(id: String) {
        val now = clock()
        reminderDao.softDeleteById(id = id, deletedAt = now)
        cancelFuturePendingPlans(id = id, updatedAt = now)
    }

    suspend fun updateEnabled(id: String, enabled: Boolean) {
        val now = clock()
        reminderDao.updateEnabled(id = id, enabled = enabled, updatedAt = now)
        if (!enabled) {
            cancelFuturePendingPlans(id = id, updatedAt = now)
        }
    }

    private suspend fun cancelFuturePendingPlans(id: String, updatedAt: Long) {
        reminderPlanDao.cancelFuturePendingPlansForReminder(
            reminderId = id,
            nowMillis = updatedAt,
            updatedAt = updatedAt,
            pendingStatus = ReminderPlanStatus.PENDING,
            canceledStatus = ReminderPlanStatus.CANCELED
        )
    }
}
