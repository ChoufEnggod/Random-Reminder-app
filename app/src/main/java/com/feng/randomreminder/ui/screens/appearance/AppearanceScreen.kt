package com.feng.randomreminder.ui.screens.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.RadioButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.theme.AppSpacing
import com.feng.randomreminder.ui.theme.ThemeColor
import com.feng.randomreminder.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    modifier: Modifier = Modifier,
    themeMode: ThemeMode = ThemeMode.FollowSystem,
    themeColor: ThemeColor = ThemeColor.Default,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onThemeColorChange: (ThemeColor) -> Unit = {}
) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            top = 16.dp,
            start = 16.dp,
            end = 16.dp,
            bottom = 100.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.sectionSpacing)
    ) {
        item(key = "title") {
            Text(
                text = "外观",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item(key = "theme-mode") {
            AppCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        ThemeOptionRow(
                            label = mode.label,
                            selected = themeMode == mode,
                            onSelect = { onThemeModeChange(mode) }
                        )
                    }
                }
            }
        }

        item(key = "theme-color") {
            AppCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "主题颜色",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "选择界面的强调色，按钮、导航和选中状态会立即跟随。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThemeColor.entries.forEach { color ->
                            ThemeColorOptionChip(
                                label = color.label,
                                selected = themeColor == color,
                                onSelect = { onThemeColorChange(color) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionRow(
    label: String,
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
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ThemeColorOptionChip(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onSelect),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onSelect
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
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
