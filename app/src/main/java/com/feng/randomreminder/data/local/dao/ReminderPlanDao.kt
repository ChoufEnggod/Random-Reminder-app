package com.feng.randomreminder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderPlanDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(plans: List<ReminderPlanEntity>): List<Long>

    @Query(
        """
        SELECT * FROM reminder_plans
        WHERE planDate = :planDate
        AND status != :canceledStatus
        ORDER BY triggerAtMillis ASC
        """
    )
    fun observePlansByDate(
        planDate: String,
        canceledStatus: String
    ): Flow<List<ReminderPlanEntity>>

    @Query(
        """
        SELECT * FROM reminder_plans
        WHERE planDate = :planDate
        AND status != :canceledStatus
        ORDER BY triggerAtMillis ASC
        """
    )
    suspend fun getPlansByDate(
        planDate: String,
        canceledStatus: String
    ): List<ReminderPlanEntity>

    @Query(
        """
        SELECT reminder_plans.* FROM reminder_plans
        INNER JOIN reminders ON reminders.id = reminder_plans.reminderId
        WHERE reminder_plans.planDate = :planDate
        AND reminder_plans.status = :pendingStatus
        AND reminder_plans.triggerAtMillis > :nowMillis
        AND reminders.enabled = 1
        AND reminders.deletedAt IS NULL
        ORDER BY triggerAtMillis ASC
        """
    )
    fun observePendingPlansByDateAfter(
        planDate: String,
        pendingStatus: String,
        nowMillis: Long
    ): Flow<List<ReminderPlanEntity>>

    @Query(
        """
        SELECT reminder_plans.* FROM reminder_plans
        INNER JOIN reminders ON reminders.id = reminder_plans.reminderId
        WHERE reminder_plans.planDate > :afterDate
        AND reminder_plans.status = :pendingStatus
        AND reminder_plans.triggerAtMillis > :nowMillis
        AND reminders.enabled = 1
        AND reminders.deletedAt IS NULL
        ORDER BY reminder_plans.triggerAtMillis ASC
        """
    )
    fun observePendingPlansAfterDate(
        afterDate: String,
        pendingStatus: String,
        nowMillis: Long
    ): Flow<List<ReminderPlanEntity>>

    @Query(
        """
        SELECT * FROM reminder_plans
        WHERE id = :id
        LIMIT 1
        """
    )
    suspend fun getById(id: String): ReminderPlanEntity?

    @Query(
        """
        SELECT * FROM reminder_plans
        WHERE planDate = :planDate
        AND status = :pendingStatus
        AND triggerAtMillis > :nowMillis
        ORDER BY triggerAtMillis ASC
        """
    )
    suspend fun getPendingPlansByDateAfter(
        planDate: String,
        pendingStatus: String,
        nowMillis: Long
    ): List<ReminderPlanEntity>

    @Query(
        """
        SELECT reminder_plans.* FROM reminder_plans
        INNER JOIN reminders ON reminders.id = reminder_plans.reminderId
        WHERE reminder_plans.planDate = :planDate
        AND reminder_plans.status = :pendingStatus
        AND reminder_plans.triggerAtMillis > :nowMillis
        AND reminders.enabled = 1
        AND reminders.deletedAt IS NULL
        ORDER BY reminder_plans.triggerAtMillis ASC
        """
    )
    suspend fun getSchedulablePendingPlansByDateAfter(
        planDate: String,
        pendingStatus: String,
        nowMillis: Long
    ): List<ReminderPlanEntity>

    @Query(
        """
        SELECT reminder_plans.* FROM reminder_plans
        INNER JOIN reminders ON reminders.id = reminder_plans.reminderId
        WHERE reminder_plans.status = :pendingStatus
        AND reminder_plans.triggerAtMillis > :nowMillis
        AND reminders.enabled = 1
        AND reminders.deletedAt IS NULL
        ORDER BY reminder_plans.triggerAtMillis ASC
        """
    )
    suspend fun getSchedulablePendingPlansAfter(
        pendingStatus: String,
        nowMillis: Long
    ): List<ReminderPlanEntity>

    @Query(
        """
        SELECT * FROM reminder_plans
        WHERE reminderId = :reminderId
        AND status = :pendingStatus
        AND triggerAtMillis > :nowMillis
        ORDER BY triggerAtMillis ASC
        """
    )
    suspend fun getFuturePendingPlansForReminder(
        reminderId: String,
        pendingStatus: String,
        nowMillis: Long
    ): List<ReminderPlanEntity>

    @Query(
        """
        SELECT * FROM reminder_plans
        WHERE reminderId = :reminderId
        AND planDate = :planDate
        AND status != :canceledStatus
        ORDER BY triggerAtMillis ASC
        """
    )
    suspend fun getActivePlansForReminderDate(
        reminderId: String,
        planDate: String,
        canceledStatus: String
    ): List<ReminderPlanEntity>

    @Query(
        """
        UPDATE reminder_plans
        SET status = :canceledStatus, updatedAt = :updatedAt
        WHERE reminderId = :reminderId
        AND status = :pendingStatus
        """
    )
    suspend fun cancelPendingPlansForReminder(
        reminderId: String,
        updatedAt: Long,
        pendingStatus: String,
        canceledStatus: String
    ): Int

    @Query(
        """
        UPDATE reminder_plans
        SET status = :canceledStatus, updatedAt = :updatedAt
        WHERE reminderId = :reminderId
        AND planDate = :planDate
        AND status != :canceledStatus
        """
    )
    suspend fun cancelActivePlansForReminderDate(
        reminderId: String,
        planDate: String,
        updatedAt: Long,
        canceledStatus: String
    ): Int

    @Query(
        """
        UPDATE reminder_plans
        SET status = :status, updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun markPlanStatus(
        id: String,
        status: String,
        updatedAt: Long
    ): Int
}

object ReminderPlanStatus {
    const val PENDING = "pending"
    const val TRIGGERED = "triggered"
    const val CANCELED = "canceled"
    const val SKIPPED = "skipped"
    const val SNOOZED = "snoozed"
}
