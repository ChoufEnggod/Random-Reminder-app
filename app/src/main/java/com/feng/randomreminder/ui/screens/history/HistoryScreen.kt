package com.feng.randomreminder.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.data.local.dao.NotificationLogAction
import com.feng.randomreminder.data.repository.NotificationLogRecord
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing
import com.feng.randomreminder.ui.util.RelativeDateFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
@Suppress("UNUSED_PARAMETER")
fun HistoryScreen(
    modifier: Modifier = Modifier,
    logs: List<NotificationLogRecord> = emptyList(),
    onOpenDetail: (String) -> Unit = {}
) {
    val screenPadding = AppSpacing.current.extraLarge
    val itemSpacing = AppSpacing.current.small
    val displayedLogs = remember(logs) { collapseHistoryLogs(logs) }
    val groupedLogs = displayedLogs.groupBy { it.dayGroupLabel() }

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

        if (displayedLogs.isEmpty()) {
            item(key = "records-empty") {
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppRadius.current.extraLargeShape
                ) {
                    Text(
                        text = "还没有提醒记录",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        } else {
            groupedLogs.forEach { (groupLabel, groupLogs) ->
                item(key = "group-$groupLabel") {
                    Text(
                        text = groupLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                groupLogs.forEachIndexed { index, log ->
                    item(key = log.id) {
                        Column {
                            HistoryLogCard(log = log)
                            if (index < groupLogs.lastIndex) {
                                HistoryLogDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryLogDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.current.large,
                end = AppSpacing.current.large,
                top = AppSpacing.current.small
            )
            .height(1.dp)
            .alpha(0.48f)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun HistoryLogCard(
    log: NotificationLogRecord
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        shape = AppRadius.current.largeShape
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.extraSmall)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = log.titleSnapshot,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = log.action.toActionText(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = log.contentSnapshot?.takeIf { it.isNotBlank() } ?: "无内容",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = buildString {
                    if (log.action == NotificationLogAction.MISSED) {
                        append("原定 ")
                        append(RelativeDateFormatter.formatDateTime(log.scheduledAtMillis ?: log.triggeredAtMillis))
                    } else {
                        append("触发 ")
                        append(RelativeDateFormatter.formatDateTime(log.triggeredAtMillis))
                    }
                    if (log.action == NotificationLogAction.SNOOZED && log.snoozeUntilMillis != null) {
                        append(" · 稍后到 ")
                        append(RelativeDateFormatter.formatDateTime(log.snoozeUntilMillis))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

private fun NotificationLogRecord.dayGroupLabel(): String {
    val zoneId = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(triggeredAtMillis).atZone(zoneId).toLocalDate()
    val today = LocalDate.now(zoneId)
    return when (date) {
        today -> "今天"
        today.minusDays(1) -> "昨天"
        else -> "更早"
    }
}

internal fun collapseHistoryLogs(logs: List<NotificationLogRecord>): List<NotificationLogRecord> {
    val planLogs = logs
        .filter { it.planId != null }
        .groupBy { it.planId!! }
        .values
        .mapNotNull { logsForPlan ->
            logsForPlan.maxWithOrNull(
                compareBy<NotificationLogRecord> { it.actionAtMillis ?: it.triggeredAtMillis }
                    .thenBy { it.createdAtMillis }
            )
        }

    val looseLogs = logs.filter { it.planId == null }
    return (planLogs + looseLogs).sortedWith(
        compareByDescending<NotificationLogRecord> { it.actionAtMillis ?: it.triggeredAtMillis }
            .thenByDescending { it.createdAtMillis }
    )
}

private fun String.toActionText(): String =
    when (this) {
        NotificationLogAction.TRIGGERED -> "已提醒"
        NotificationLogAction.COMPLETED -> "已完成"
        NotificationLogAction.SKIPPED -> "已跳过"
        NotificationLogAction.SNOOZED -> "已稍后"
        NotificationLogAction.MISSED -> "已错过"
        else -> this
    }
