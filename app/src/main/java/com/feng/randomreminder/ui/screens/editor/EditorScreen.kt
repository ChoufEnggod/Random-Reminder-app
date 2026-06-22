package com.feng.randomreminder.ui.screens.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.feng.randomreminder.ui.components.AppButton
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing

enum class ReminderEditorMode {
    Create,
    Edit
}

@Composable
fun EditorScreen(
    modifier: Modifier = Modifier,
    mode: ReminderEditorMode = ReminderEditorMode.Edit,
    onOpenReminderDetail: () -> Unit = {},
    onOpenEditReminder: () -> Unit = {}
) {
    val title = when (mode) {
        ReminderEditorMode.Create -> "新建提醒"
        ReminderEditorMode.Edit -> "编辑提醒"
    }
    val actionText = when (mode) {
        ReminderEditorMode.Create -> "保存占位提醒"
        ReminderEditorMode.Edit -> "更新占位提醒"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium
        )

        AppCard(
            modifier = Modifier.fillMaxWidth(),
            shape = AppRadius.current.largeShape
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "提醒内容",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "这里保留为界面占位，不保存真实数据。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppButton(
                    onClick = {},
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = actionText)
                }
                AppButton(
                    onClick = onOpenReminderDetail,
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "查看提醒详情")
                }
                if (mode == ReminderEditorMode.Create) {
                    AppButton(
                        onClick = onOpenEditReminder,
                        shape = AppRadius.current.pillShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "进入编辑提醒")
                    }
                }
            }
        }
    }
}

@Composable
fun ReminderDetailScreen(
    modifier: Modifier = Modifier,
    onOpenEditReminder: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "提醒详情",
            style = MaterialTheme.typography.headlineMedium
        )

        AppCard(
            modifier = Modifier.fillMaxWidth(),
            shape = AppRadius.current.largeShape
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "占位提醒",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "当前为提醒详情占位，不包含真实提醒数据。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppButton(
                    onClick = onOpenEditReminder,
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "编辑提醒")
                }
            }
        }
    }
}
