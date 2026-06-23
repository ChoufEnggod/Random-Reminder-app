package com.feng.randomreminder.ui.screens.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.theme.AppSpacing

private enum class HistoryViewMode {
    Records,
    Stats
}

@Composable
@Suppress("UNUSED_PARAMETER")
fun HistoryScreen(
    modifier: Modifier = Modifier,
    onOpenDetail: (String) -> Unit = {}
) {
    var selectedModeName by rememberSaveable { mutableStateOf(HistoryViewMode.Records.name) }
    val selectedMode = HistoryViewMode.valueOf(selectedModeName)
    val screenPadding = AppSpacing.current.extraLarge
    val itemSpacing = AppSpacing.current.small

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
            item(key = "records-empty") {
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppRadius.current.extraLargeShape
                ) {
                    Text(
                        text = "暂无通知历史",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "提醒触发并执行后，历史记录会显示在这里。",
                        modifier = Modifier.padding(top = AppSpacing.current.small),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
fun HistoryDetailScreen(
    historyId: String,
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
                    text = "暂无通知历史",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "通知触发并执行后，详情会显示在这里。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
