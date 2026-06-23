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
        AND status = :pendingStatus
        AND triggerAtMillis > :nowMillis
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
        AND triggerAtMillis > :nowMillis
        AND status = :pendingStatus
        """
    )
    suspend fun cancelFuturePendingPlansForReminder(
        reminderId: String,
        nowMillis: Long,
        updatedAt: Long,
        pendingStatus: String,
        canceledStatus: String
    ): Int
}

object ReminderPlanStatus {
    const val PENDING = "pending"
    const val TRIGGERED = "triggered"
    const val CANCELED = "canceled"
    const val SKIPPED = "skipped"
}
