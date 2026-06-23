package com.feng.randomreminder.data.repository

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.NotificationLogDao
import com.feng.randomreminder.data.local.entity.NotificationLogEntity
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NotificationLogRepository(
    private val notificationLogDao: NotificationLogDao,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val idProvider: () -> String = { java.util.UUID.randomUUID().toString() }
) {
    fun observeLogs(): Flow<List<NotificationLogRecord>> =
        notificationLogDao.observeAll().map { logs ->
            logs.map { it.toRecord() }
        }

    suspend fun getLogs(): List<NotificationLogRecord> =
        notificationLogDao.getAll().map { it.toRecord() }

    suspend fun recordTriggered(
        reminder: ReminderEntity,
        plan: ReminderPlanEntity,
        triggeredAtMillis: Long = clock()
    ): NotificationLogRecord {
        val log = reminder.toLogEntity(
            plan = plan,
            action = NotificationLogAction.TRIGGERED,
            triggeredAtMillis = triggeredAtMillis,
            actionAtMillis = null,
            snoozeUntilMillis = null
        )
        notificationLogDao.insert(log)
        return log.toRecord()
    }

    suspend fun recordAction(
        snapshot: NotificationLogSnapshot,
        action: String,
        actionAtMillis: Long = clock(),
        snoozeUntilMillis: Long? = null
    ): NotificationLogRecord {
        val log = NotificationLogEntity(
            id = idProvider(),
            reminderId = snapshot.reminderId,
            planId = snapshot.planId,
            titleSnapshot = snapshot.titleSnapshot,
            contentSnapshot = snapshot.contentSnapshot,
            reminderTypeSnapshot = snapshot.reminderTypeSnapshot,
            repeatRuleSnapshot = snapshot.repeatRuleSnapshot,
            scheduledAtMillis = snapshot.scheduledAtMillis,
            triggeredAtMillis = snapshot.triggeredAtMillis,
            action = action,
            actionAtMillis = actionAtMillis,
            snoozeUntilMillis = snoozeUntilMillis,
            createdAtMillis = actionAtMillis
        )
        notificationLogDao.insert(log)
        return log.toRecord()
    }

    suspend fun recordMissed(
        reminder: ReminderEntity,
        plan: ReminderPlanEntity,
        recordedAtMillis: Long = clock()
    ): NotificationLogRecord {
        val log = reminder.toLogEntity(
            plan = plan,
            action = NotificationLogAction.MISSED,
            triggeredAtMillis = plan.triggerAtMillis,
            actionAtMillis = recordedAtMillis,
            snoozeUntilMillis = null
        )
        notificationLogDao.insert(log)
        return log.toRecord()
    }

    private fun ReminderEntity.toLogEntity(
        plan: ReminderPlanEntity,
        action: String,
        triggeredAtMillis: Long,
        actionAtMillis: Long?,
        snoozeUntilMillis: Long?
    ): NotificationLogEntity =
        NotificationLogEntity(
            id = idProvider(),
            reminderId = id,
            planId = plan.id,
            titleSnapshot = title,
            contentSnapshot = content.ifBlank { null },
            reminderTypeSnapshot = reminderType,
            repeatRuleSnapshot = repeatRule,
            scheduledAtMillis = plan.triggerAtMillis,
            triggeredAtMillis = triggeredAtMillis,
            action = action,
            actionAtMillis = actionAtMillis,
            snoozeUntilMillis = snoozeUntilMillis,
            createdAtMillis = triggeredAtMillis
        )
}

data class NotificationLogSnapshot(
    val reminderId: String,
    val planId: String?,
    val titleSnapshot: String,
    val contentSnapshot: String?,
    val reminderTypeSnapshot: String,
    val repeatRuleSnapshot: String,
    val scheduledAtMillis: Long?,
    val triggeredAtMillis: Long
)

data class NotificationLogRecord(
    val id: String,
    val reminderId: String,
    val planId: String?,
    val titleSnapshot: String,
    val contentSnapshot: String?,
    val reminderTypeSnapshot: String,
    val repeatRuleSnapshot: String,
    val scheduledAtMillis: Long?,
    val triggeredAtMillis: Long,
    val action: String,
    val actionAtMillis: Long?,
    val snoozeUntilMillis: Long?,
    val createdAtMillis: Long
)

private fun NotificationLogEntity.toRecord(): NotificationLogRecord =
    NotificationLogRecord(
        id = id,
        reminderId = reminderId,
        planId = planId,
        titleSnapshot = titleSnapshot,
        contentSnapshot = contentSnapshot,
        reminderTypeSnapshot = reminderTypeSnapshot,
        repeatRuleSnapshot = repeatRuleSnapshot,
        scheduledAtMillis = scheduledAtMillis,
        triggeredAtMillis = triggeredAtMillis,
        action = action,
        actionAtMillis = actionAtMillis,
        snoozeUntilMillis = snoozeUntilMillis,
        createdAtMillis = createdAtMillis
    )
