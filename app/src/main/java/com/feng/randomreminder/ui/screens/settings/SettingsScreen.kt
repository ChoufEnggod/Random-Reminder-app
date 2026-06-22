package com.feng.randomreminder.ui.screens.settings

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
import com.feng.randomreminder.ui.components.AppButtonVariant
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onOpenAppearance: () -> Unit = {},
    onOpenPermissionInfo: () -> Unit = {},
    onOpenAbout: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "设置",
            style = MaterialTheme.typography.headlineMedium
        )

        SettingsSection(title = "提醒偏好") {
            AppButton(
                onClick = onOpenPermissionInfo,
                variant = AppButtonVariant.Outline,
                shape = AppRadius.current.pillShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "权限说明")
            }
        }

        SettingsSection(title = "应用设置") {
            AppButton(
                onClick = onOpenAppearance,
                variant = AppButtonVariant.Ghost,
                shape = AppRadius.current.pillShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "外观设置")
            }
            AppButton(
                onClick = onOpenAbout,
                variant = AppButtonVariant.Outline,
                shape = AppRadius.current.pillShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "关于 App")
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        shape = AppRadius.current.largeShape
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "当前为界面占位，不包含真实业务设置。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}

@Composable
fun PermissionInfoScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "权限说明",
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
                    text = "权限用途",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "当前为权限说明占位，不申请或接入任何系统权限。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AboutAppScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "关于 App",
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
                    text = "RandomReminder",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "当前为关于页占位，不包含远程内容或真实版本查询。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
