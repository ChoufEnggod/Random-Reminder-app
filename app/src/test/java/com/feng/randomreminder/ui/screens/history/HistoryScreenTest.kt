package com.feng.randomreminder.ui.screens.history

import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.repository.NotificationLogRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryScreenTest {
    @Test
    fun collapseHistoryLogsShowsLatestStatePerPlan() {
        val triggered = log(
            id = "triggered",
            planId = "plan-1",
            action = NotificationLogAction.TRIGGERED,
            triggeredAtMillis = 1_000L,
            actionAtMillis = null,
            createdAtMillis = 1_000L
        )
        val missed = log(
            id = "missed",
            planId = "plan-1",
            action = NotificationLogAction.MISSED,
            triggeredAtMillis = 1_000L,
            actionAtMillis = 2_000L,
            createdAtMillis = 2_000L
        )
        val loose = log(
            id = "loose",
            planId = null,
            action = NotificationLogAction.TRIGGERED,
            triggeredAtMillis = 3_000L,
            actionAtMillis = null,
            createdAtMillis = 3_000L
        )

        val collapsed = collapseHistoryLogs(listOf(triggered, missed, loose))

        assertEquals(listOf("loose", "missed"), collapsed.map { it.id })
        assertEquals(
            listOf(NotificationLogAction.TRIGGERED, NotificationLogAction.MISSED),
            collapsed.map { it.action }
        )
    }

    private fun log(
        id: String,
        planId: String?,
        action: String,
        triggeredAtMillis: Long,
        actionAtMillis: Long?,
        createdAtMillis: Long
    ) = NotificationLogRecord(
        id = id,
        reminderId = "reminder-1",
        planId = planId,
        titleSnapshot = "Title",
        contentSnapshot = null,
        reminderTypeSnapshot = "SCHEDULED",
        repeatRuleSnapshot = "DAILY",
        scheduledAtMillis = triggeredAtMillis,
        triggeredAtMillis = triggeredAtMillis,
        action = action,
        actionAtMillis = actionAtMillis,
        snoozeUntilMillis = null,
        createdAtMillis = createdAtMillis
    )
}
