package com.feng.randomreminder.ui.screens.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.components.StatusBadge
import com.feng.randomreminder.ui.components.StatusBadgeTone
import com.feng.randomreminder.ui.theme.AppSpacing

private enum class HistoryViewMode {
    Records,
    Stats
}

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    onOpenDetail: (String) -> Unit = {}
) {
    var selectedModeName by rememberSaveable { mutableStateOf(HistoryViewMode.Records.name) }
    val selectedMode = HistoryViewMode.valueOf(selectedModeName)
    val groups = remember { historyGroups() }
    val screenPadding = AppSpacing.current.extraLarge
    val itemSpacing = AppSpacing.current.small
    val cardPadding = AppSpacing.current.medium
    val contentSpacing = AppSpacing.current.extraSmall
    val cardShape = AppRadius.current.largeShape
    val dividerStartPadding = cardPadding
    val dividerEndPadding = AppSpacing.current.screen

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(screenPadding),
        verticalArrangement = Arrangement.spacedBy(itemSpacing)
    ) {
        item(key = "title") {
            Text(
                text = "历史",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item(key = "mode-switch") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
            ) {
                FilterChip(
                    selected = selectedMode == HistoryViewMode.Records,
                    onClick = { selectedModeName = HistoryViewMode.Records.name },
                    label = { Text(text = "记录") },
                    shape = AppRadius.current.pillShape
                )
                FilterChip(
                    selected = selectedMode == HistoryViewMode.Stats,
                    onClick = { selectedModeName = HistoryViewMode.Stats.name },
                    label = { Text(text = "统计") },
                    shape = AppRadius.current.pillShape
                )
            }
        }

        if (selectedMode == HistoryViewMode.Stats) {
            item(key = "stats-placeholder") {
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppRadius.current.extraLargeShape
                ) {
                    Text(
                        text = "统计视图",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "统计视图将在接入真实历史数据后显示任务完成趋势。",
                        modifier = Modifier.padding(top = AppSpacing.current.small),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            groups.forEach { group ->
                item(key = "${group.title}-title") {
                    Text(
                        text = group.title,
                        modifier = Modifier.padding(top = AppSpacing.current.small),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                itemsIndexed(
                    items = group.items,
                    key = { _, item -> item.id }
                ) { index, item ->
                    Column {
                        androidx.compose.material3.Card(
                            onClick = { onOpenDetail(item.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = cardShape,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = cardPadding,
                                        vertical = AppSpacing.current.medium
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(contentSpacing)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = item.time,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(
                                    text = item.status,
                                    tone = item.tone
                                )
                            }
                        }

                        if (index < group.items.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = dividerStartPadding,
                                        end = dividerEndPadding,
                                        top = AppSpacing.current.small
                                    )
                                    .height(1.dp)
                                    .alpha(0.38f)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class HistoryGroup(
    val title: String,
    val items: List<HistoryUiItem>
)

private data class HistoryUiItem(
    val id: String,
    val title: String,
    val time: String,
    val status: String,
    val tone: StatusBadgeTone,
    val content: String,
    val triggerTime: String,
    val reminderType: String,
    val repeatRule: String
)

@Composable
fun HistoryDetailScreen(
    historyId: String,
    modifier: Modifier = Modifier
) {
    val detail = remember(historyId) { historyDetailById(historyId) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "历史详情",
            style = MaterialTheme.typography.headlineMedium
        )

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = detail.title,
                    style = MaterialTheme.typography.titleMedium
                )
                HistoryDetailStatusRow(
                    status = detail.status,
                    tone = detail.tone
                )
                HistoryDetailRow(
                    label = "提醒内容",
                    value = detail.content
                )
                HistoryDetailRow(
                    label = "触发时间",
                    value = detail.triggerTime
                )
                HistoryDetailRow(
                    label = "提醒类型",
                    value = detail.reminderType
                )
                HistoryDetailRow(
                    label = "重复规则",
                    value = detail.repeatRule
                )
            }
        }
    }
}

@Composable
private fun HistoryDetailStatusRow(
    status: String,
    tone: StatusBadgeTone
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "执行状态",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        StatusBadge(
            text = status,
            tone = tone
        )
    }
}

@Composable
private fun HistoryDetailRow(
    label: String,
    value: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.extraSmall)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun historyDetailById(id: String): HistoryUiItem {
    return historyGroups()
        .flatMap { group -> group.items }
        .firstOrNull { item -> item.id == id }
        ?: historyGroups().first().items.first()
}

private fun historyGroups(): List<HistoryGroup> {
    return listOf(
        HistoryGroup(
            title = "今天",
            items = listOf(
                HistoryUiItem(
                    id = "water",
                    title = "喝水提醒",
                    time = "09:30 · 已发送",
                    status = "已完成",
                    tone = StatusBadgeTone.Success,
                    content = "补充水分，保持专注状态。",
                    triggerTime = "今天 09:30",
                    reminderType = "随机提醒",
                    repeatRule = "每天"
                ),
                HistoryUiItem(
                    id = "stand",
                    title = "站立休息",
                    time = "11:00 · 等待处理",
                    status = "待处理",
                    tone = StatusBadgeTone.Warning,
                    content = "离开座位活动一下，缓解久坐疲劳。",
                    triggerTime = "今天 11:00",
                    reminderType = "随机提醒",
                    repeatRule = "工作日"
                ),
                HistoryUiItem(
                    id = "review",
                    title = "回顾计划",
                    time = "21:30 · 未响应",
                    status = "已错过",
                    tone = StatusBadgeTone.Error,
                    content = "简单回顾今天完成的事项。",
                    triggerTime = "今天 21:30",
                    reminderType = "定时提醒",
                    repeatRule = "每天"
                )
            )
        ),
        HistoryGroup(
            title = "昨天",
            items = listOf(
                HistoryUiItem(
                    id = "focus",
                    title = "专注时间",
                    time = "16:20 · 用户跳过",
                    status = "已跳过",
                    tone = StatusBadgeTone.Neutral,
                    content = "开始一段不被打扰的专注时间。",
                    triggerTime = "昨天 16:20",
                    reminderType = "定时提醒",
                    repeatRule = "每天"
                ),
                HistoryUiItem(
                    id = "stretch",
                    title = "拉伸放松",
                    time = "20:00 · 已发送",
                    status = "已完成",
                    tone = StatusBadgeTone.Success,
                    content = "进行肩颈和腰背拉伸。",
                    triggerTime = "昨天 20:00",
                    reminderType = "定时提醒",
                    repeatRule = "周末"
                )
            )
        ),
        HistoryGroup(
            title = "更早",
            items = listOf(
                HistoryUiItem(
                    id = "weekend-water",
                    title = "喝水提醒",
                    time = "周日 · 5 次提醒",
                    status = "已完成",
                    tone = StatusBadgeTone.Success,
                    content = "周末保持饮水节奏。",
                    triggerTime = "周日全天，共 5 次",
                    reminderType = "随机提醒",
                    repeatRule = "周末"
                )
            )
        )
    )
}
