package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.dao.ReminderPlanDao
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.domain.model.ReminderType
import com.feng.randomreminder.domain.model.TimeOfDay
import com.feng.randomreminder.domain.rule.RandomScheduleGenerator
import com.feng.randomreminder.domain.rule.RandomScheduleResult
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

class ReminderPlanRepository(
    private val reminderDao: ReminderDao,
    private val reminderPlanDao: ReminderPlanDao,
    private val scheduleGenerator: RandomScheduleGenerator = RandomScheduleGenerator(),
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val randomProvider: (ReminderEntity, LocalDate) -> Random = { reminder, date ->
        Random(stableRandomSeed(reminder.id, date.toString(), reminder.updatedAt))
    }
) {
    var lastGenerationReport: ReminderPlanGenerationReport = ReminderPlanGenerationReport()
        private set

    fun observePlansForDate(date: LocalDate): Flow<List<ReminderPlanRecord>> =
        reminderPlanDao.observePlansByDate(
            planDate = date.toString(),
            canceledStatus = ReminderPlanStatus.CANCELED
        ).map { plans ->
            plans.map { it.toRecord() }
        }

    fun observeFuturePendingPlansForDate(
        date: LocalDate,
        nowMillis: Long
    ): Flow<List<ReminderPlanRecord>> =
        reminderPlanDao.observePendingPlansByDateAfter(
            planDate = date.toString(),
            pendingStatus = ReminderPlanStatus.PENDING,
            nowMillis = nowMillis
        ).map { plans ->
            plans.map { it.toRecord() }
        }

    fun observePendingPlansAfterDate(
        date: LocalDate,
        nowMillis: Long
    ): Flow<List<ReminderPlanRecord>> =
        reminderPlanDao.observePendingPlansAfterDate(
            afterDate = date.toString(),
            pendingStatus = ReminderPlanStatus.PENDING,
            nowMillis = nowMillis
        ).map { plans ->
            plans.map { it.toRecord() }
        }

    suspend fun generatePlansForDate(date: LocalDate = LocalDate.now(zoneId)): Int {
        val reminders = reminderDao.getActiveReminders()
        var insertedCount = 0
        val skipped = mutableListOf<ReminderPlanGenerationSkip>()

        reminders.forEach { reminder ->
            if (!reminder.appliesTo(date)) {
                skipped += ReminderPlanGenerationSkip(
                    reminderId = reminder.id,
                    reason = ReminderPlanGenerationSkipReason.RepeatRuleNotMatched
                )
                return@forEach
            }

            val existingPlans = reminderPlanDao.getActivePlansForReminderDate(
                reminderId = reminder.id,
                planDate = date.toString(),
                canceledStatus = ReminderPlanStatus.CANCELED
            )
            if (existingPlans.isNotEmpty()) {
                skipped += ReminderPlanGenerationSkip(
                    reminderId = reminder.id,
                    reason = ReminderPlanGenerationSkipReason.ActivePlanAlreadyExists
                )
                return@forEach
            }

            val now = clock()
            val triggerTimesResult = reminder.triggerTimesFor(date)
            val futureTriggerTimes = triggerTimesResult.triggerAtMillis
                .filter { triggerAt -> date != now.toLocalDate() || triggerAt > now }
            if (futureTriggerTimes.isEmpty()) {
                skipped += ReminderPlanGenerationSkip(
                    reminderId = reminder.id,
                    reason = triggerTimesResult.skipReason
                        ?: if (triggerTimesResult.triggerAtMillis.isNotEmpty()) {
                            ReminderPlanGenerationSkipReason.PastOrNow
                        } else {
                            ReminderPlanGenerationSkipReason.NoTriggerTimes
                        }
                )
                return@forEach
            }

            val plans = futureTriggerTimes.map { triggerAt ->
                ReminderPlanEntity(
                    id = "${reminder.id}:${date}:${reminder.updatedAt}:$triggerAt",
                    reminderId = reminder.id,
                    planDate = date.toString(),
                    triggerAtMillis = triggerAt,
                    status = ReminderPlanStatus.PENDING,
                    createdAt = now,
                    updatedAt = now
                )
            }
            insertedCount += reminderPlanDao.insertAll(plans).count { it != -1L }
        }

        lastGenerationReport = ReminderPlanGenerationReport(
            date = date.toString(),
            activeReminderCount = reminders.size,
            insertedCount = insertedCount,
            skipped = skipped
        )
        return insertedCount
    }

    private fun ReminderEntity.appliesTo(date: LocalDate): Boolean {
        if (!enabled || deletedAt != null) return false

        return when {
            repeatRule == "ONCE" -> createdAt.toLocalDate() == date
            repeatRule == "DAILY" -> true
            repeatRule.startsWith("WEEKLY:") -> {
                val dayOfWeek = date.dayOfWeek.value
                repeatRule.removePrefix("WEEKLY:")
                    .split(",")
                    .mapNotNull { it.toIntOrNull() }
                    .contains(dayOfWeek)
            }

            else -> false
        }
    }

    private fun ReminderEntity.triggerTimesFor(date: LocalDate): TriggerTimesResult {
        return when (reminderType) {
            ReminderType.SCHEDULED.name -> TriggerTimesResult(
                triggerAtMillis = listOfNotNull(
                    fixedTime?.let { minuteOfDay ->
                        date.atMinuteOfDay(minuteOfDay)
                    }
                )
            )

            ReminderType.RANDOM.name -> {
                val start = randomStartTime ?: return TriggerTimesResult(
                    skipReason = ReminderPlanGenerationSkipReason.MissingRandomRuleField
                )
                val end = randomEndTime ?: return TriggerTimesResult(
                    skipReason = ReminderPlanGenerationSkipReason.MissingRandomRuleField
                )
                val count = randomCount ?: return TriggerTimesResult(
                    skipReason = ReminderPlanGenerationSkipReason.MissingRandomRuleField
                )
                val interval = minIntervalMinutes ?: return TriggerTimesResult(
                    skipReason = ReminderPlanGenerationSkipReason.MissingRandomRuleField
                )
                val result = scheduleGenerator.generate(
                    date = date,
                    startTime = TimeOfDay.fromMinuteOfDay(start),
                    endTime = TimeOfDay.fromMinuteOfDay(end),
                    triggerCount = count,
                    minIntervalMinutes = interval,
                    random = randomProvider(this, date)
                )

                when (result) {
                    is RandomScheduleResult.Success -> TriggerTimesResult(
                        triggerAtMillis = result.triggerTimes.map {
                            it.date.atMinuteOfDay(it.time.toMinuteOfDay())
                        }
                    )

                    is RandomScheduleResult.Failure -> TriggerTimesResult(
                        skipReason = ReminderPlanGenerationSkipReason.RandomRuleInvalid
                    )
                }
            }

            else -> TriggerTimesResult(
                skipReason = ReminderPlanGenerationSkipReason.UnsupportedReminderType
            )
        }
    }

    private fun LocalDate.atMinuteOfDay(minuteOfDay: Int): Long =
        atStartOfDay(zoneId)
            .plusMinutes(minuteOfDay.toLong())
            .toInstant()
            .toEpochMilli()

    private fun Long.toLocalDate(): LocalDate =
        Instant.ofEpochMilli(this).atZone(zoneId).toLocalDate()

    private fun ReminderPlanEntity.toRecord(): ReminderPlanRecord =
        ReminderPlanRecord(
            id = id,
            reminderId = reminderId,
            planDate = planDate,
            triggerAtMillis = triggerAtMillis,
            status = status,
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private data class TriggerTimesResult(
        val triggerAtMillis: List<Long> = emptyList(),
        val skipReason: ReminderPlanGenerationSkipReason? = null
    )

}

private fun stableRandomSeed(
    reminderId: String,
    planDate: String,
    updatedAt: Long
): Int {
    var result = 17
    result = 31 * result + reminderId.hashCode()
    result = 31 * result + planDate.hashCode()
    result = 31 * result + updatedAt.hashCode()
    return result
}

data class ReminderPlanGenerationReport(
    val date: String = "",
    val activeReminderCount: Int = 0,
    val insertedCount: Int = 0,
    val skipped: List<ReminderPlanGenerationSkip> = emptyList()
)

data class ReminderPlanGenerationSkip(
    val reminderId: String,
    val reason: ReminderPlanGenerationSkipReason
)

enum class ReminderPlanGenerationSkipReason {
    RepeatRuleNotMatched,
    ActivePlanAlreadyExists,
    MissingRandomRuleField,
    RandomRuleInvalid,
    UnsupportedReminderType,
    PastOrNow,
    NoTriggerTimes
}
