package com.feng.randomreminder.ui.screens.appearance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.RadioButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.theme.AppSpacing
import com.feng.randomreminder.ui.theme.ThemeMode

@Composable
fun AppearanceScreen(
    modifier: Modifier = Modifier,
    themeMode: ThemeMode = ThemeMode.FollowSystem,
    onThemeModeChange: (ThemeMode) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.sectionSpacing)
    ) {
        Text(
            text = "外观",
            style = MaterialTheme.typography.headlineMedium
        )

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.contentSpacing)
            ) {
                Text(
                    text = "主题模式",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "选择界面的深浅色模式，修改后会立即生效。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ThemeMode.entries.forEach { mode ->
                    ThemeModeOptionRow(
                        mode = mode,
                        selected = themeMode == mode,
                        onSelect = { onThemeModeChange(mode) }
                    )
                }
            }
        }

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.contentSpacing)
            ) {
                Text(
                    text = "主题颜色",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "当前版本使用默认主题色，后续可在这里扩展更多颜色方案。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ThemeModeOptionRow(
    mode: ThemeMode,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = AppSpacing.current.supportingSpacing),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.contentSpacing)
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect
        )
        Text(
            text = mode.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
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
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.contentSpacing)
            ) {
                Text(
                    text = "颜色预设",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "当前版本暂不提供自定义颜色，界面会使用默认主题色。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
