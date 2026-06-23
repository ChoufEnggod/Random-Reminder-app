package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.domain.model.TimeOfDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderRepositoryTest {
    @Test
    fun createReminderStoresScheduledRule() = runTest {
        val dao = FakeReminderDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            clock = { 100L },
            idProvider = { "reminder-1" }
        )

        repository.createReminder(
            content = "  drink water  ",
            rule = ScheduledReminderRule(
                id = "draft",
                title = "喝水",
                triggerTime = TimeOfDay(hour = 9, minute = 30),
                repeatRule = RepeatRule.Daily,
                isEnabled = true
            )
        )

        val saved = repository.observeReminders().first().single()
        assertEquals("reminder-1", saved.id)
        assertEquals("喝水", saved.title)
        assertEquals("drink water", saved.content)
        assertEquals(TimeOfDay(hour = 9, minute = 30), (saved.rule as ScheduledReminderRule).triggerTime)
        assertEquals(100L, saved.createdAt)
        assertEquals(100L, saved.updatedAt)
    }

    @Test
    fun updateReminderKeepsCreatedAtAndUpdatesRandomRule() = runTest {
        var now = 100L
        val dao = FakeReminderDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            clock = { now },
            idProvider = { "reminder-1" }
        )
        repository.createReminder(
            content = "first",
            rule = ScheduledReminderRule(
                id = "draft",
                title = "旧标题",
                triggerTime = TimeOfDay(hour = 8, minute = 0),
                repeatRule = RepeatRule.Once,
                isEnabled = true
            )
        )

        now = 200L
        repository.updateReminder(
            id = "reminder-1",
            content = "updated",
            rule = RandomReminderRule(
                id = "draft",
                title = "新标题",
                startTime = TimeOfDay(hour = 9, minute = 0),
                endTime = TimeOfDay(hour = 18, minute = 0),
                triggerCount = 3,
                minIntervalMinutes = 30,
                repeatRule = RepeatRule.Weekly(setOf(1, 2, 3, 4, 5)),
                isEnabled = true
            )
        )

        val updated = repository.observeReminder("reminder-1").first()
        val randomRule = updated?.rule as RandomReminderRule
        assertEquals("新标题", updated.title)
        assertEquals("updated", updated.content)
        assertEquals(TimeOfDay(hour = 9, minute = 0), randomRule.startTime)
        assertEquals(TimeOfDay(hour = 18, minute = 0), randomRule.endTime)
        assertEquals(3, randomRule.triggerCount)
        assertEquals(30, randomRule.minIntervalMinutes)
        assertEquals(100L, updated.createdAt)
        assertEquals(200L, updated.updatedAt)
    }

    @Test
    fun updateReminderKeepsEnabledState() = runTest {
        var now = 100L
        val dao = FakeReminderDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            clock = { now },
            idProvider = { "reminder-1" }
        )
        repository.createReminder(
            content = "first",
            rule = ScheduledReminderRule(
                id = "draft",
                title = "旧标题",
                triggerTime = TimeOfDay(hour = 8, minute = 0),
                repeatRule = RepeatRule.Once,
                isEnabled = true
            )
        )

        now = 150L
        repository.updateEnabled("reminder-1", false)
        now = 200L
        repository.updateReminder(
            id = "reminder-1",
            content = "updated",
            rule = ScheduledReminderRule(
                id = "draft",
                title = "新标题",
                triggerTime = TimeOfDay(hour = 9, minute = 0),
                repeatRule = RepeatRule.Daily,
                isEnabled = false
            )
        )

        val updated = repository.observeReminder("reminder-1").first()
        assertEquals(false, updated?.rule?.isEnabled)
        assertEquals(false, dao.rawRows().single().enabled)
    }

    @Test
    fun updateEnabledKeepsReminderVisibleAndOnlyChangesEnabledState() = runTest {
        var now = 100L
        val dao = FakeReminderDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            clock = { now },
            idProvider = { "reminder-1" }
        )
        repository.createReminder(
            content = "active",
            rule = ScheduledReminderRule(
                id = "draft",
                title = "active",
                triggerTime = TimeOfDay(hour = 8, minute = 0),
                repeatRule = RepeatRule.Once,
                isEnabled = true
            )
        )

        now = 250L
        repository.updateEnabled("reminder-1", false)

        val visible = repository.observeReminders().first().single()
        assertEquals(false, visible.rule.isEnabled)
        assertEquals(null, dao.rawRows().single().deletedAt)
        assertEquals(250L, dao.rawRows().single().updatedAt)
    }

    @Test
    fun observeReminderIgnoresSoftDeletedRows() = runTest {
        val dao = FakeReminderDao()
        dao.insert(
            ReminderEntity(
                id = "deleted",
                title = "deleted",
                content = "",
                reminderType = "SCHEDULED",
                repeatRule = "DAILY",
                fixedTime = 60,
                randomStartTime = null,
                randomEndTime = null,
                randomCount = null,
                minIntervalMinutes = null,
                enabled = true,
                createdAt = 1L,
                updatedAt = 1L,
                deletedAt = 2L
            )
        )
        val repository = ReminderRepository(reminderDao = dao)

        assertEquals(emptyList<ReminderRecord>(), repository.observeReminders().first())
        assertNull(repository.observeReminder("deleted").first())
    }

    @Test
    fun softDeleteReminderSetsDeletedAtAndHidesRow() = runTest {
        var now = 100L
        val dao = FakeReminderDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            clock = { now },
            idProvider = { "reminder-1" }
        )
        repository.createReminder(
            content = "active",
            rule = ScheduledReminderRule(
                id = "draft",
                title = "active",
                triggerTime = TimeOfDay(hour = 8, minute = 0),
                repeatRule = RepeatRule.Once,
                isEnabled = true
            )
        )

        now = 300L
        repository.softDeleteReminder("reminder-1")

        assertEquals(emptyList<ReminderRecord>(), repository.observeReminders().first())
        assertNull(repository.observeReminder("reminder-1").first())
        assertEquals(300L, dao.rawRows().single().deletedAt)
    }
}

private class FakeReminderDao : ReminderDao {
    private val rows = MutableStateFlow<List<ReminderEntity>>(emptyList())

    override suspend fun insert(reminder: ReminderEntity) {
        rows.value = rows.value.filterNot { it.id == reminder.id } + reminder
    }

    override suspend fun update(reminder: ReminderEntity) {
        rows.value = rows.value.map { existing ->
            if (existing.id == reminder.id) reminder else existing
        }
    }

    override fun observeAll(): Flow<List<ReminderEntity>> =
        rows.map { entities ->
            entities
                .filter { it.deletedAt == null }
                .sortedByDescending { it.createdAt }
        }

    override fun observeById(id: String): Flow<ReminderEntity?> =
        rows.map { entities ->
            entities.firstOrNull { it.id == id && it.deletedAt == null }
        }

    override suspend fun getById(id: String): ReminderEntity? =
        rows.value.firstOrNull { it.id == id && it.deletedAt == null }

    override suspend fun softDeleteById(id: String, deletedAt: Long): Int {
        var changed = 0
        rows.value = rows.value.map { existing ->
            if (existing.id == id && existing.deletedAt == null) {
                changed += 1
                existing.copy(
                    updatedAt = deletedAt,
                    deletedAt = deletedAt
                )
            } else {
                existing
            }
        }
        return changed
    }

    override suspend fun updateEnabled(id: String, enabled: Boolean, updatedAt: Long): Int {
        var changed = 0
        rows.value = rows.value.map { existing ->
            if (existing.id == id && existing.deletedAt == null) {
                changed += 1
                existing.copy(
                    enabled = enabled,
                    updatedAt = updatedAt
                )
            } else {
                existing
            }
        }
        return changed
    }

    fun rawRows(): List<ReminderEntity> = rows.value
}
