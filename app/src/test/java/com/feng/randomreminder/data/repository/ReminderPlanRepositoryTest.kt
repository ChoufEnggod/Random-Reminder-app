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
    fun randomReminderCountFiveDoesNotDoubleWhenGeneratedRepeatedly() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(
            randomReminder(
                randomStartTime = 9 * 60,
                randomEndTime = 10 * 60,
                randomCount = 5,
                minIntervalMinutes = 5
            )
        )
        val repository = createRepository(reminderDao, planDao)

        assertEquals(5, repository.generatePlansForDate(today))
        assertEquals(0, repository.generatePlansForDate(today))
        assertEquals(0, repository.generatePlansForDate(today))

        val plans = repository.observeFuturePendingPlansForDate(today, nowMillis = 0L).first()
        assertEquals(5, plans.size)
        assertEquals(5, plans.map { it.id }.toSet().size)
    }

    @Test
    fun randomReminderCountSixDoesNotDoubleWhenGeneratedRepeatedly() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(
            randomReminder(
                randomStartTime = 9 * 60,
                randomEndTime = 10 * 60,
                randomCount = 6,
                minIntervalMinutes = 5
            )
        )
        val repository = createRepository(reminderDao, planDao)

        assertEquals(6, repository.generatePlansForDate(today))
        assertEquals(0, repository.generatePlansForDate(today))

        val plans = repository.observeFuturePendingPlansForDate(today, nowMillis = 0L).first()
        assertEquals(6, plans.size)
        assertEquals(6, plans.map { it.id }.toSet().size)
    }

    @Test
    fun futurePlanFeedOnlyIncludesPendingPlans() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        val repository = createRepository(reminderDao, planDao)
        reminderDao.insert(scheduledReminder())
        planDao.insertAll(
            listOf(
                planRow(id = "pending", status = ReminderPlanStatus.PENDING, triggerAtMillis = todayStartMillis + 1_000L),
                planRow(id = "triggered", status = ReminderPlanStatus.TRIGGERED, triggerAtMillis = todayStartMillis + 2_000L),
                planRow(id = "skipped", status = ReminderPlanStatus.SKIPPED, triggerAtMillis = todayStartMillis + 3_000L),
                planRow(id = "snoozed", status = ReminderPlanStatus.SNOOZED, triggerAtMillis = todayStartMillis + 4_000L)
            )
        )

        val plans = repository.observeFuturePendingPlansForDate(today, nowMillis = todayStartMillis).first()

        assertEquals(listOf("pending"), plans.map { it.id })
    }

    @Test
    fun planTabFeedOnlyIncludesPendingPlansAfterTodayInTimeOrder() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        val repository = createRepository(reminderDao, planDao)
        reminderDao.insert(scheduledReminder())
        planDao.insertAll(
            listOf(
                planRow(
                    id = "today",
                    status = ReminderPlanStatus.PENDING,
                    triggerAtMillis = todayStartMillis + 1_000L
                ),
                planRow(
                    id = "later",
                    status = ReminderPlanStatus.PENDING,
                    triggerAtMillis = todayStartMillis + 2 * 86_400_000L,
                    planDate = today.plusDays(2)
                ),
                planRow(
                    id = "tomorrow",
                    status = ReminderPlanStatus.PENDING,
                    triggerAtMillis = todayStartMillis + 86_400_000L,
                    planDate = today.plusDays(1)
                ),
                planRow(
                    id = "completed",
                    status = ReminderPlanStatus.TRIGGERED,
                    triggerAtMillis = todayStartMillis + 86_500_000L,
                    planDate = today.plusDays(1)
                )
            )
        )

        val plans = repository.observePendingPlansAfterDate(today, nowMillis = todayStartMillis).first()

        assertEquals(listOf("tomorrow", "later"), plans.map { it.id })
    }

    @Test
    fun compensationGenerationDoesNotDoubleExistingRandomPlans() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(
            randomReminder(
                randomStartTime = 9 * 60,
                randomEndTime = 10 * 60,
                randomCount = 5,
                minIntervalMinutes = 5
            )
        )
        val createPathRepository = createRepository(reminderDao, planDao)
        val compensationRepository = createRepository(reminderDao, planDao)

        assertEquals(5, createPathRepository.generatePlansForDate(today))
        assertEquals(0, compensationRepository.generatePlansForDate(today))

        assertEquals(5, planDao.rawRows().count { it.status == ReminderPlanStatus.PENDING })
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
    fun scheduledReminderBeforeCurrentTimeSkipsTodayPlan() = runTest {
        val reminderDao = PlanFakeReminderDao()
        val planDao = FakeReminderPlanDao()
        reminderDao.insert(scheduledReminder(fixedTime = 8 * 60))
        val repository = createRepository(
            reminderDao = reminderDao,
            planDao = planDao,
            clock = { todayStartMillis + 9 * 60 * 60_000L }
        )

        val inserted = repository.generatePlansForDate(today)

        assertEquals(0, inserted)
        assertEquals(emptyList<ReminderPlanRecord>(), repository.observePlansForDate(today).first())
        assertEquals(
            ReminderPlanGenerationSkipReason.PastOrNow,
            repository.lastGenerationReport.skipped.single().reason
        )
    }

    @Test
    fun randomReminderPastTimeRangeSkipsTodayPlans() = runTest {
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

        assertEquals(0, inserted)
        assertEquals(emptyList<ReminderPlanRecord>(), repository.observePlansForDate(today).first())
        assertEquals(
            ReminderPlanGenerationSkipReason.PastOrNow,
            repository.lastGenerationReport.skipped.single().reason
        )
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
        randomCount: Int = 2,
        minIntervalMinutes: Int = 20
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
            minIntervalMinutes = minIntervalMinutes,
            enabled = true,
            createdAt = todayStartMillis,
            updatedAt = todayStartMillis,
            deletedAt = null
        )

    private fun planRow(
        id: String,
        status: String,
        triggerAtMillis: Long,
        planDate: LocalDate = today
    ): ReminderPlanEntity =
        ReminderPlanEntity(
            id = id,
            reminderId = "reminder-1",
            planDate = planDate.toString(),
            triggerAtMillis = triggerAtMillis,
            status = status,
            createdAt = todayStartMillis,
            updatedAt = todayStartMillis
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
