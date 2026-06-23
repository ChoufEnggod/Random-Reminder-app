package com.feng.randomreminder.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.database.AppDatabase
import com.feng.randomreminder.data.repository.NotificationLogRepository
import com.feng.randomreminder.history.MissedReminderReconciler
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!isSupportedAlarmReconcileAction(intent.action)) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val bootAction = alarmReconcileActionName(intent.action)
        ReminderScheduleDiagnostics.recordBootReceiverEvent(
            action = bootAction,
            exported = true
        )
        ReminderScheduleDiagnostics.recordBootGoAsyncStart()

        CoroutineScope(Dispatchers.IO).launch {
            val nowMillis = System.currentTimeMillis()
            ReminderScheduleDiagnostics.recordBootReconcileStart(nowMillis)
            var result = AlarmReconcileResult(0, 0, 0, 0)
            runAlarmReconcileReceiverWork(
                reconcile = {
                ReminderNotificationChannels.createReminderChannel(appContext)
                val database = AppDatabase.getInstance(appContext)
                val today = LocalDate.now(ZoneId.systemDefault()).toString()
                val scheduler = ReminderScheduler(
                    alarmBackend = AndroidReminderAlarmBackend(appContext),
                    clock = { nowMillis }
                )
                val notificationLogRepository =
                    NotificationLogRepository(database.notificationLogDao())
                result = AlarmReconcileCoordinator(
                    getPendingPlans = {
                        database.reminderPlanDao().getPendingPlansByDateAfter(
                            planDate = today,
                            pendingStatus = ReminderPlanStatus.PENDING,
                            nowMillis = Long.MIN_VALUE
                        )
                    },
                    pendingPlanReconciler = PendingPlanAlarmReconciler(
                        getReminder = { reminderId ->
                            database.reminderDao().getById(reminderId)
                        },
                        registerPlan = { plan -> scheduler.registerForReconcile(plan) },
                        clock = { nowMillis }
                    ),
                    snoozeAlarmReconciler = SnoozeAlarmReconciler(
                        getLogs = { notificationLogRepository.getLogs() },
                        getReminder = { reminderId ->
                            database.reminderDao().getById(reminderId)
                        },
                        getPlan = { planId -> database.reminderPlanDao().getById(planId) },
                        snoozeScheduler = AndroidReminderSnoozeScheduler(appContext),
                        clock = { nowMillis }
                    ),
                    missedReminderReconciler = MissedReminderReconciler(
                        getTodayPendingPlans = {
                            database.reminderPlanDao().getPendingPlansByDateAfter(
                                planDate = today,
                                pendingStatus = ReminderPlanStatus.PENDING,
                                nowMillis = Long.MIN_VALUE
                            )
                        },
                        getLogs = { notificationLogRepository.getLogs() },
                        getReminder = { reminderId -> database.reminderDao().getById(reminderId) },
                        recordMissed = { reminder, plan, recordedAtMillis ->
                            notificationLogRepository.recordMissed(
                                reminder = reminder,
                                plan = plan,
                                recordedAtMillis = recordedAtMillis
                            )
                        },
                        markPlanSkipped = { planId, updatedAt ->
                            database.reminderPlanDao().markPlanStatus(
                                id = planId,
                                status = ReminderPlanStatus.SKIPPED,
                                updatedAt = updatedAt
                            )
                        },
                        clock = { nowMillis }
                    )
                ).reconcile()
                ReminderScheduleDiagnostics.recordBootReconcileEnd(
                    pendingPlanCount = result.pendingPlanCount,
                    activeSnoozeCount = result.activeSnoozeCount,
                    registeredCount = result.registeredCount,
                    skippedCount = result.skippedCount
                )
                },
                onError = { error ->
                    ReminderScheduleDiagnostics.recordBootReceiverError(error)
                    ReminderScheduleDiagnostics.recordBootReconcileEnd(
                        pendingPlanCount = result.pendingPlanCount,
                        activeSnoozeCount = result.activeSnoozeCount,
                        registeredCount = result.registeredCount,
                        skippedCount = result.skippedCount + 1
                    )
                },
                onFinish = {
                    pendingResult.finish()
                    ReminderScheduleDiagnostics.recordBootReceiverFinish()
                }
            )
        }
    }
}
