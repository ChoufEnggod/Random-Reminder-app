package com.feng.randomreminder.notification

import android.util.Log

object ReminderScheduleDiagnostics {
    private const val LogTag = "ReminderSchedule"
    private const val MaxReports = 80
    private val reports = ArrayDeque<ReminderScheduleReport>()

    fun record(report: ReminderScheduleReport) {
        try {
            Log.i(LogTag, report.toDiagnosticText())
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
        reports.addLast(report)
        while (reports.size > MaxReports) {
            reports.removeFirst()
        }
    }

    fun recordReceiverEvent(
        event: String,
        reminderId: String?,
        planId: String?,
        requestCode: Int? = null,
        nowMillis: Long = System.currentTimeMillis(),
        planStatus: String? = null,
        planExists: Boolean? = null,
        reminderExists: Boolean? = null,
        reminderEnabled: Boolean? = null,
        reminderDeleted: Boolean? = null,
        notificationAllowed: Boolean? = null,
        reminderChannelAllowed: Boolean? = null,
        isSnoozeAlarm: Boolean? = null,
        notifyCalled: Boolean? = null,
        notificationId: Int? = null,
        skipReason: String? = null
    ) {
        try {
            Log.i(
                LogTag,
                "receiverEvent=$event, " +
                    "reminderId=${reminderId.orEmpty()}, " +
                    "planId=${planId.orEmpty()}, " +
                    "requestCode=${requestCode ?: "none"}, " +
                    "nowMillis=$nowMillis, " +
                    "planExists=${planExists ?: "unknown"}, " +
                    "planStatus=${planStatus ?: "unknown"}, " +
                    "reminderExists=${reminderExists ?: "unknown"}, " +
                    "reminderEnabled=${reminderEnabled ?: "unknown"}, " +
                    "reminderDeleted=${reminderDeleted ?: "unknown"}, " +
                    "notificationPermissionGranted=${notificationAllowed ?: "unknown"}, " +
                    "channelEnabled=${reminderChannelAllowed ?: "unknown"}, " +
                    "isSnoozeAlarm=${isSnoozeAlarm ?: "unknown"}, " +
                    "notifyCalled=${notifyCalled ?: false}, " +
                    "notificationId=${notificationId ?: "none"}, " +
                    "skipReason=${skipReason ?: "none"}"
            )
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
    }

    fun latestReports(): List<ReminderScheduleReport> = reports.toList()

    fun clear() {
        reports.clear()
    }

    fun recordAlarmRegistration(
        planId: String,
        reminderId: String,
        triggerAtMillis: Long,
        requestCode: Int,
        pendingIntentType: String,
        alarmApi: String,
        canScheduleExactAlarms: Boolean,
        notificationAllowed: Boolean,
        reminderChannelAllowed: Boolean,
        registered: Boolean,
        skipReason: String? = null
    ) {
        val nowMillis = System.currentTimeMillis()
        try {
            Log.i(
                LogTag,
                "alarmRegistration=true, " +
                    "reminderId=$reminderId, " +
                    "planId=$planId, " +
                    "triggerAtMillis=$triggerAtMillis, " +
                    "nowMillis=$nowMillis, " +
                    "remainingMillis=${triggerAtMillis - nowMillis}, " +
                    "requestCode=$requestCode, " +
                    "pendingIntentType=$pendingIntentType, " +
                    "alarmApi=$alarmApi, " +
                    "canScheduleExactAlarms=$canScheduleExactAlarms, " +
                    "notificationPermissionGranted=$notificationAllowed, " +
                    "channelEnabled=$reminderChannelAllowed, " +
                    "registered=$registered, " +
                    "skipReason=${skipReason ?: "none"}"
            )
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
    }

    fun recordSnoozeScheduleAttempt(
        planId: String,
        reminderId: String,
        snoozeUntilMillis: Long,
        nowMillis: Long,
        requestCode: Int,
        notificationAllowed: Boolean,
        reminderChannelAllowed: Boolean,
        canScheduleExactAlarms: Boolean
    ) {
        try {
            Log.i(
                LogTag,
                "snoozeScheduleAttempt=true, " +
                    "reminderId=$reminderId, " +
                    "planId=$planId, " +
                    "snoozeUntilMillis=$snoozeUntilMillis, " +
                    "nowMillis=$nowMillis, " +
                    "remainingMillis=${snoozeUntilMillis - nowMillis}, " +
                    "requestCode=$requestCode, " +
                    "pendingIntentType=broadcast, " +
                    "notificationPermissionGranted=$notificationAllowed, " +
                    "channelEnabled=$reminderChannelAllowed, " +
                    "canScheduleExactAlarms=$canScheduleExactAlarms"
            )
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
    }

    fun recordSnoozeAlarmRegistration(
        planId: String,
        reminderId: String,
        snoozeUntilMillis: Long,
        requestCode: Int,
        pendingIntentType: String,
        alarmApi: String,
        canScheduleExactAlarms: Boolean,
        notificationAllowed: Boolean,
        reminderChannelAllowed: Boolean,
        registered: Boolean,
        skipReason: String? = null
    ) {
        val nowMillis = System.currentTimeMillis()
        try {
            Log.i(
                LogTag,
                "snoozeAlarmRegistration=true, " +
                    "reminderId=$reminderId, " +
                    "planId=$planId, " +
                    "snoozeUntilMillis=$snoozeUntilMillis, " +
                    "nowMillis=$nowMillis, " +
                    "remainingMillis=${snoozeUntilMillis - nowMillis}, " +
                    "requestCode=$requestCode, " +
                    "pendingIntentType=$pendingIntentType, " +
                    "alarmApi=$alarmApi, " +
                    "canScheduleExactAlarms=$canScheduleExactAlarms, " +
                    "notificationPermissionGranted=$notificationAllowed, " +
                    "channelEnabled=$reminderChannelAllowed, " +
                    "registered=$registered, " +
                    "skipReason=${skipReason ?: "none"}"
            )
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
    }

    fun recordSnoozeReceiverEvent(
        event: String,
        reminderId: String?,
        planId: String?,
        requestCode: Int? = null,
        isSnoozeAlarm: Boolean = true,
        snoozeUntilMillis: Long? = null,
        skipReason: String? = null
    ) {
        try {
            Log.i(
                LogTag,
                "snoozeReceiverEvent=$event, " +
                    "ExtraIsSnoozeAlarm=$isSnoozeAlarm, " +
                    "reminderId=${reminderId.orEmpty()}, " +
                    "planId=${planId.orEmpty()}, " +
                    "requestCode=${requestCode ?: "none"}, " +
                    "snoozeUntilMillis=${snoozeUntilMillis ?: "none"}, " +
                    "skipReason=${skipReason ?: "none"}"
            )
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
    }

    fun recordSnoozeReconcileStart(
        activeSnoozeCount: Int,
        nowMillis: Long
    ) {
        try {
            Log.i(
                LogTag,
                "snoozeReconcileStart=true, " +
                    "activeSnoozeCount=$activeSnoozeCount, " +
                    "nowMillis=$nowMillis"
            )
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
    }

    fun recordSnoozeReconcileItem(
        planId: String,
        reminderId: String,
        snoozeUntilMillis: Long?,
        registered: Boolean,
        overdueImmediateRetry: Boolean = false,
        skipReason: String? = null
    ) {
        try {
            Log.i(
                LogTag,
                "snoozeReconcileItem=true, " +
                    "planId=$planId, " +
                    "reminderId=$reminderId, " +
                    "snoozeUntilMillis=${snoozeUntilMillis ?: "none"}, " +
                    "alarmApi=setAlarmClock, " +
                    "snoozeReconcileRegistration=true, " +
                    "overdueImmediateRetry=$overdueImmediateRetry, " +
                    "registered=$registered, " +
                    "skipReason=${skipReason ?: "none"}"
            )
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
    }

    fun recordBootReceiverEvent(action: String, exported: Boolean) {
        logInfo(
            "bootReceiverEvent=received, " +
                "bootAction=$action, " +
                "bootReceiverExportedCheck=$exported"
        )
    }

    fun recordBootGoAsyncStart() {
        logInfo("bootGoAsyncStart=true")
    }

    fun recordBootReconcileStart(nowMillis: Long) {
        logInfo(
            "bootReconcileStart=true, " +
                "nowMillis=$nowMillis"
        )
    }

    fun recordBootReconcileEnd(
        pendingPlanCount: Int,
        activeSnoozeCount: Int,
        registeredCount: Int,
        skippedCount: Int
    ) {
        logInfo(
            "bootReconcileEnd=true, " +
                "pendingPlanCount=$pendingPlanCount, " +
                "activeSnoozeCount=$activeSnoozeCount, " +
                "registeredCount=$registeredCount, " +
                "skippedCount=$skippedCount"
        )
    }

    fun recordPlanReconcileItem(
        planId: String,
        reminderId: String,
        triggerAtMillis: Long,
        nowMillis: Long,
        registered: Boolean,
        overdueImmediateRetry: Boolean = false,
        skipReason: String? = null
    ) {
        logInfo(
            "planReconcileItem=true, " +
                "reminderId=$reminderId, " +
                "planId=$planId, " +
                "triggerAtMillis=$triggerAtMillis, " +
                "nowMillis=$nowMillis, " +
                "alarmApi=setAlarmClock, " +
                "overdueImmediateRetry=$overdueImmediateRetry, " +
                "registered=$registered, " +
                "skipReason=${skipReason ?: "none"}"
        )
    }

    fun recordPlanReconcileStart(pendingPlanCount: Int, nowMillis: Long) {
        logInfo(
            "planReconcileStart=true, " +
                "pendingPlanCount=$pendingPlanCount, " +
                "nowMillis=$nowMillis"
        )
    }

    fun recordBootReceiverError(error: Throwable) {
        logInfo(
            "bootReceiverError=${error.javaClass.simpleName}, " +
                "message=${error.message.orEmpty().replace(',', ';')}"
        )
    }

    fun recordBootReceiverFinish() {
        logInfo("bootReceiverFinish=true")
    }

    fun recordReceiverError(
        error: Throwable,
        reminderId: String?,
        planId: String?,
        isSnoozeAlarm: Boolean
    ) {
        logInfo(
            "receiverError=${error.javaClass.simpleName}, " +
                "reminderId=${reminderId.orEmpty()}, " +
                "planId=${planId.orEmpty()}, " +
                "isSnoozeAlarm=$isSnoozeAlarm, " +
                "message=${error.message.orEmpty().replace(',', ';')}"
        )
    }

    private fun logInfo(message: String) {
        try {
            Log.i(LogTag, message)
        } catch (_: RuntimeException) {
            // Local JVM unit tests do not provide android.util.Log.
        }
    }
}

private fun ReminderScheduleReport.toDiagnosticText(): String =
    "reminderId=$reminderId, " +
        "planId=$planId, " +
        "triggerAtMillis=$triggerAtMillis, " +
        "nowMillis=$nowMillis, " +
        "remainingMillis=$remainingMillis, " +
        "notificationPermissionGranted=$notificationAllowed, " +
        "canScheduleExactAlarms=$exactAlarmAllowed, " +
        "channelEnabled=$reminderChannelAllowed, " +
        "requestCode=$requestCode, " +
        "scheduled=$scheduled, " +
        "skipReason=${skipReason?.name ?: "none"}"

data class ReminderScheduleReport(
    val planId: String,
    val reminderId: String,
    val triggerAtMillis: Long,
    val nowMillis: Long,
    val remainingMillis: Long,
    val isFuture: Boolean,
    val notificationAllowed: Boolean,
    val reminderChannelAllowed: Boolean,
    val exactAlarmAllowed: Boolean,
    val requestCode: Int,
    val scheduled: Boolean,
    val skipReason: ReminderScheduleSkipReason?
)

enum class ReminderScheduleSkipReason {
    NotificationPermissionDenied,
    ReminderChannelDisabled,
    ExactAlarmDenied,
    NotPending,
    PastOrNow,
    DuplicatePlan,
    AlarmManagerScheduleFailed
}
