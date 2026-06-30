package com.feng.randomreminder.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.data.repository.ReminderRecord
import com.feng.randomreminder.domain.model.ReminderType
import com.feng.randomreminder.domain.usecase.GetReminderDisplayTextUseCase
import com.feng.randomreminder.ui.isOnceReminderExpired
import com.feng.randomreminder.ui.components.AppButton
import com.feng.randomreminder.ui.components.AppButtonVariant
import com.feng.randomreminder.ui.components.SegmentedProgressBar
import com.feng.randomreminder.ui.components.StatusBadge
import com.feng.randomreminder.ui.components.StatusBadgeTone
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing
import java.time.ZoneId

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    todayPlans: List<TodayPlanSummary> = emptyList(),
    futurePlans: List<FuturePlanSummary> = emptyList(),
    onOpenReminderDetail: (String) -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableStateOf(HomePlanTab.Today) }
    val screenPadding = AppSpacing.current.extraLarge
    val itemSpacing = AppSpacing.current.small
    val contentSpacing = AppSpacing.current.extraSmall
    val cardShape = AppRadius.current.extraLargeShape

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(screenPadding),
        verticalArrangement = Arrangement.spacedBy(itemSpacing)
    ) {
        item(key = "header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
            ) {
                Text(
                    text = "今日",
                    style = MaterialTheme.typography.headlineMedium
                )
                HomePlanTabs(
                    selectedTab = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }

        if (selectedTab == HomePlanTab.Today) {
            item(key = "summary") {
                androidx.compose.material3.Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppSpacing.current.extraSmall),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.current.large),
                        verticalArrangement = Arrangement.spacedBy(contentSpacing)
                    ) {
                        Text(
                            text = "今日进度",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (todayPlans.isEmpty()) {
                                "今天还没有需要处理的提醒"
                            } else {
                                "今日计划 ${todayPlans.size} 项"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (todayPlans.isEmpty()) {
                                "新建今天适用的提醒后，这里会显示今日计划。"
                            } else {
                                "包含今天待执行和已执行的提醒"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            todayPlans.forEachIndexed { index, plan ->
                item(key = "today-${plan.itemId}") {
                    TodayPlanCard(
                        plan = plan,
                        onClick = { onOpenReminderDetail(plan.reminderId) }
                    )
                }
                if (index < todayPlans.lastIndex) {
                    item(key = "today-divider-${plan.itemId}") {
                        TaskListDivider()
                    }
                }
            }
        } else {
            if (futurePlans.isEmpty()) {
                item(key = "future-empty") {
                    androidx.compose.material3.Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(AppSpacing.current.large),
                            verticalArrangement = Arrangement.spacedBy(contentSpacing)
                        ) {
                            Text(
                                text = "暂无未来计划",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "已生成的明日及后续提醒计划会显示在这里。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                futurePlans.forEachIndexed { index, plan ->
                    item(key = "future-${plan.planId}") {
                        FuturePlanCard(
                            plan = plan,
                            onClick = { onOpenReminderDetail(plan.reminderId) }
                        )
                    }
                    if (index < futurePlans.lastIndex) {
                        item(key = "future-divider-${plan.planId}") {
                            TaskListDivider()
                        }
                    }
                }
            }
        }
    }
}

private enum class HomePlanTab {
    Today,
    Plan
}

@Composable
private fun HomePlanTabs(
    selectedTab: HomePlanTab,
    onSelect: (HomePlanTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
    ) {
        AppButton(
            onClick = { onSelect(HomePlanTab.Today) },
            modifier = Modifier.weight(1f),
            variant = if (selectedTab == HomePlanTab.Today) {
                AppButtonVariant.Primary
            } else {
                AppButtonVariant.Ghost
            },
            shape = AppRadius.current.pillShape
        ) {
            Text(text = "今日")
        }
        AppButton(
            onClick = { onSelect(HomePlanTab.Plan) },
            modifier = Modifier.weight(1f),
            variant = if (selectedTab == HomePlanTab.Plan) {
                AppButtonVariant.Primary
            } else {
                AppButtonVariant.Ghost
            },
            shape = AppRadius.current.pillShape
        ) {
            Text(text = "计划")
        }
    }
}

@Composable
fun RemindersScreen(
    modifier: Modifier = Modifier,
    reminders: List<ReminderRecord> = emptyList(),
    nowMillis: Long = System.currentTimeMillis(),
    onCreateReminder: () -> Unit = {},
    onOpenReminderDetail: (String) -> Unit = {}
) {
    val createReminderAction = rememberUpdatedState(onCreateReminder)
    val displayTextUseCase = remember { GetReminderDisplayTextUseCase() }
    val zoneId = remember { ZoneId.systemDefault() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "提醒",
            style = MaterialTheme.typography.headlineMedium
        )

        AppButton(
            onClick = { createReminderAction.value() },
            shape = AppRadius.current.pillShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "+ 新建提醒")
        }

        if (reminders.isEmpty()) {
            androidx.compose.material3.Card(
                modifier = Modifier.fillMaxWidth(),
                shape = AppRadius.current.largeShape,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text(
                    text = "还没有提醒，先新建一个吧。",
                    modifier = Modifier.padding(AppSpacing.current.large),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        reminders.forEachIndexed { index, reminder ->
            val isOnceExpired = reminder.isOnceReminderExpired(nowMillis, zoneId)
            ReminderTaskCard(
                reminder = reminder,
                displayText = if (isOnceExpired) {
                    displayTextUseCase(reminder.rule).replace("已启用", "已过期")
                } else {
                    displayTextUseCase(reminder.rule)
                },
                isOnceExpired = isOnceExpired,
                onClick = { onOpenReminderDetail(reminder.id) }
            )
            if (index < reminders.lastIndex) {
                TaskListDivider()
            }
        }
    }
}

data class TodayPlanSummary(
    val itemId: String,
    val reminderId: String,
    val title: String,
    val reminderType: ReminderType,
    val plannedCount: Int,
    val completedCount: Int,
    val scheduledTimeText: String?,
    val repeatText: String,
    val isEnabled: Boolean,
    val isPending: Boolean,
    val isSnoozed: Boolean,
    val status: TodayPlanDisplayStatus,
    val sortAtMillis: Long
)

enum class TodayPlanDisplayStatus {
    Pending,
    Snoozed,
    Triggered,
    Completed,
    Skipped,
    Missed
}

data class FuturePlanSummary(
    val planId: String,
    val reminderId: String,
    val title: String,
    val scheduleText: String,
    val detailText: String,
    val sortAtMillis: Long
)

@Composable
private fun TodayPlanCard(
    plan: TodayPlanSummary,
    onClick: () -> Unit
) {
    val textAlpha = if (plan.isEnabled) 1f else 0.72f
    val typeText = when (plan.reminderType) {
        ReminderType.RANDOM -> "随机"
        ReminderType.SCHEDULED -> "定时"
    }
    val statusText = when (plan.status) {
        TodayPlanDisplayStatus.Pending -> "待处理"
        TodayPlanDisplayStatus.Snoozed -> "已稍后"
        TodayPlanDisplayStatus.Triggered -> "已提醒"
        TodayPlanDisplayStatus.Completed -> "已完成"
        TodayPlanDisplayStatus.Skipped -> "已跳过"
        TodayPlanDisplayStatus.Missed -> "已错过"
    }
    val statusTone = when (plan.status) {
        TodayPlanDisplayStatus.Pending,
        TodayPlanDisplayStatus.Snoozed,
        TodayPlanDisplayStatus.Triggered -> StatusBadgeTone.Info
        TodayPlanDisplayStatus.Completed -> StatusBadgeTone.Success
        TodayPlanDisplayStatus.Skipped -> StatusBadgeTone.Neutral
        TodayPlanDisplayStatus.Missed -> StatusBadgeTone.Error
    }

    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = AppRadius.current.largeShape,
        colors = CardDefaults.cardColors(
            containerColor = if (plan.isEnabled) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
            },
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.current.large)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha)
                )
                StatusBadge(
                    text = statusText,
                    tone = statusTone
                )
            }
            Text(
                text = when {
                    plan.reminderType == ReminderType.RANDOM ->
                        "今日 ${plan.plannedCount} 次提醒 · ${plan.repeatText} · $typeText"
                    plan.isSnoozed -> "稍后提醒 · ${plan.scheduledTimeText.orEmpty()}"
                    plan.reminderType == ReminderType.SCHEDULED ->
                        "今天 ${plan.scheduledTimeText.orEmpty()} · ${plan.repeatText} · $typeText"
                    else -> "${plan.repeatText} · $typeText"
                },
                modifier = Modifier.padding(top = AppSpacing.current.small),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
            )
            if (plan.isSnoozed) {
                Text(
                    text = "等待再次提醒",
                    modifier = Modifier.padding(top = AppSpacing.current.extraSmall),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
                )
            }
            if (plan.reminderType == ReminderType.RANDOM && plan.plannedCount > 0) {
                Text(
                    text = "已计划 ${plan.plannedCount} 次",
                    modifier = Modifier.padding(top = AppSpacing.current.extraSmall),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
                )
                SegmentedProgressBar(
                    completedCount = plan.completedCount,
                    totalCount = plan.plannedCount,
                    modifier = Modifier.padding(top = AppSpacing.current.small)
                )
            }
        }
    }
}

@Composable
private fun FuturePlanCard(
    plan: FuturePlanSummary,
    onClick: () -> Unit
) {
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = AppRadius.current.largeShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.current.large),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.extraSmall)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleMedium
                )
                StatusBadge(
                    text = "待执行",
                    tone = StatusBadgeTone.Info
                )
            }
            Text(
                text = plan.scheduleText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = plan.detailText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReminderTaskCard(
    reminder: ReminderRecord,
    displayText: String,
    isOnceExpired: Boolean,
    onClick: () -> Unit
) {
    val isEnabled = reminder.rule.isEnabled
    val textAlpha = if (isEnabled) 1f else 0.72f
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = AppRadius.current.largeShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
            },
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.current.large)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha)
                )
                if (isOnceExpired) {
                    StatusBadge(
                        text = "仅一次 · 已过期",
                        tone = StatusBadgeTone.Neutral
                    )
                } else if (!isEnabled) {
                    StatusBadge(
                        text = "已暂停",
                        tone = StatusBadgeTone.Neutral
                    )
                }
            }
            Text(
                text = displayText,
                modifier = Modifier.padding(top = AppSpacing.current.small),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
            )
        }
    }
}

@Composable
private fun TaskListDivider(
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = AppSpacing.current.large),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)
    )
}
