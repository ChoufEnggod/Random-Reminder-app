package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.dao.ReminderPlanDao
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.domain.model.TimeOfDay
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderRepositoryTest {
    private val today = LocalDate.of(1970, 1, 1)
    private val zoneId = ZoneId.of("UTC")

    @Test
    fun createReminderStoresScheduledRule() = runTest {
        val dao = FakeReminderDao()
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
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
    fun createReminderGeneratesTodayScheduledPlan() = runTest {
        val dao = FakeReminderDao()
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
            clock = { 100L },
            zoneId = zoneId,
            todayProvider = { today },
            idProvider = { "reminder-1" }
        )

        repository.createReminder(
            content = "drink water",
            rule = ScheduledReminderRule(
                id = "draft",
                title = "喝水",
                triggerTime = TimeOfDay(hour = 9, minute = 30),
                repeatRule = RepeatRule.Daily,
                isEnabled = true
            )
        )

        val plans = planDao.rawRows()
        assertEquals(1, plans.size)
        assertEquals("reminder-1", plans.single().reminderId)
        assertEquals("1970-01-01", plans.single().planDate)
        assertEquals(ReminderPlanStatus.PENDING, plans.single().status)
        assertEquals((9 * 60 + 30) * 60_000L, plans.single().triggerAtMillis)
    }

    @Test
    fun createPastOnceReminderGeneratesTomorrowPlan() = runTest {
        val date = LocalDate.of(2026, 6, 24)
        val now = date.atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()
        val dao = FakeReminderDao()
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
            clock = { now },
            zoneId = zoneId,
            todayProvider = { date },
            idProvider = { "reminder-1" }
        )

        repository.createReminder(
            content = "",
            rule = ScheduledReminderRule(
                id = "draft",
                title = "明早提醒",
                triggerTime = TimeOfDay(hour = 9, minute = 13),
                repeatRule = RepeatRule.Once,
                isEnabled = true
            )
        )

        val plan = planDao.rawRows().single()
        assertEquals("2026-06-25", plan.planDate)
        assertEquals(
            date.plusDays(1).atTime(9, 13).atZone(zoneId).toInstant().toEpochMilli(),
            plan.triggerAtMillis
        )
        assertEquals(date.plusDays(1), repository.lastCreatedPlanDate)
    }

    @Test
    fun createReminderGeneratesTodayRandomPlans() = runTest {
        val dao = FakeReminderDao()
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
            clock = { 100L },
            todayProvider = { today },
            idProvider = { "reminder-1" }
        )

        repository.createReminder(
            content = "stretch",
            rule = RandomReminderRule(
                id = "draft",
                title = "伸展",
                startTime = TimeOfDay(hour = 9, minute = 0),
                endTime = TimeOfDay(hour = 12, minute = 0),
                triggerCount = 3,
                minIntervalMinutes = 20,
                repeatRule = RepeatRule.Daily,
                isEnabled = true
            )
        )

        val plans = planDao.rawRows()
        assertEquals(3, plans.size)
        assertEquals(setOf("reminder-1"), plans.map { it.reminderId }.toSet())
        assertEquals(setOf("1970-01-01"), plans.map { it.planDate }.toSet())
        assertEquals(setOf(ReminderPlanStatus.PENDING), plans.map { it.status }.toSet())
    }

    @Test
    fun updateReminderKeepsCreatedAtAndUpdatesRandomRule() = runTest {
        var now = 100L
        val dao = FakeReminderDao()
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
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
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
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
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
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
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = RepoFakeReminderPlanDao()
        )

        assertEquals(emptyList<ReminderRecord>(), repository.observeReminders().first())
        assertNull(repository.observeReminder("deleted").first())
    }

    @Test
    fun softDeleteReminderSetsDeletedAtAndHidesRow() = runTest {
        var now = 100L
        val dao = FakeReminderDao()
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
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

    @Test
    fun softDeleteReminderCancelsPendingPlans() = runTest {
        var now = 100L
        val dao = FakeReminderDao()
        val planDao = RepoFakeReminderPlanDao()
        val repository = ReminderRepository(
            reminderDao = dao,
            reminderPlanDao = planDao,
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
        planDao.insertAll(
            listOf(
                reminderPlan(id = "past", triggerAtMillis = 250L),
                reminderPlan(id = "future", triggerAtMillis = 350L)
            )
        )

        now = 300L
        repository.softDeleteReminder("reminder-1")

        assertEquals(ReminderPlanStatus.CANCELED, planDao.rawRows().first { it.id == "past" }.status)
        assertEquals(ReminderPlanStatus.CANCELED, planDao.rawRows().first { it.id == "future" }.status)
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

    override suspend fun getActiveReminders(): List<ReminderEntity> =
        rows.value.filter { it.enabled && it.deletedAt == null }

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

private class RepoFakeReminderPlanDao : ReminderPlanDao {
    private val rows = MutableStateFlow<List<ReminderPlanEntity>>(emptyList())

    override suspend fun insertAll(plans: List<ReminderPlanEntity>): List<Long> {
        val result = mutableListOf<Long>()
        plans.forEach { plan ->
            if (rows.value.any { it.id == plan.id }) {
                result += -1L
            } else {
                rows.value = rows.value + plan
                result += rows.value.size.toLong()
            }
        }
        return result
    }

    override fun observePlansByDate(
        planDate: String,
        canceledStatus: String
    ): Flow<List<ReminderPlanEntity>> =
        rows.map { entities ->
            entities
                .filter { it.planDate == planDate && it.status != canceledStatus }
                .sortedBy { it.triggerAtMillis }
        }

    override suspend fun getPlansByDate(
        planDate: String,
        canceledStatus: String
    ): List<ReminderPlanEntity> =
        rows.value
            .filter { it.planDate == planDate && it.status != canceledStatus }
            .sortedBy { it.triggerAtMillis }

    override fun observePendingPlansByDateAfter(
        planDate: String,
        pendingStatus: String,
        nowMillis: Long
    ): Flow<List<ReminderPlanEntity>> =
        rows.map { entities ->
            entities
                .filter {
                    it.planDate == planDate &&
                        it.status == pendingStatus &&
                        it.triggerAtMillis > nowMillis
                }
                .sortedBy { it.triggerAtMillis }
        }

    override fun observePendingPlansAfterDate(
        afterDate: String,
        pendingStatus: String,
        nowMillis: Long
    ): Flow<List<ReminderPlanEntity>> =
        rows.map { entities ->
            entities
                .filter {
                    it.planDate > afterDate &&
                        it.status == pendingStatus &&
                        it.triggerAtMillis > nowMillis
                }
                .sortedBy { it.triggerAtMillis }
        }

    override suspend fun getById(id: String): ReminderPlanEntity? =
        rows.value.firstOrNull { it.id == id }

    override suspend fun getPendingPlansByDateAfter(
        planDate: String,
        pendingStatus: String,
        nowMillis: Long
    ): List<ReminderPlanEntity> =
        rows.value
            .filter {
                it.planDate == planDate &&
                    it.status == pendingStatus &&
                    it.triggerAtMillis > nowMillis
            }
            .sortedBy { it.triggerAtMillis }

    override suspend fun getSchedulablePendingPlansByDateAfter(
        planDate: String,
        pendingStatus: String,
        nowMillis: Long
    ): List<ReminderPlanEntity> =
        getPendingPlansByDateAfter(
            planDate = planDate,
            pendingStatus = pendingStatus,
            nowMillis = nowMillis
        )

    override suspend fun getSchedulablePendingPlansAfter(
        pendingStatus: String,
        nowMillis: Long
    ): List<ReminderPlanEntity> =
        rows.value
            .filter {
                it.status == pendingStatus &&
                    it.triggerAtMillis > nowMillis
            }
            .sortedBy { it.triggerAtMillis }

    override suspend fun getFuturePendingPlansForReminder(
        reminderId: String,
        pendingStatus: String,
        nowMillis: Long
    ): List<ReminderPlanEntity> =
        rows.value
            .filter {
                it.reminderId == reminderId &&
                    it.status == pendingStatus &&
                    it.triggerAtMillis > nowMillis
            }
            .sortedBy { it.triggerAtMillis }

    override suspend fun getActivePlansForReminderDate(
        reminderId: String,
        planDate: String,
        canceledStatus: String
    ): List<ReminderPlanEntity> =
        rows.value
            .filter { it.reminderId == reminderId && it.planDate == planDate && it.status != canceledStatus }
            .sortedBy { it.triggerAtMillis }

    override suspend fun cancelPendingPlansForReminder(
        reminderId: String,
        updatedAt: Long,
        pendingStatus: String,
        canceledStatus: String
    ): Int {
        var changed = 0
        rows.value = rows.value.map { existing ->
            if (
                existing.reminderId == reminderId &&
                existing.status == pendingStatus
            ) {
                changed += 1
                existing.copy(status = canceledStatus, updatedAt = updatedAt)
            } else {
                existing
            }
        }
        return changed
    }

    override suspend fun cancelActivePlansForReminderDate(
        reminderId: String,
        planDate: String,
        updatedAt: Long,
        canceledStatus: String
    ): Int {
        var changed = 0
        rows.value = rows.value.map { existing ->
            if (
                existing.reminderId == reminderId &&
                existing.planDate == planDate &&
                existing.status != canceledStatus
            ) {
                changed += 1
                existing.copy(status = canceledStatus, updatedAt = updatedAt)
            } else {
                existing
            }
        }
        return changed
    }

    override suspend fun markPlanStatus(
        id: String,
        status: String,
        updatedAt: Long
    ): Int {
        var changed = 0
        rows.value = rows.value.map { existing ->
            if (existing.id == id) {
                changed += 1
                existing.copy(status = status, updatedAt = updatedAt)
            } else {
                existing
            }
        }
        return changed
    }

    fun rawRows(): List<ReminderPlanEntity> = rows.value
}

private fun reminderPlan(
    id: String,
    triggerAtMillis: Long,
    reminderId: String = "reminder-1"
): ReminderPlanEntity =
    ReminderPlanEntity(
        id = id,
        reminderId = reminderId,
        planDate = "1970-01-01",
        triggerAtMillis = triggerAtMillis,
        status = ReminderPlanStatus.PENDING,
        createdAt = 100L,
        updatedAt = 100L
    )
