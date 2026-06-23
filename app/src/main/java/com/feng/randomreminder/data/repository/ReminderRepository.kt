package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.mapper.toEntity
import com.feng.randomreminder.data.mapper.toRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReminderRepository(
    private val reminderDao: ReminderDao,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val idProvider: () -> String = { java.util.UUID.randomUUID().toString() }
) {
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
        return id
    }

    suspend fun updateReminder(
        id: String,
        content: String,
        rule: com.feng.randomreminder.domain.model.ReminderRule
    ) {
        val existing = reminderDao.getById(id) ?: return
        reminderDao.update(
            rule.toEntity(
                id = id,
                content = content.trim(),
                createdAt = existing.createdAt,
                updatedAt = clock(),
                deletedAt = existing.deletedAt
            )
        )
    }

    suspend fun softDeleteReminder(id: String) {
        reminderDao.softDeleteById(id = id, deletedAt = clock())
    }

    suspend fun updateEnabled(id: String, enabled: Boolean) {
        reminderDao.updateEnabled(id = id, enabled = enabled, updatedAt = clock())
    }
}
