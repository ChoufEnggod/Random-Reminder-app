package com.feng.randomreminder.ui.screens.appearance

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
fun AppearanceScreen(
    modifier: Modifier = Modifier,
    onOpenCustomColor: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "外观",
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
                    text = "主题预设",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "颜色、间距和圆角已统一到设计系统。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppButton(
                    onClick = onOpenCustomColor,
                    variant = AppButtonVariant.Secondary,
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "自定义颜色")
                }
            }
        }

        AppCard(
            modifier = Modifier.fillMaxWidth(),
            shape = AppRadius.current.largeShape
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "显示密度",
                    style = MaterialTheme.typography.titleMedium
                )
                AppButton(
                    onClick = {},
                    variant = AppButtonVariant.Outline,
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "标准间距")
                }
            }
        }
    }
}

@Composable
fun CustomColorScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "自定义颜色",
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
                    text = "颜色预设",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "当前为自定义颜色占位，不保存真实主题配置。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
