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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import com.feng.randomreminder.ui.animation.AppMotion
import com.feng.randomreminder.ui.screens.appearance.AppearanceScreen
import com.feng.randomreminder.ui.screens.appearance.CustomColorScreen
import com.feng.randomreminder.ui.screens.editor.ReminderDetailScreen
import com.feng.randomreminder.ui.screens.editor.EditorScreen
import com.feng.randomreminder.ui.screens.editor.ReminderEditorMode
import com.feng.randomreminder.ui.screens.history.HistoryDetailScreen
import com.feng.randomreminder.ui.screens.history.HistoryScreen
import com.feng.randomreminder.ui.screens.home.HomeScreen
import com.feng.randomreminder.ui.screens.home.RemindersScreen
import com.feng.randomreminder.ui.screens.settings.AboutAppScreen
import com.feng.randomreminder.ui.screens.settings.PermissionInfoScreen
import com.feng.randomreminder.ui.screens.settings.SettingsScreen
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    data object EditReminder : SecondaryDestination("编辑提醒")
    data object ReminderDetail : SecondaryDestination("提醒详情")
    data class HistoryDetail(val id: String) : SecondaryDestination("历史详情")
    data object Appearance : SecondaryDestination("外观设置")
    data object CustomColor : SecondaryDestination("自定义颜色")
    data object PermissionInfo : SecondaryDestination("权限说明")
    data object AboutApp : SecondaryDestination("关于 App")
}

private data class MainPagerPage(
    val destination: AppDestination,
    val label: String
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun NavigationShell(
    modifier: Modifier = Modifier
) {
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

    BackHandler(enabled = currentSecondary != null) {
        popSecondary()
    }

    Box(modifier = modifier.fillMaxSize()) {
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
                    AppDestination.Home -> HomeScreen()

                    AppDestination.Reminders -> RemindersScreen(
                        onCreateReminder = { safeNavigate(SecondaryDestination.CreateReminder) }
                    )

                    AppDestination.History -> HistoryScreen(
                        onOpenDetail = safeNavigateToHistoryDetail
                    )

                    AppDestination.Settings -> SettingsScreen(
                        onOpenAppearance = safeNavigateToAppearance,
                        onOpenPermissionInfo = {
                            safeNavigate(SecondaryDestination.PermissionInfo)
                        },
                        onOpenAbout = safeNavigateToAbout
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
                    NavigationBarItem(
                        selected = selectedMainPage == index,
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
                        icon = {},
                        label = { Text(text = page.label) }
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
                        safeNavigate = safeNavigate
                    )
                }
            }
        }
    }
}


@Composable
private fun SecondaryDestinationContent(
    destination: SecondaryDestination,
    safeNavigate: (SecondaryDestination) -> Unit
) {
    when (destination) {
        SecondaryDestination.CreateReminder -> EditorScreen(
            mode = ReminderEditorMode.Create,
            onOpenReminderDetail = {
                safeNavigate(SecondaryDestination.ReminderDetail)
            },
            onOpenEditReminder = {
                safeNavigate(SecondaryDestination.EditReminder)
            }
        )

        SecondaryDestination.EditReminder -> EditorScreen(
            mode = ReminderEditorMode.Edit,
            onOpenReminderDetail = {
                safeNavigate(SecondaryDestination.ReminderDetail)
            }
        )

        SecondaryDestination.ReminderDetail -> ReminderDetailScreen(
            onOpenEditReminder = {
                safeNavigate(SecondaryDestination.EditReminder)
            }
        )

        is SecondaryDestination.HistoryDetail -> HistoryDetailScreen()
        SecondaryDestination.Appearance -> AppearanceScreen(
            onOpenCustomColor = {
                safeNavigate(SecondaryDestination.CustomColor)
            }
        )

        SecondaryDestination.CustomColor -> CustomColorScreen()
        SecondaryDestination.PermissionInfo -> PermissionInfoScreen()
        SecondaryDestination.AboutApp -> AboutAppScreen()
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
