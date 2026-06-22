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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.components.StatusBadge
import com.feng.randomreminder.ui.components.StatusBadgeTone
import com.feng.randomreminder.ui.theme.AppSpacing

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    onOpenDetail: (String) -> Unit = {}
) {
    val items = remember {
        listOf(
            HistoryUiItem("water", "喝水提醒", "今天 09:30", "已完成", StatusBadgeTone.Success),
            HistoryUiItem("stand", "站立休息", "今天 11:00", "待处理", StatusBadgeTone.Warning),
            HistoryUiItem("focus", "专注时间", "昨天 16:20", "已跳过", StatusBadgeTone.Neutral)
        )
    }
    val screenPadding = AppSpacing.current.extraLarge
    val itemSpacing = AppSpacing.current.medium
    val cardPadding = AppSpacing.current.large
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

        itemsIndexed(
            items = items,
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
                            .padding(cardPadding),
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

                if (index < items.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = dividerStartPadding,
                                end = dividerEndPadding,
                                top = AppSpacing.current.medium
                            )
                            .height(1.dp)
                            .alpha(0.28f)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
        }
    }
}

private data class HistoryUiItem(
    val id: String,
    val title: String,
    val time: String,
    val status: String,
    val tone: StatusBadgeTone
)

@Composable
fun HistoryDetailScreen(
    modifier: Modifier = Modifier
) {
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
                    text = "喝水提醒",
                    style = MaterialTheme.typography.titleMedium
                )
                StatusBadge(
                    text = "已完成",
                    tone = StatusBadgeTone.Success
                )
                Text(
                    text = "当前为 UI 检查占位页，不包含真实历史数据。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
