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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.data.repository.ReminderRecord
import com.feng.randomreminder.domain.usecase.GetReminderDisplayTextUseCase
import com.feng.randomreminder.ui.components.AppButton
import com.feng.randomreminder.ui.components.StatusBadge
import com.feng.randomreminder.ui.components.StatusBadgeTone
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    todayReminders: List<ReminderRecord> = emptyList(),
    onOpenReminderDetail: (String) -> Unit = {}
) {
    val screenPadding = AppSpacing.current.extraLarge
    val itemSpacing = AppSpacing.current.small
    val contentSpacing = AppSpacing.current.extraSmall
    val cardShape = AppRadius.current.extraLargeShape
    val displayTextUseCase = remember { GetReminderDisplayTextUseCase() }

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
                    text = "今天还没有需要处理的提醒",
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
                        text = if (todayReminders.isEmpty()) {
                            "今日暂无待处理提醒"
                        } else {
                            "今日有 ${todayReminders.size} 条待处理提醒"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (todayReminders.isEmpty()) {
                            "保存提醒后，接入通知计划后将在这里显示今日提醒。"
                        } else {
                            "按提醒规则安排今天需要处理的事项。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        todayReminders.forEachIndexed { index, reminder ->
            item(key = "today-${reminder.id}") {
                ReminderTaskCard(
                    reminder = reminder,
                    displayText = displayTextUseCase(reminder.rule),
                    onClick = { onOpenReminderDetail(reminder.id) }
                )
            }
            if (index < todayReminders.lastIndex) {
                item(key = "today-divider-${reminder.id}") {
                    TaskListDivider()
                }
            }
        }
    }
}

@Composable
fun RemindersScreen(
    modifier: Modifier = Modifier,
    reminders: List<ReminderRecord> = emptyList(),
    onCreateReminder: () -> Unit = {},
    onOpenReminderDetail: (String) -> Unit = {}
) {
    val createReminderAction = rememberUpdatedState(onCreateReminder)
    val displayTextUseCase = remember { GetReminderDisplayTextUseCase() }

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
            ReminderTaskCard(
                reminder = reminder,
                displayText = displayTextUseCase(reminder.rule),
                onClick = { onOpenReminderDetail(reminder.id) }
            )
            if (index < reminders.lastIndex) {
                TaskListDivider()
            }
        }
    }
}

@Composable
private fun ReminderTaskCard(
    reminder: ReminderRecord,
    displayText: String,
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
                if (!isEnabled) {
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
