package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.dao.ReminderPlanDao
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.data.repository.NotificationLogRepository
import com.feng.randomreminder.data.repository.NotificationLogSnapshot

class ReminderNotificationActionHandler(
    private val reminderDao: ReminderDao,
    private val reminderPlanDao: ReminderPlanDao,
    private val notificationLogRepository: NotificationLogRepository,
    private val snoozeScheduler: ReminderSnoozeScheduler,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun handle(input: ReminderNotificationActionInput): ReminderNotificationActionResult {
        val action = input.action.toNotificationLogAction() ?: return ReminderNotificationActionResult(
            handled = false,
            action = input.action,
            skipReason = "unknown_action"
        )
        val now = clock()
        val reminder = reminderDao.getById(input.reminderId)
        val plan = input.planId?.let { reminderPlanDao.getById(it) }
        val snapshot = input.toSnapshot(
            reminder = reminder,
            plan = plan,
            triggeredAtMillis = input.triggeredAtMillis ?: now
        ) ?: return ReminderNotificationActionResult(
            handled = false,
            action = action,
            skipReason = "missing_snapshot"
        )

        val snoozeUntilMillis = if (action == NotificationLogAction.SNOOZED) {
            now + SnoozeDelayMillis
        } else {
            null
        }

        notificationLogRepository.recordAction(
            snapshot = snapshot,
            action = action,
            actionAtMillis = now,
            snoozeUntilMillis = snoozeUntilMillis
        )

        if (plan != null) {
            val nextStatus = when (action) {
                NotificationLogAction.SKIPPED -> ReminderPlanStatus.SKIPPED
                NotificationLogAction.SNOOZED -> ReminderPlanStatus.SNOOZED
                else -> plan.status
            }
            if (nextStatus != plan.status) {
                reminderPlanDao.markPlanStatus(
                    id = plan.id,
                    status = nextStatus,
                    updatedAt = now
                )
            }
        }

        val snoozeScheduled = if (
            action == NotificationLogAction.SNOOZED &&
            snoozeUntilMillis != null &&
            reminder != null &&
            plan != null &&
            reminder.enabled &&
            reminder.deletedAt == null
        ) {
            snoozeScheduler.schedule(
                reminderId = reminder.id,
                planId = plan.id,
                triggerAtMillis = snoozeUntilMillis,
                snapshot = snapshot
            )
        } else {
            false
        }

        return ReminderNotificationActionResult(
            handled = true,
            action = action,
            snoozeUntilMillis = snoozeUntilMillis,
            snoozeScheduled = snoozeScheduled
        )
    }

    private fun String.toNotificationLogAction(): String? =
        when (this) {
            ReminderNotificationConfig.ActionComplete -> NotificationLogAction.COMPLETED
            ReminderNotificationConfig.ActionSkip -> NotificationLogAction.SKIPPED
            ReminderNotificationConfig.ActionSnooze -> NotificationLogAction.SNOOZED
            else -> null
        }

    private fun ReminderNotificationActionInput.toSnapshot(
        reminder: ReminderEntity?,
        plan: ReminderPlanEntity?,
        triggeredAtMillis: Long
    ): NotificationLogSnapshot? {
        val title = reminder?.title ?: titleSnapshot
        val reminderType = reminder?.reminderType ?: reminderTypeSnapshot
        val repeatRule = reminder?.repeatRule ?: repeatRuleSnapshot
        if (title.isNullOrBlank() || reminderType.isNullOrBlank() || repeatRule.isNullOrBlank()) {
            return null
        }
        return NotificationLogSnapshot(
            reminderId = reminder?.id ?: reminderId,
            planId = plan?.id ?: planId,
            titleSnapshot = title,
            contentSnapshot = reminder?.content?.ifBlank { null } ?: contentSnapshot,
            reminderTypeSnapshot = reminderType,
            repeatRuleSnapshot = repeatRule,
            scheduledAtMillis = plan?.triggerAtMillis ?: scheduledAtMillis,
            triggeredAtMillis = triggeredAtMillis
        )
    }

    companion object {
        const val SnoozeDelayMillis = 10 * 60 * 1000L
    }
}

data class ReminderNotificationActionInput(
    val action: String,
    val reminderId: String,
    val planId: String?,
    val titleSnapshot: String?,
    val contentSnapshot: String?,
    val reminderTypeSnapshot: String?,
    val repeatRuleSnapshot: String?,
    val scheduledAtMillis: Long?,
    val triggeredAtMillis: Long?
)

data class ReminderNotificationActionResult(
    val handled: Boolean,
    val action: String,
    val snoozeUntilMillis: Long? = null,
    val snoozeScheduled: Boolean = false,
    val skipReason: String? = null
)

interface ReminderSnoozeScheduler {
    fun schedule(
        reminderId: String,
        planId: String,
        triggerAtMillis: Long,
        snapshot: NotificationLogSnapshot
    ): Boolean
}
