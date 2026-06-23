package com.feng.randomreminder.notification

import com.feng.randomreminder.data.local.entity.ReminderPlanEntity
import com.feng.randomreminder.history.MissedReminderReconciler

class AlarmReconcileCoordinator(
    private val getPendingPlans: suspend () -> List<ReminderPlanEntity>,
    private val pendingPlanReconciler: PendingPlanAlarmReconciler,
    private val snoozeAlarmReconciler: SnoozeAlarmReconciler,
    private val missedReminderReconciler: MissedReminderReconciler? = null
) {
    suspend fun reconcile(): AlarmReconcileResult {
        missedReminderReconciler?.reconcile(
            overdueGraceMillis = PendingPlanAlarmReconciler.OverdueGraceMillis
        )
        val planResult = pendingPlanReconciler.reconcile(getPendingPlans())
        val snoozeResult = snoozeAlarmReconciler.reconcile()
        return AlarmReconcileResult(
            pendingPlanCount = planResult.candidateCount,
            activeSnoozeCount = snoozeResult.candidateCount,
            registeredCount = planResult.registeredCount + snoozeResult.registeredCount,
            skippedCount = planResult.skippedCount + snoozeResult.skippedCount
        )
    }
}

data class AlarmReconcileResult(
    val pendingPlanCount: Int,
    val activeSnoozeCount: Int,
    val registeredCount: Int,
    val skippedCount: Int
)

internal fun isSupportedAlarmReconcileAction(action: String?): Boolean =
    action == android.content.Intent.ACTION_BOOT_COMPLETED ||
        action == android.content.Intent.ACTION_MY_PACKAGE_REPLACED ||
        action == android.content.Intent.ACTION_USER_UNLOCKED

internal fun alarmReconcileActionName(action: String?): String =
    when (action) {
        android.content.Intent.ACTION_BOOT_COMPLETED -> "BOOT_COMPLETED"
        android.content.Intent.ACTION_MY_PACKAGE_REPLACED -> "MY_PACKAGE_REPLACED"
        android.content.Intent.ACTION_USER_UNLOCKED -> "USER_UNLOCKED"
        else -> action.orEmpty()
    }

internal suspend fun runAlarmReconcileReceiverWork(
    reconcile: suspend () -> Unit,
    onError: (Throwable) -> Unit,
    onFinish: () -> Unit
) {
    try {
        reconcile()
    } catch (error: Throwable) {
        onError(error)
    } finally {
        onFinish()
    }
}
