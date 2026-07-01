package com.feng.randomreminder.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.feng.randomreminder.data.local.database.AppDatabase
import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.repository.NotificationLogRecord
import com.feng.randomreminder.data.repository.ReminderPlanRecord
import com.feng.randomreminder.data.repository.ReminderPlanRepository
import com.feng.randomreminder.data.repository.ReminderRecord
import com.feng.randomreminder.data.repository.ReminderRepository
import com.feng.randomreminder.data.repository.NotificationLogRepository
import com.feng.randomreminder.domain.model.ReminderRule
import com.feng.randomreminder.domain.model.ReminderType
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.notification.ReminderPermissionState
import com.feng.randomreminder.notification.ReminderScheduleResult
import com.feng.randomreminder.notification.AndroidReminderSnoozeScheduler
import com.feng.randomreminder.notification.PendingPlanAlarmReconciler
import com.feng.randomreminder.notification.SnoozeAlarmReconciler
import com.feng.randomreminder.history.MissedReminderReconciler
import com.feng.randomreminder.permission.FirstLaunchPermissionGuidanceAction
import com.feng.randomreminder.permission.FirstLaunchPermissionGuidanceStore
import com.feng.randomreminder.permission.handleFirstLaunchPermissionGuidanceAction
import com.feng.randomreminder.ui.animation.AppMotion
import com.feng.randomreminder.ui.screens.appearance.AppearanceScreen
import com.feng.randomreminder.ui.screens.appearance.CustomColorScreen
import com.feng.randomreminder.ui.screens.editor.ReminderDetailScreen
import com.feng.randomreminder.ui.screens.editor.EditorScreen
import com.feng.randomreminder.ui.screens.editor.ReminderEditorMode
import com.feng.randomreminder.ui.screens.history.HistoryDetailScreen
import com.feng.randomreminder.ui.screens.history.HistoryScreen
import com.feng.randomreminder.ui.screens.home.HomeScreen
import com.feng.randomreminder.ui.screens.home.FuturePlanSummary
import com.feng.randomreminder.ui.screens.home.RemindersScreen
import com.feng.randomreminder.ui.screens.home.TodayPlanDisplayStatus
import com.feng.randomreminder.ui.screens.home.TodayPlanSummary
import com.feng.randomreminder.ui.screens.settings.AboutAppScreen
import com.feng.randomreminder.ui.screens.settings.ChangelogScreen
import com.feng.randomreminder.ui.screens.settings.PermissionInfoScreen
import com.feng.randomreminder.ui.screens.settings.SettingsScreen
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing
import com.feng.randomreminder.ui.theme.ThemeColor
import com.feng.randomreminder.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class AppDestination(
    val label: String
) {
    Home("今日"),
    Reminders("提醒"),
    Editor("新建"),
    History("历史"),
    HistoryDetail("详情"),
    Appearance("外观"),
    Settings("设置")
}

private sealed class SecondaryDestination(
    open val title: String
) {
    data object CreateReminder : SecondaryDestination("新建提醒")
    data class EditReminder(val id: String) : SecondaryDestination("编辑提醒")
    data class ReminderDetail(val id: String) : SecondaryDestination("提醒详情")
    data class HistoryDetail(val id: String) : SecondaryDestination("历史详情")
    data object Appearance : SecondaryDestination("外观设置")
    data object CustomColor : SecondaryDestination("自定义颜色")
    data object PermissionInfo : SecondaryDestination("权限说明")
    data object AboutApp : SecondaryDestination("关于 App")
    data object Changelog : SecondaryDestination("更新日志")
}

private data class MainPagerPage(
    val destination: AppDestination,
    val label: String
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun NavigationShell(
    modifier: Modifier = Modifier,
    initialReminderDetailId: String? = null,
    permissionState: ReminderPermissionState? = null,
    themeMode: ThemeMode = ThemeMode.FollowSystem,
    themeColor: ThemeColor = ThemeColor.Default,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onThemeColorChange: (ThemeColor) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onOpenBackgroundRunSettings: () -> Unit = {},
    onOpenAutoStartSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val database = remember(context) {
        AppDatabase.getInstance(context)
    }
    val reminderRepository = remember(context) {
        val scheduler = com.feng.randomreminder.notification.ReminderScheduler(
            alarmBackend = com.feng.randomreminder.notification.AndroidReminderAlarmBackend(context.applicationContext)
        )
        ReminderRepository(
            reminderDao = database.reminderDao(),
            reminderPlanDao = database.reminderPlanDao(),
            reminderScheduler = scheduler
        )
    }
    val reminderPlanRepository = remember(context) {
        ReminderPlanRepository(
            reminderDao = database.reminderDao(),
            reminderPlanDao = database.reminderPlanDao()
        )
    }
    val notificationLogRepository = remember(context) {
        NotificationLogRepository(database.notificationLogDao())
    }
    val snoozeAlarmReconciler = remember(context) {
        SnoozeAlarmReconciler(
            getLogs = { notificationLogRepository.getLogs() },
            getReminder = { reminderId -> database.reminderDao().getById(reminderId) },
            getPlan = { planId -> database.reminderPlanDao().getById(planId) },
            snoozeScheduler = AndroidReminderSnoozeScheduler(context.applicationContext)
        )
    }
    val missedReminderReconciler = remember(context) {
        MissedReminderReconciler(
            getTodayPlans = {
                database.reminderPlanDao().getPlansByDate(
                    planDate = LocalDate.now().toString(),
                    canceledStatus = ReminderPlanStatus.CANCELED
                )
            },
            getLogs = { notificationLogRepository.getLogs() },
            getReminder = { reminderId -> database.reminderDao().getById(reminderId) },
            recordMissed = { reminder, plan, recordedAtMillis ->
                notificationLogRepository.recordMissed(reminder, plan, recordedAtMillis)
            },
            markPlanSkipped = { planId, updatedAt ->
                database.reminderPlanDao().markPlanStatus(
                    id = planId,
                    status = ReminderPlanStatus.SKIPPED,
                    updatedAt = updatedAt
                )
            }
        )
    }
    val firstLaunchGuidanceStore = remember(context) {
        FirstLaunchPermissionGuidanceStore(context)
    }
    val reminders by reminderRepository.observeReminders().collectAsState(initial = emptyList())
    val notificationLogs by notificationLogRepository.observeLogs().collectAsState(initial = emptyList())
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    val zoneId = remember { ZoneId.systemDefault() }
    val todayPlans by reminderPlanRepository
        .observePlansForDate(currentDate)
        .collectAsState(initial = emptyList())
    val futurePlans by reminderPlanRepository
        .observePendingPlansAfterDate(currentDate, nowMillis)
        .collectAsState(initial = emptyList())
    val todayPlanSummaries = remember(
        reminders,
        todayPlans,
        notificationLogs,
        currentDate,
        nowMillis,
        zoneId
    ) {
        buildTodayPlanSummaries(
            reminders = reminders,
            plans = todayPlans,
            notificationLogs = notificationLogs,
            planDate = currentDate.toString(),
            nowMillis = nowMillis,
            zoneId = zoneId
        )
    }
    val futurePlanSummaries = remember(
        reminders,
        todayPlans,
        futurePlans,
        currentDate,
        nowMillis,
        zoneId
    ) {
        buildFuturePlanSummaries(
            reminders = reminders,
            plans = todayPlans + futurePlans,
            today = currentDate,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
    }
    val pagerPages = remember {
        listOf(
            MainPagerPage(AppDestination.Home, AppDestination.Home.label),
            MainPagerPage(AppDestination.Reminders, AppDestination.Reminders.label),
            MainPagerPage(AppDestination.History, AppDestination.History.label),
            MainPagerPage(AppDestination.Settings, AppDestination.Settings.label)
        )
    }
    val pagerState = rememberPagerState(pageCount = { pagerPages.size })
    val coroutineScope = rememberCoroutineScope()
    val secondaryBackStack = remember { mutableStateListOf<SecondaryDestination>() }
    var displayedSecondary by remember { mutableStateOf<SecondaryDestination?>(null) }
    var showFirstLaunchPermissionGuide by remember {
        mutableStateOf(firstLaunchGuidanceStore.shouldShow())
    }
    var saveFeedbackMessage by remember { mutableStateOf<String?>(null) }
    val currentSecondary = secondaryBackStack.lastOrNull()
    val selectedMainPage by remember {
        derivedStateOf { pagerState.currentPage }
    }
    val safeNavigate: (SecondaryDestination) -> Unit = { destination ->
        val current = secondaryBackStack.lastOrNull()
        if (current != destination) {
            val existingIndex = secondaryBackStack.indexOf(destination)
            displayedSecondary = destination

            if (existingIndex >= 0) {
                while (secondaryBackStack.lastIndex > existingIndex) {
                    secondaryBackStack.removeAt(secondaryBackStack.lastIndex)
                }
            } else {
                secondaryBackStack.add(destination)
            }
        }
    }
    val safeNavigateToAppearance: () -> Unit = {
        safeNavigate(SecondaryDestination.Appearance)
    }
    val safeNavigateToAbout: () -> Unit = {
        safeNavigate(SecondaryDestination.AboutApp)
    }
    val safeNavigateToChangelog: () -> Unit = {
        safeNavigate(SecondaryDestination.Changelog)
    }
    val safeNavigateToHistoryDetail: (String) -> Unit = { id ->
        safeNavigate(SecondaryDestination.HistoryDetail(id))
    }
    val popSecondary: () -> Unit = {
        if (secondaryBackStack.isNotEmpty()) {
            secondaryBackStack.removeAt(secondaryBackStack.lastIndex)
        }
    }
    val pagerScrollSpec = remember {
        tween<Float>(
            durationMillis = AppMotion.durations.emphasized,
            easing = AppMotion.emphasizedEasing
        )
    }
    val secondaryEnterSpec = remember {
        tween<IntOffset>(
            durationMillis = AppMotion.durations.depthEnter,
            easing = AppMotion.depthEasing
        )
    }
    val secondaryExitSpec = remember {
        tween<IntOffset>(
            durationMillis = AppMotion.durations.depthExit,
            easing = AppMotion.depthEasing
        )
    }
    val mainLayerScale by animateFloatAsState(
        targetValue = if (currentSecondary == null) 1f else 0.98f,
        animationSpec = if (currentSecondary == null) {
            AppMotion.depthExitSpec()
        } else {
            AppMotion.depthEnterSpec()
        },
        label = "main-layer-depth-scale"
    )
    val mainLayerAlpha by animateFloatAsState(
        targetValue = if (currentSecondary == null) 1f else 0.94f,
        animationSpec = if (currentSecondary == null) {
            AppMotion.depthExitSpec()
        } else {
            AppMotion.depthEnterSpec()
        },
        label = "main-layer-depth-alpha"
    )

    LaunchedEffect(currentSecondary) {
        if (currentSecondary != null) {
            displayedSecondary = currentSecondary
        } else {
            delay(AppMotion.durations.depthExit.toLong())
            if (secondaryBackStack.isEmpty()) {
                displayedSecondary = null
            }
        }
    }

    LaunchedEffect(initialReminderDetailId) {
        val reminderId = initialReminderDetailId?.takeIf { it.isNotBlank() }
        if (reminderId != null) {
            safeNavigate(SecondaryDestination.ReminderDetail(reminderId))
        }
    }

    LaunchedEffect(reminders) {
        reminderPlanRepository.generatePlansForDate(LocalDate.now())
    }

    LaunchedEffect(selectedMainPage) {
        if (
            pagerPages[selectedMainPage].destination == AppDestination.Home ||
            pagerPages[selectedMainPage].destination == AppDestination.History
        ) {
            missedReminderReconciler.reconcile(
                overdueGraceMillis = PendingPlanAlarmReconciler.OverdueGraceMillis
            )
            snoozeAlarmReconciler.reconcile()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            currentDate = LocalDate.now()
            delay(60_000)
        }
    }

    LaunchedEffect(saveFeedbackMessage) {
        if (saveFeedbackMessage != null) {
            delay(3_500)
            saveFeedbackMessage = null
        }
    }

    BackHandler(enabled = currentSecondary != null) {
        popSecondary()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (showFirstLaunchPermissionGuide) {
            ReminderPermissionGuideDialog(
                onDismiss = {
                    handleFirstLaunchPermissionGuidanceAction(
                        action = FirstLaunchPermissionGuidanceAction.Dismiss,
                        markShown = firstLaunchGuidanceStore::markShown,
                        openPermissionInfo = {}
                    )
                    showFirstLaunchPermissionGuide = false
                },
                onOpen = {
                    handleFirstLaunchPermissionGuidanceAction(
                        action = FirstLaunchPermissionGuidanceAction.OpenPermissionInfo,
                        markShown = firstLaunchGuidanceStore::markShown,
                        openPermissionInfo = {
                            safeNavigate(SecondaryDestination.PermissionInfo)
                        }
                    )
                    showFirstLaunchPermissionGuide = false
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = AppSpacing.current.screen + AppSpacing.current.extraLarge)
                .zIndex(0f)
                .graphicsLayer {
                    scaleX = mainLayerScale
                    scaleY = mainLayerScale
                    alpha = mainLayerAlpha
                }
        ) {
            HorizontalPager(
                state = pagerState,
                beyondBoundsPageCount = 1,
                key = { pageIndex -> pagerPages[pageIndex].destination.name }
            ) { pageIndex ->
                when (pagerPages[pageIndex].destination) {
                    AppDestination.Home -> HomeScreen(
                        todayPlans = todayPlanSummaries,
                        futurePlans = futurePlanSummaries,
                        onOpenReminderDetail = { id ->
                            safeNavigate(SecondaryDestination.ReminderDetail(id))
                        }
                    )

                    AppDestination.Reminders -> RemindersScreen(
                        reminders = reminders,
                        nowMillis = nowMillis,
                        onCreateReminder = { safeNavigate(SecondaryDestination.CreateReminder) },
                        onOpenReminderDetail = { id ->
                            safeNavigate(SecondaryDestination.ReminderDetail(id))
                        }
                    )

                    AppDestination.History -> HistoryScreen(
                        logs = notificationLogs,
                        onOpenDetail = safeNavigateToHistoryDetail
                    )

                    AppDestination.Settings -> SettingsScreen(
                        onOpenAppearance = safeNavigateToAppearance,
                        onOpenPermissionInfo = {
                            safeNavigate(SecondaryDestination.PermissionInfo)
                        },
                        onOpenAbout = safeNavigateToAbout,
                        onOpenChangelog = safeNavigateToChangelog
                    )

                    AppDestination.Editor,
                    AppDestination.HistoryDetail,
                    AppDestination.Appearance -> Unit
                }
            }
        }

        AnimatedVisibility(
            visible = currentSecondary == null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(1f),
            enter = fadeIn(animationSpec = AppMotion.depthExitSpec()),
            exit = fadeOut(animationSpec = AppMotion.depthEnterSpec())
        ) {
            NavigationBar {
                pagerPages.forEachIndexed { index, page ->
                    val selected = selectedMainPage == index
                    val iconColor = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (selectedMainPage != index) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = index,
                                        animationSpec = pagerScrollSpec
                                    )
                                }
                            }
                        },
                        icon = {
                            BottomNavIcon(
                                destination = page.destination,
                                color = iconColor
                            )
                        },
                        label = { Text(text = page.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = currentSecondary != null,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(2f),
            enter = fadeIn(animationSpec = AppMotion.depthEnterSpec()) +
                slideInHorizontally(
                    animationSpec = secondaryEnterSpec,
                    initialOffsetX = { width -> (width * 0.18f).toInt() }
                ),
            exit = fadeOut(animationSpec = AppMotion.depthExitSpec()) +
                slideOutHorizontally(
                    animationSpec = secondaryExitSpec,
                    targetOffsetX = { width -> (width * 0.18f).toInt() }
                )
        ) {
            val destination = currentSecondary ?: displayedSecondary
            if (destination != null) {
                SecondaryPageScaffold(
                    title = destination.title,
                    onBack = popSecondary
                ) {
                    SecondaryDestinationContent(
                        destination = destination,
                        reminders = reminders,
                        reminderRepository = reminderRepository,
                        popSecondary = popSecondary,
                        safeNavigate = safeNavigate,
                        permissionState = permissionState,
                        themeMode = themeMode,
                        themeColor = themeColor,
                        onThemeModeChange = onThemeModeChange,
                        onThemeColorChange = onThemeColorChange,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                        onOpenNotificationSettings = onOpenNotificationSettings,
                        onOpenBackgroundRunSettings = onOpenBackgroundRunSettings,
                        onOpenAutoStartSettings = onOpenAutoStartSettings,
                        showSaveFeedback = { scheduleResult, savedRule, forcePaused, overrideMessage ->
                            val message = overrideMessage ?: scheduleResult.toSaveFeedbackMessage(
                                permissionState = permissionState,
                                savedRule = savedRule,
                                forcePaused = forcePaused
                            )
                            saveFeedbackMessage = message
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = saveFeedbackMessage != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(
                    horizontal = AppSpacing.current.large,
                    vertical = AppSpacing.current.large
                )
                .zIndex(4f),
            enter = fadeIn(animationSpec = AppMotion.depthEnterSpec()),
            exit = fadeOut(animationSpec = AppMotion.depthExitSpec())
        ) {
            SaveFeedbackBanner(message = saveFeedbackMessage.orEmpty())
        }
    }
}

internal fun buildTodayPlanSummaries(
    reminders: List<ReminderRecord>,
    plans: List<ReminderPlanRecord>,
    notificationLogs: List<NotificationLogRecord>,
    planDate: String,
    nowMillis: Long,
    zoneId: ZoneId
): List<TodayPlanSummary> {
    val remindersById = reminders.associateBy { it.id }
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    val latestLogsByPlanId = notificationLogs
        .asSequence()
        .filter { it.planId != null }
        .groupBy { it.planId!! }
        .mapValues { (_, logs) ->
            logs.maxWithOrNull(
                compareBy<NotificationLogRecord> { it.actionAtMillis ?: it.triggeredAtMillis }
                    .thenBy { it.createdAtMillis }
            )
        }

    return plans
        .asSequence()
        .filter { it.planDate == planDate }
        .groupBy { it.reminderId }
        .mapNotNull { (reminderId, reminderPlans) ->
            val reminder = remindersById[reminderId] ?: return@mapNotNull null
            if (!reminder.rule.isEnabled) return@mapNotNull null

            val planLogs = reminderPlans.mapNotNull { latestLogsByPlanId[it.id] }
            val pendingPlans = reminderPlans.filter { plan ->
                plan.status == ReminderPlanStatus.PENDING &&
                    plan.triggerAtMillis > nowMillis &&
                    latestLogsByPlanId[plan.id] == null
            }
            val activeSnoozeUntil = reminderPlans
                .mapNotNull { plan ->
                    val log = latestLogsByPlanId[plan.id]
                    if (
                        log != null &&
                        plan.status == ReminderPlanStatus.SNOOZED &&
                        log.action == NotificationLogAction.SNOOZED
                    ) {
                        log.snoozeUntilMillis?.takeIf { it > nowMillis }
                    } else {
                        null
                    }
                }
                .minOrNull()
            val completedCount = planLogs.count { it.action == NotificationLogAction.COMPLETED }
            val allCompleted = reminderPlans.isNotEmpty() &&
                completedCount == reminderPlans.size
            val status = when {
                allCompleted -> TodayPlanDisplayStatus.Completed
                pendingPlans.isNotEmpty() -> TodayPlanDisplayStatus.Pending
                activeSnoozeUntil != null -> TodayPlanDisplayStatus.Snoozed
                planLogs.any { it.action == NotificationLogAction.TRIGGERED } ->
                    TodayPlanDisplayStatus.Triggered
                planLogs.any { it.action == NotificationLogAction.COMPLETED } ->
                    TodayPlanDisplayStatus.Completed
                planLogs.any { it.action == NotificationLogAction.SKIPPED } ->
                    TodayPlanDisplayStatus.Skipped
                planLogs.any { it.action == NotificationLogAction.MISSED } ->
                    TodayPlanDisplayStatus.Missed
                else -> return@mapNotNull null
            }
            val firstPlanAt = reminderPlans.minOf { it.triggerAtMillis }
            val displayAt = activeSnoozeUntil ?: pendingPlans
                .minOfOrNull { it.triggerAtMillis }
                ?: firstPlanAt
            val randomDisplayCount = when {
                pendingPlans.isNotEmpty() -> pendingPlans.size
                status == TodayPlanDisplayStatus.Completed -> completedCount
                status == TodayPlanDisplayStatus.Triggered ->
                    planLogs.count { it.action == NotificationLogAction.TRIGGERED }
                status == TodayPlanDisplayStatus.Skipped ->
                    planLogs.count { it.action == NotificationLogAction.SKIPPED }
                status == TodayPlanDisplayStatus.Missed ->
                    planLogs.count { it.action == NotificationLogAction.MISSED }
                else -> 0
            }
            val displayedPlanCount = if (reminder.rule.type == ReminderType.RANDOM) {
                randomDisplayCount
            } else {
                reminderPlans.size
            }
            val displayedCompletedCount = if (
                reminder.rule.type == ReminderType.RANDOM &&
                pendingPlans.isNotEmpty()
            ) {
                0
            } else {
                completedCount.coerceAtMost(displayedPlanCount)
            }

            TodayPlanSummary(
                itemId = "today-$reminderId",
                reminderId = reminderId,
                title = reminder.title,
                reminderType = reminder.rule.type,
                plannedCount = displayedPlanCount,
                completedCount = displayedCompletedCount,
                scheduledTimeText = if (
                    reminder.rule.type == ReminderType.SCHEDULED ||
                    status == TodayPlanDisplayStatus.Snoozed
                ) {
                    Instant.ofEpochMilli(displayAt)
                        .atZone(zoneId)
                        .toLocalTime()
                        .format(timeFormatter)
                } else {
                    null
                },
                repeatText = reminder.rule.repeatRule.toTodayPlanRepeatText(),
                isEnabled = reminder.rule.isEnabled,
                isPending = status == TodayPlanDisplayStatus.Pending,
                isSnoozed = status == TodayPlanDisplayStatus.Snoozed,
                status = status,
                sortAtMillis = displayAt
            )
        }
        .sortedWith(
            compareBy<TodayPlanSummary> { it.status.todaySortPriority() }
                .thenBy { it.sortAtMillis }
                .thenBy { it.title }
        )
}

internal fun buildFuturePlanSummaries(
    reminders: List<ReminderRecord>,
    plans: List<ReminderPlanRecord>,
    today: LocalDate,
    nowMillis: Long,
    zoneId: ZoneId
): List<FuturePlanSummary> {
    val futurePendingByReminder = plans
        .asSequence()
        .filter {
            it.status == ReminderPlanStatus.PENDING &&
                it.triggerAtMillis > nowMillis &&
                LocalDate.parse(it.planDate).isAfter(today)
        }
        .groupBy { it.reminderId }

    return reminders
        .asSequence()
        .filter { it.rule.isEnabled }
        .mapNotNull { reminder ->
            val pendingPlans = futurePendingByReminder[reminder.id].orEmpty()
            when (val rule = reminder.rule) {
                is ScheduledReminderRule -> {
                    val nextTriggerAt = when (rule.repeatRule) {
                        RepeatRule.Once -> pendingPlans.minOfOrNull { it.triggerAtMillis }
                        RepeatRule.Daily,
                        is RepeatRule.Weekly -> rule.nextRepeatedTriggerAt(
                            today = today,
                            zoneId = zoneId
                        )
                    } ?: return@mapNotNull null

                    FuturePlanSummary(
                        planId = "next-${reminder.id}",
                        reminderId = reminder.id,
                        title = reminder.title,
                        scheduleText = formatFuturePlanTime(
                            triggerAtMillis = nextTriggerAt,
                            today = today,
                            zoneId = zoneId
                        ),
                        detailText = "${rule.repeatRule.toTodayPlanRepeatText()} · 定时",
                        sortAtMillis = nextTriggerAt
                    )
                }

                is RandomReminderRule -> {
                    val firstPlan = pendingPlans.minByOrNull { it.triggerAtMillis }
                    val planLocalDate = firstPlan?.let { LocalDate.parse(it.planDate) }
                        ?: rule.repeatRule.nextDateAfter(today)
                        ?: return@mapNotNull null
                    val nextDatePlanCount = if (firstPlan != null) {
                        pendingPlans.count { it.planDate == planLocalDate.toString() }
                    } else {
                        rule.triggerCount
                    }
                    if (nextDatePlanCount <= 0) return@mapNotNull null
                    val displaySortAt = planLocalDate
                        .atStartOfDay(zoneId)
                        .plusMinutes(rule.startTime.toMinuteOfDay().toLong())
                        .toInstant()
                        .toEpochMilli()

                    FuturePlanSummary(
                        planId = "next-${reminder.id}",
                        reminderId = reminder.id,
                        title = reminder.title,
                        scheduleText = formatRandomPlanSchedule(
                            planDate = planLocalDate,
                            today = today,
                            startMinuteOfDay = rule.startTime.toMinuteOfDay(),
                            endMinuteOfDay = rule.endTime.toMinuteOfDay()
                        ),
                        detailText = "${rule.repeatRule.toTodayPlanRepeatText()} · 随机 · " +
                            "$nextDatePlanCount 次",
                        sortAtMillis = displaySortAt
                    )
                }
            }
        }
        .sortedWith(compareBy<FuturePlanSummary> { it.sortAtMillis }.thenBy { it.title })
        .toList()
}

private fun ScheduledReminderRule.nextRepeatedTriggerAt(
    today: LocalDate,
    zoneId: ZoneId
): Long? {
    val matchingDays = when (val repeat = repeatRule) {
        RepeatRule.Daily -> (1..7).toSet()
        is RepeatRule.Weekly -> repeat.daysOfWeek
        RepeatRule.Once -> return null
    }

    return (1L..7L)
        .asSequence()
        .map { today.plusDays(it) }
        .filter { it.dayOfWeek.value in matchingDays }
        .map {
            it.atStartOfDay(zoneId)
                .plusMinutes(triggerTime.toMinuteOfDay().toLong())
                .toInstant()
                .toEpochMilli()
        }
        .firstOrNull()
}

private fun RepeatRule.nextDateAfter(today: LocalDate): LocalDate? =
    when (this) {
        RepeatRule.Once -> null
        RepeatRule.Daily -> today.plusDays(1)
        is RepeatRule.Weekly -> (1L..7L)
            .asSequence()
            .map { today.plusDays(it) }
            .firstOrNull { it.dayOfWeek.value in daysOfWeek }
    }

private fun TodayPlanDisplayStatus.todaySortPriority(): Int =
    when (this) {
        TodayPlanDisplayStatus.Pending -> 0
        TodayPlanDisplayStatus.Triggered -> 1
        TodayPlanDisplayStatus.Snoozed -> 2
        TodayPlanDisplayStatus.Completed -> 3
        TodayPlanDisplayStatus.Skipped -> 4
        TodayPlanDisplayStatus.Missed -> 5
    }

internal fun formatRandomPlanSchedule(
    planDate: LocalDate,
    today: LocalDate,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int
): String {
    val dateText = when (planDate) {
        today.plusDays(1) -> "明日"
        today.plusDays(2) -> "后天"
        else -> planDate.format(DateTimeFormatter.ofPattern("MM月dd日"))
    }
    return "$dateText ${startMinuteOfDay.toClockText()}-${endMinuteOfDay.toClockText()}"
}

private fun Int.toClockText(): String {
    val safeMinutes = coerceIn(0, 24 * 60 - 1)
    return "%02d:%02d".format(safeMinutes / 60, safeMinutes % 60)
}

internal fun formatFuturePlanTime(
    triggerAtMillis: Long,
    today: LocalDate,
    zoneId: ZoneId
): String {
    val triggerDateTime = Instant.ofEpochMilli(triggerAtMillis).atZone(zoneId)
    val triggerDate = triggerDateTime.toLocalDate()
    val timeText = triggerDateTime.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))

    return when (triggerDate) {
        today -> "今天 $timeText"
        today.plusDays(1) -> {
            val period = when (triggerDateTime.hour) {
                in 0..11 -> "早上"
                in 12..17 -> "下午"
                else -> "晚间"
            }
            "明日$period $timeText"
        }
        today.plusDays(2) -> "后天 $timeText"
        else -> triggerDateTime.format(DateTimeFormatter.ofPattern("MM月dd日 HH:mm"))
    }
}

private fun String.toTodayPlanDisplayStatus(): TodayPlanDisplayStatus? =
    when (this) {
        NotificationLogAction.TRIGGERED -> TodayPlanDisplayStatus.Triggered
        NotificationLogAction.COMPLETED -> TodayPlanDisplayStatus.Completed
        NotificationLogAction.SKIPPED -> TodayPlanDisplayStatus.Skipped
        NotificationLogAction.MISSED -> TodayPlanDisplayStatus.Missed
        else -> null
    }

private fun RepeatRule.toTodayPlanRepeatText(): String =
    when (this) {
        RepeatRule.Once -> "仅一次"
        RepeatRule.Daily -> "每天"
        is RepeatRule.Weekly -> when (daysOfWeek) {
            setOf(1, 2, 3, 4, 5) -> "工作日"
            setOf(6, 7) -> "周末"
            else -> daysOfWeek
                .sorted()
                .joinToString(prefix = "每周", separator = "、") { it.toWeekdayText() }
        }
    }

private fun Int.toWeekdayText(): String =
    when (this) {
        1 -> "一"
        2 -> "二"
        3 -> "三"
        4 -> "四"
        5 -> "五"
        6 -> "六"
        7 -> "日"
        else -> "?"
    }

@Composable
private fun ReminderPermissionGuideDialog(
    onDismiss: () -> Unit,
    onOpen: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppRadius.current.extraLargeShape,
        title = { Text(text = "让提醒更准时") },
        text = {
            androidx.compose.foundation.layout.Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "为了让提醒在锁屏、清理后台或重启手机后仍能准时出现，建议开启通知权限、精确闹钟、后台耗电和自启动。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "其中后台耗电和自启动需要在系统设置中手动确认，不同手机的名称可能略有差异。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onOpen) {
                Text(text = "去完善设置")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "稍后再说")
            }
        }
    )
}

@Composable
private fun PermissionStatusLine(
    label: String,
    enabled: Boolean? = null,
    statusText: String? = null
) {
    val ready = enabled == true
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = statusText ?: if (ready) "已开启" else "未开启",
            style = MaterialTheme.typography.bodyMedium,
            color = if (ready) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

private fun ReminderScheduleResult?.toSaveFeedbackMessage(
    permissionState: ReminderPermissionState?,
    savedRule: ReminderRule?,
    forcePaused: Boolean
): String {
    if (forcePaused || savedRule?.isEnabled == false) {
        return "提醒已暂停，不会安排通知"
    }
    val notificationReady = permissionState?.let {
        it.notificationPermissionGranted && it.reminderChannelEnabled
    } ?: this?.let {
        it.notificationAllowed && it.reminderChannelAllowed
    } ?: true
    val exactReady = permissionState?.exactAlarmGranted ?: this?.exactAlarmAllowed ?: true
    return when {
        !notificationReady -> "提醒已保存，但通知权限未开启，暂时无法通知"
        !exactReady -> "提醒已保存，但需要开启精确闹钟权限才能准时提醒"
        this?.scheduledCount == 0 -> "提醒已保存，但当前没有未来计划可安排"
        else -> "提醒已保存，并已安排通知"
    }
}

@Composable
private fun SaveFeedbackBanner(message: String) {
    Surface(
        shape = AppRadius.current.pillShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        tonalElevation = AppSpacing.current.extraSmall,
        shadowElevation = AppSpacing.current.small
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(
                horizontal = AppSpacing.current.large,
                vertical = AppSpacing.current.medium
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.inverseOnSurface
        )
    }
}

@Composable
private fun BottomNavIcon(
    destination: AppDestination,
    color: Color
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val strokeWidth = 1.8.dp.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        val w = size.width
        val h = size.height

        when (destination) {
            AppDestination.Home -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.18f, h * 0.16f),
                    size = Size(w * 0.64f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = Stroke(strokeWidth)
                )
                drawLine(color, Offset(w * 0.28f, h * 0.34f), Offset(w * 0.72f, h * 0.34f), strokeWidth, StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.5f), Offset(w * 0.66f, h * 0.5f), strokeWidth, StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.64f), Offset(w * 0.56f, h * 0.64f), strokeWidth, StrokeCap.Round)
            }

            AppDestination.Reminders -> {
                drawArc(
                    color = color,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.18f),
                    size = Size(w * 0.52f, h * 0.58f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.3f, h * 0.68f), Offset(w * 0.7f, h * 0.68f), strokeWidth, StrokeCap.Round)
                drawCircle(color, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.8f))
            }

            AppDestination.History -> {
                drawLine(color, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.84f, h * 0.82f), strokeWidth, StrokeCap.Round)
                drawLine(color, Offset(w * 0.28f, h * 0.62f), Offset(w * 0.28f, h * 0.82f), strokeWidth, StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.42f), Offset(w * 0.5f, h * 0.82f), strokeWidth, StrokeCap.Round)
                drawLine(color, Offset(w * 0.72f, h * 0.25f), Offset(w * 0.72f, h * 0.82f), strokeWidth, StrokeCap.Round)
            }

            AppDestination.Settings -> {
                drawCircle(
                    color = color,
                    radius = w * 0.2f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(strokeWidth)
                )
                drawCircle(color, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.5f))
                listOf(0f, 60f, 120f, 180f, 240f, 300f).forEach { degrees ->
                    val radians = Math.toRadians(degrees.toDouble()).toFloat()
                    val start = Offset(
                        x = w * 0.5f + kotlin.math.cos(radians) * w * 0.29f,
                        y = h * 0.5f + kotlin.math.sin(radians) * h * 0.29f
                    )
                    val end = Offset(
                        x = w * 0.5f + kotlin.math.cos(radians) * w * 0.38f,
                        y = h * 0.5f + kotlin.math.sin(radians) * h * 0.38f
                    )
                    drawLine(color, start, end, strokeWidth, StrokeCap.Round)
                }
            }

            AppDestination.Editor,
            AppDestination.HistoryDetail,
            AppDestination.Appearance -> Unit
        }
    }
}


@Composable
private fun SecondaryDestinationContent(
    destination: SecondaryDestination,
    reminders: List<com.feng.randomreminder.data.repository.ReminderRecord>,
    reminderRepository: ReminderRepository,
    popSecondary: () -> Unit,
    safeNavigate: (SecondaryDestination) -> Unit,
    permissionState: ReminderPermissionState?,
    themeMode: ThemeMode,
    themeColor: ThemeColor,
    onThemeModeChange: (ThemeMode) -> Unit,
    onThemeColorChange: (ThemeColor) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenBackgroundRunSettings: () -> Unit,
    onOpenAutoStartSettings: () -> Unit,
    showSaveFeedback: (ReminderScheduleResult?, ReminderRule?, Boolean, String?) -> Unit
) {
    when (destination) {
        SecondaryDestination.CreateReminder -> EditorScreen(
            mode = ReminderEditorMode.Create,
            onCreateReminder = { content, rule ->
                reminderRepository.createReminder(content = content, rule = rule)
                val tomorrowMessage = if (
                    reminderRepository.lastCreatedPlanDate == LocalDate.now().plusDays(1) &&
                    rule is com.feng.randomreminder.domain.model.ScheduledReminderRule
                ) {
                    "已安排至明天 ${
                        "%02d:%02d".format(rule.triggerTime.hour, rule.triggerTime.minute)
                    }"
                } else {
                    null
                }
                showSaveFeedback(
                    reminderRepository.lastScheduleResult,
                    rule,
                    false,
                    tomorrowMessage
                )
            },
            onSaveComplete = popSecondary
        )

        is SecondaryDestination.EditReminder -> EditorScreen(
            mode = ReminderEditorMode.Edit,
            initialReminder = reminders.firstOrNull { it.id == destination.id },
            onUpdateReminder = { id, content, rule ->
                reminderRepository.updateReminder(id = id, content = content, rule = rule)
                showSaveFeedback(reminderRepository.lastScheduleResult, rule, false, null)
            },
            onSaveComplete = popSecondary
        )

        is SecondaryDestination.ReminderDetail -> ReminderDetailScreen(
            reminder = reminders.firstOrNull { it.id == destination.id },
            onOpenEditReminder = {
                safeNavigate(SecondaryDestination.EditReminder(destination.id))
            },
            onUpdateEnabled = { id, enabled ->
                reminderRepository.updateEnabled(id = id, enabled = enabled)
                if (enabled) {
                    showSaveFeedback(reminderRepository.lastScheduleResult, null, false, null)
                } else {
                    showSaveFeedback(
                        ReminderScheduleResult(
                            scheduledCount = 0,
                            notificationAllowed = true,
                            reminderChannelAllowed = true,
                            exactAlarmAllowed = true
                        ),
                        null,
                        true,
                        null
                    )
                }
            },
            onDeleteReminder = { id ->
                reminderRepository.softDeleteReminder(id = id)
            },
            onDeleteComplete = popSecondary
        )

        is SecondaryDestination.HistoryDetail -> HistoryDetailScreen(
            historyId = destination.id
        )
        SecondaryDestination.Appearance -> AppearanceScreen(
            themeMode = themeMode,
            themeColor = themeColor,
            onThemeModeChange = onThemeModeChange,
            onThemeColorChange = onThemeColorChange
        )

        SecondaryDestination.CustomColor -> CustomColorScreen()
        SecondaryDestination.PermissionInfo -> PermissionInfoScreen(
            permissionState = permissionState,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onOpenBackgroundRunSettings = onOpenBackgroundRunSettings,
            onOpenAutoStartSettings = onOpenAutoStartSettings
        )
        SecondaryDestination.AboutApp -> AboutAppScreen()
        SecondaryDestination.Changelog -> ChangelogScreen()
    }
}

@Composable
private fun SecondaryPageScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            ),
        color = MaterialTheme.colorScheme.background
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = AppSpacing.current.large,
                    vertical = AppSpacing.current.medium
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = AppRadius.current.pillShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(AppSpacing.current.section)
                    ) {
                        Text(
                            text = "‹",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = title,
                    modifier = Modifier.padding(start = AppSpacing.current.medium),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}
