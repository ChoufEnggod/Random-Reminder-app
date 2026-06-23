package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.dao.ReminderPlanDao
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlanRepositoryTest {
    private val zoneId = ZoneId.of("Asia/Singapore")
    private val today = LocalDate.of(2026, 6, 23)
    private val todayStartMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli()

    @Test
    fun scheduledReminderGeneratesOnePlanForToday() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(fixedTime = 9 * 60 + 30))
        val repository = createRepository(reminderDao, planDao)

        val inserted = repository.generatePlansForDate(today)

        val plans = repository.observePlansForDate(today).first()
        assertEquals(1, inserted)
        assertEquals(1, plans.size)
        assertEquals(todayStartMillis + (9 * 60 + 30) * 60_000L, plans.single().triggerAtMillis)
    }

    @Test
    fun randomReminderGeneratesPlanCountFromRule() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(randomReminder(randomCount = 3))
        val repository = createRepository(reminderDao, planDao)

        repository.generatePlansForDate(today)

        assertEquals(3, repository.observePlansForDate(today).first().size)
    }

    @Test
    fun randomReminderAllowsFivePlansForSameReminderAndDate() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(
            randomReminder(
                randomStartTime = 9 * 60,
                randomEndTime = 18 * 60,
                randomCount = 5
            )
        )
        val repository = createRepository(reminderDao, planDao)

        val inserted = repository.generatePlansForDate(today)

        val plans = repository.observePlansForDate(today).first()
        assertEquals(5, inserted)
        assertEquals(5, plans.size)
        assertEquals(1, plans.map { it.reminderId }.distinct().size)
        assertEquals(1, plans.map { it.planDate }.distinct().size)
    }

    @Test
    fun randomReminderPlansStayInsideStartInclusiveEndExclusiveRange() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(
            randomReminder(
                randomStartTime = 9 * 60,
                randomEndTime = 12 * 60,
                randomCount = 3
            )
        )
        val repository = createRepository(reminderDao, planDao)

        repository.generatePlansForDate(today)

        val startMillis = todayStartMillis + 9 * 60 * 60_000L
        val endMillis = todayStartMillis + 12 * 60 * 60_000L
        val plans = repository.observePlansForDate(today).first()
        assertTrue(plans.all { it.triggerAtMillis >= startMillis })
        assertTrue(plans.all { it.triggerAtMillis < endMillis })
    }

    @Test
    fun disabledReminderDoesNotGeneratePlan() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(enabled = false))
        val repository = createRepository(reminderDao, planDao)

        val inserted = repository.generatePlansForDate(today)

        assertEquals(0, inserted)
        assertEquals(emptyList<ReminderPlanRecord>(), repository.observePlansForDate(today).first())
    }

    @Test
    fun softDeletedReminderDoesNotGeneratePlan() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(deletedAt = 200L))
        val repository = createRepository(reminderDao, planDao)

        val inserted = repository.generatePlansForDate(today)

        assertEquals(0, inserted)
        assertEquals(emptyList<ReminderPlanRecord>(), repository.observePlansForDate(today).first())
    }

    @Test
    fun weeklyReminderDoesNotGenerateWhenDateDoesNotMatch() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(repeatRule = "WEEKLY:1"))
        val repository = createRepository(reminderDao, planDao)

        val inserted = repository.generatePlansForDate(today)

        assertEquals(0, inserted)
        assertEquals(emptyList<ReminderPlanRecord>(), repository.observePlansForDate(today).first())
    }

    @Test
    fun weeklyWednesdayReminderGeneratesOnWednesday() = runTest {
        val wednesday = LocalDate.of(2026, 6, 24)
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(repeatRule = "WEEKLY:3"))
        val repository = createRepository(reminderDao, planDao)

        val inserted = repository.generatePlansForDate(wednesday)

        assertEquals(1, inserted)
        assertEquals(1, repository.observePlansForDate(wednesday).first().size)
    }

    @Test
    fun weeklyWednesdayReminderDoesNotGenerateOnNonWednesday() = runTest {
        val thursday = LocalDate.of(2026, 6, 25)
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(repeatRule = "WEEKLY:3"))
        val repository = createRepository(reminderDao, planDao)

        val inserted = repository.generatePlansForDate(thursday)

        assertEquals(0, inserted)
        assertEquals(emptyList<ReminderPlanRecord>(), repository.observePlansForDate(thursday).first())
    }

    @Test
    fun workdayWeekendDailyAndOnceRepeatRulesKeepExistingPlanLogic() = runTest {
        val saturday = LocalDate.of(2026, 6, 27)
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(id = "daily", repeatRule = "DAILY"))
        reminderDao.insert(scheduledReminder(id = "once", repeatRule = "ONCE"))
        reminderDao.insert(scheduledReminder(id = "workday", repeatRule = "WEEKLY:1,2,3,4,5"))
        reminderDao.insert(scheduledReminder(id = "weekend", repeatRule = "WEEKLY:6,7"))
        val repository = createRepository(reminderDao, planDao)

        val inserted = repository.generatePlansForDate(saturday)

        val reminderIds = repository.observePlansForDate(saturday).first().map { it.reminderId }.toSet()
        assertEquals(2, inserted)
        assertEquals(setOf("daily", "weekend"), reminderIds)
    }

    @Test
    fun repeatedGenerationForSameDayDoesNotInsertDuplicates() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(randomReminder(randomCount = 2))
        val repository = createRepository(reminderDao, planDao)

        assertEquals(2, repository.generatePlansForDate(today))
        assertEquals(0, repository.generatePlansForDate(today))

        assertEquals(2, repository.observePlansForDate(today).first().size)
    }

    @Test
    fun scheduledReminderAfterCurrentTimeGeneratesTodayPlan() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(fixedTime = 10 * 60))
        val repository = createRepository(
            reminderDao = reminderDao,
            planDao = planDao,
            clock = { todayStartMillis + 9 * 60 * 60_000L }
        )

        val inserted = repository.generatePlansForDate(today)

        assertEquals(1, inserted)
        assertEquals(todayStartMillis + 10 * 60 * 60_000L, repository.observePlansForDate(today).first().single().triggerAtMillis)
    }

    @Test
    fun scheduledReminderBeforeCurrentTimeStillGeneratesTodayPlan() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(fixedTime = 8 * 60))
        val repository = createRepository(
            reminderDao = reminderDao,
            planDao = planDao,
            clock = { todayStartMillis + 9 * 60 * 60_000L }
        )

        val inserted = repository.generatePlansForDate(today)

        assertEquals(1, inserted)
        assertEquals(todayStartMillis + 8 * 60 * 60_000L, repository.observePlansForDate(today).first().single().triggerAtMillis)
    }

    @Test
    fun randomReminderPastTimeRangeStillGeneratesTodayPlans() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(
            randomReminder(
                randomStartTime = 8 * 60,
                randomEndTime = 9 * 60,
                randomCount = 2
            )
        )
        val repository = createRepository(
            reminderDao = reminderDao,
            planDao = planDao,
            clock = { todayStartMillis + 10 * 60 * 60_000L }
        )

        val inserted = repository.generatePlansForDate(today)

        assertEquals(2, inserted)
        assertEquals(2, repository.observePlansForDate(today).first().size)
    }

    @Test
    fun updatingReminderCancelsFuturePendingPlans() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(id = "reminder-1", fixedTime = 9 * 60))
        val planRepository = createRepository(reminderDao, planDao)
        planRepository.generatePlansForDate(today)
        val reminderRepository = ReminderRepository(
            reminderDao = reminderDao,
            reminderPlanDao = planDao,
            clock = { todayStartMillis },
            zoneId = zoneId,
            todayProvider = { today }
        )

        reminderRepository.updateReminder(
            id = "reminder-1",
            content = "updated",
            rule = com.feng.randomreminder.domain.model.ScheduledReminderRule(
                id = "reminder-1",
                title = "updated",
                triggerTime = com.feng.randomreminder.domain.model.TimeOfDay(10, 0),
                repeatRule = com.feng.randomreminder.domain.model.RepeatRule.Daily,
                isEnabled = true
            )
        )

        val activePlans = planRepository.observePlansForDate(today).first()
        assertEquals(1, activePlans.size)
        assertEquals(todayStartMillis + 10 * 60 * 60_000L, activePlans.single().triggerAtMillis)
        assertEquals(1, planDao.rawRows().count { it.status == ReminderPlanStatus.CANCELED })
        assertEquals(1, planDao.rawRows().count { it.status == ReminderPlanStatus.PENDING })
    }

    private fun createRepository(
        reminderDao: PlanFakeReminderDao,
        planDao: FakeReminderPlanDao,
        clock: () -> Long = { 1_000L }
    ): ReminderPlanRepository =
        ReminderPlanRepository(
            reminderDao = reminderDao,
            reminderPlanDao = planDao,
            clock = clock,
            zoneId = zoneId,
            randomProvider = { _, _ -> Random(7) }
        )

    private fun scheduledReminder(
        id: String = "reminder-1",
        fixedTime: Int = 9 * 60,
        repeatRule: String = "DAILY",
        enabled: Boolean = true,
        deletedAt: Long? = null
    ): ReminderEntity =
        ReminderEntity(
            id = id,
            title = "scheduled",
            content = "",
            reminderType = "SCHEDULED",
            repeatRule = repeatRule,
            fixedTime = fixedTime,
            randomStartTime = null,
            randomEndTime = null,
            randomCount = null,
            minIntervalMinutes = null,
            enabled = enabled,
            createdAt = todayStartMillis,
            updatedAt = todayStartMillis,
            deletedAt = deletedAt
        )

    private fun randomReminder(
        randomStartTime: Int = 9 * 60,
        randomEndTime: Int = 12 * 60,
        randomCount: Int = 2
    ): ReminderEntity =
        ReminderEntity(
            id = "random-1",
            title = "random",
            content = "",
            reminderType = "RANDOM",
            repeatRule = "DAILY",
            fixedTime = null,
            randomStartTime = randomStartTime,
            randomEndTime = randomEndTime,
            randomCount = randomCount,
            minIntervalMinutes = 20,
            enabled = true,
            createdAt = todayStartMillis,
            updatedAt = todayStartMillis,
            deletedAt = null
        )
}

private class PlanFakeReminderDao : ReminderDao {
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
                existing.copy(updatedAt = deletedAt, deletedAt = deletedAt)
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
                existing.copy(enabled = enabled, updatedAt = updatedAt)
            } else {
                existing
            }
        }
        return changed
    }
}

private class FakeReminderPlanDao : ReminderPlanDao {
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

    override suspend fun getActivePlansForReminderDate(
        reminderId: String,
        planDate: String,
        canceledStatus: String
    ): List<ReminderPlanEntity> =
        rows.value
            .filter { it.reminderId == reminderId && it.planDate == planDate && it.status != canceledStatus }
            .sortedBy { it.triggerAtMillis }

    override suspend fun cancelFuturePendingPlansForReminder(
        reminderId: String,
        nowMillis: Long,
        updatedAt: Long,
        pendingStatus: String,
        canceledStatus: String
    ): Int {
        var changed = 0
        rows.value = rows.value.map { existing ->
            if (
                existing.reminderId == reminderId &&
                existing.triggerAtMillis > nowMillis &&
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

    fun rawRows(): List<ReminderPlanEntity> = rows.value
}
