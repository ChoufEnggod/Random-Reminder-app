package com.feng.randomreminder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.feng.randomreminder.data.local.entity.NotificationLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: NotificationLogEntity)

    @Query("SELECT * FROM notification_logs ORDER BY triggeredAtMillis DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<NotificationLogEntity>>

    @Query("SELECT * FROM notification_logs ORDER BY triggeredAtMillis DESC, createdAtMillis DESC")
    suspend fun getAll(): List<NotificationLogEntity>

    @Query("SELECT * FROM notification_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NotificationLogEntity?
}

object NotificationLogAction {
    const val TRIGGERED = "triggered"
    const val COMPLETED = "completed"
    const val SKIPPED = "skipped"
    const val SNOOZED = "snoozed"
    const val MISSED = "missed"
}
