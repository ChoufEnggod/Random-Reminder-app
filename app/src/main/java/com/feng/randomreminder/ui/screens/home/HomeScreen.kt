package com.feng.randomreminder.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.feng.randomreminder.ui.components.AppButton
import com.feng.randomreminder.ui.components.SegmentedProgressBar
import com.feng.randomreminder.ui.components.StatusBadge
import com.feng.randomreminder.ui.components.StatusBadgeTone
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier
) {
    val todayItems = remember {
        listOf(
            TodayReminderItem("stand", "站立休息", "上午 · 2 次提醒 · 随机", "待处理", StatusBadgeTone.Warning, 1, 2),
            TodayReminderItem("water", "喝水提醒", "全天 · 5 次提醒 · 随机", "待处理", StatusBadgeTone.Warning, 2, 5),
            TodayReminderItem("focus", "专注时间", "每天 · 15:30", "已完成", StatusBadgeTone.Success),
            TodayReminderItem("stretch", "拉伸放松", "周末 · 20:00", "已跳过", StatusBadgeTone.Neutral),
            TodayReminderItem("review", "回顾计划", "每天 · 21:30", "已错过", StatusBadgeTone.Error)
        )
    }
    val pendingItems = remember(todayItems) {
        todayItems.filter { it.tone == StatusBadgeTone.Warning }
    }
    val otherItems = remember(todayItems) {
        todayItems.filterNot { it.tone == StatusBadgeTone.Warning }
    }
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
                Text(
                    text = "今天还有 2 件待处理",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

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
                        text = "已完成 1 / 共 5",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "还有 2 件待处理",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "pending-title") {
            SectionLabel(text = "待处理")
        }

        itemsIndexed(
            items = pendingItems,
            key = { _, item -> item.id }
        ) { _, item ->
            TodayReminderCard(item = item)
        }

        item(key = "other-title") {
            SectionLabel(
                text = "其他",
                modifier = Modifier.padding(top = AppSpacing.current.small)
            )
        }

        itemsIndexed(
            items = otherItems,
            key = { _, item -> item.id }
        ) { _, item ->
            TodayReminderCard(item = item)
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        modifier = modifier.padding(top = AppSpacing.current.small),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun TodayReminderCard(
    item: TodayReminderItem
) {
    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth(),
        shape = AppRadius.current.extraLargeShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.current.medium,
                    vertical = AppSpacing.current.medium
                ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.current.extraSmall)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = item.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(
                    text = item.status,
                    tone = item.tone
                )
            }

            if (item.remindedCount != null && item.totalCount != null && item.totalCount > 1) {
                RandomReminderProgress(
                    remindedCount = item.remindedCount,
                    totalCount = item.totalCount
                )
            }
        }
    }
}

@Composable
private fun RandomReminderProgress(
    remindedCount: Int,
    totalCount: Int
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.extraSmall)
    ) {
        Text(
            text = "已提醒 $remindedCount/$totalCount",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SegmentedProgressBar(
            completedCount = remindedCount,
            totalCount = totalCount
        )
    }
}

@Composable
fun RemindersScreen(
    modifier: Modifier = Modifier,
    onCreateReminder: () -> Unit = {},
    onOpenReminderDetail: (String) -> Unit = {}
) {
    val createReminderAction = rememberUpdatedState(onCreateReminder)
    val reminderRules = remember {
        listOf(
            ReminderRuleItem("water", "喝水提醒", "全天 · 每日 5 次"),
            ReminderRuleItem("stand", "站立休息", "工作日 · 每日 2 次"),
            ReminderRuleItem("focus", "专注时间", "下午 · 每日 1 次")
        )
    }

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

        reminderRules.forEach { rule ->
            androidx.compose.material3.Card(
                onClick = { onOpenReminderDetail(rule.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = AppRadius.current.largeShape,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.current.large)
                ) {
                    Text(
                        text = rule.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = rule.summary,
                        modifier = Modifier.padding(top = AppSpacing.current.small),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private data class TodayReminderItem(
    val id: String,
    val title: String,
    val summary: String,
    val status: String,
    val tone: StatusBadgeTone,
    val remindedCount: Int? = null,
    val totalCount: Int? = null
)

private data class ReminderRuleItem(
    val id: String,
    val title: String,
    val summary: String
)
