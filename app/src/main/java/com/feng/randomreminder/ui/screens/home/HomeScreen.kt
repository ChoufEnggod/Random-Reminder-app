package com.feng.randomreminder.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.components.AppCardVariant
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
    val itemSpacing = AppSpacing.current.cardSpacing
    val contentSpacing = AppSpacing.current.supportingSpacing

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(screenPadding),
        verticalArrangement = Arrangement.spacedBy(itemSpacing)
    ) {
        item(key = "header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.contentSpacing)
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
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppSpacing.current.supportingSpacing),
                    variant = AppCardVariant.Filled
                ) {
                    Column(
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

            todayPlans.forEach { plan ->
                item(key = "today-${plan.itemId}") {
                    TodayPlanCard(
                        plan = plan,
                        onClick = { onOpenReminderDetail(plan.reminderId) }
                    )
                }
            }
        } else {
            if (futurePlans.isEmpty()) {
                item(key = "future-empty") {
                    AppCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = AppCardVariant.Filled
                    ) {
                        Column(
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
                futurePlans.forEach { plan ->
                    item(key = "future-${plan.planId}") {
                        FuturePlanCard(
                            plan = plan,
                            onClick = { onOpenReminderDetail(plan.reminderId) }
                        )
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
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.cardSpacing)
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
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.sectionSpacing)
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
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                variant = AppCardVariant.Filled
            ) {
                Text(
                    text = "还没有提醒，先新建一个吧。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        reminders.forEach { reminder ->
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
    val primaryText = when {
        plan.reminderType == ReminderType.RANDOM -> "今日 ${plan.plannedCount} 次提醒"
        plan.isSnoozed -> "稍后提醒 · ${plan.scheduledTimeText.orEmpty()}"
        plan.reminderType == ReminderType.SCHEDULED -> "今天 ${plan.scheduledTimeText.orEmpty()}"
        else -> plan.repeatText
    }
    val supportingText = when {
        plan.reminderType == ReminderType.RANDOM -> "${plan.repeatText} · $typeText"
        plan.reminderType == ReminderType.SCHEDULED -> "${plan.repeatText} · $typeText"
        else -> typeText
    }

    AppCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = if (plan.isEnabled) AppCardVariant.Filled else AppCardVariant.Outlined
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.contentSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = plan.title,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = AppSpacing.current.medium),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha)
                )
                StatusBadge(
                    text = statusText,
                    tone = statusTone
                )
            }
            Text(
                text = primaryText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha)
            )
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
            )
            if (plan.isSnoozed) {
                Text(
                    text = "等待再次提醒",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
                )
            }
            if (plan.reminderType == ReminderType.RANDOM && plan.plannedCount > 0) {
                Text(
                    text = "已计划 ${plan.plannedCount} 次",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
                )
                SegmentedProgressBar(
                    completedCount = plan.completedCount,
                    totalCount = plan.plannedCount,
                    modifier = Modifier.padding(top = AppSpacing.current.extraSmall)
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
    AppCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = AppCardVariant.Filled
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.contentSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = plan.title,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = AppSpacing.current.medium),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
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
    AppCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = if (isEnabled) AppCardVariant.Filled else AppCardVariant.Outlined,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(AppSpacing.current.compactCardPadding)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.supportingSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = reminder.title,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = AppSpacing.current.medium),
                    style = MaterialTheme.typography.titleLarge,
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
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
            )
        }
    }
}
