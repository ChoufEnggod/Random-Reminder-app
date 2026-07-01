package com.feng.randomreminder.ui.screens.settings

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.feng.randomreminder.notification.ReminderPermissionState
import com.feng.randomreminder.ui.components.AppButton
import com.feng.randomreminder.ui.components.AppButtonVariant
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.components.StatusBadge
import com.feng.randomreminder.ui.components.StatusBadgeTone
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onOpenAppearance: () -> Unit = {},
    onOpenPermissionInfo: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenChangelog: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.sectionSpacing)
    ) {
        Text(
            text = "设置",
            style = MaterialTheme.typography.headlineMedium
        )

        SettingsSection(
            title = "提醒偏好",
            description = "管理提醒所需权限与系统运行设置。"
        ) {
            AppButton(
                onClick = onOpenPermissionInfo,
                variant = AppButtonVariant.Outline,
                shape = AppRadius.current.pillShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "权限说明")
            }
        }

        SettingsSection(
            title = "应用设置",
            description = "调整界面外观并查看应用信息。"
        ) {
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
            AppButton(
                onClick = onOpenChangelog,
                variant = AppButtonVariant.Outline,
                shape = AppRadius.current.pillShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "更新日志")
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    AppCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.contentSpacing)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}

@Composable
fun PermissionInfoScreen(
    modifier: Modifier = Modifier,
    permissionState: ReminderPermissionState? = null,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onOpenBackgroundRunSettings: () -> Unit = {},
    onOpenAutoStartSettings: () -> Unit = {}
) {
    val state = permissionState
    val notificationReady = state?.let {
        it.notificationPermissionGranted && it.reminderChannelEnabled
    } ?: false
    val exactAlarmReady = state?.exactAlarmGranted ?: false
    var showOtherPaths by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "权限说明",
            style = MaterialTheme.typography.headlineMedium
        )

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "权限用途",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "为了让提醒准时出现，请开启通知权限、精确闹钟，并检查后台耗电和自启动设置。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "如果锁屏或退到桌面后不提醒，通常是手机限制了后台运行。你可以在系统电池设置中允许本 App 后台耗电。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PermissionStatusRow(
                    label = "通知权限",
                    statusText = if (notificationReady) "已开启" else "未开启",
                    tone = if (notificationReady) StatusBadgeTone.Success else StatusBadgeTone.Neutral
                )
                PermissionStatusRow(
                    label = "精确闹钟",
                    statusText = if (exactAlarmReady) "已开启" else "未开启",
                    tone = if (exactAlarmReady) StatusBadgeTone.Success else StatusBadgeTone.Neutral
                )
                PermissionStatusRow(
                    label = "后台耗电",
                    statusText = "需要手动确认",
                    tone = StatusBadgeTone.Neutral
                )
                PermissionStatusRow(
                    label = "自启动 / 开机启动",
                    statusText = "建议允许",
                    tone = StatusBadgeTone.Neutral
                )
                PermissionStatusRow(
                    label = "超级省电提醒",
                    statusText = "建议了解",
                    tone = StatusBadgeTone.Neutral
                )
                if (state?.isReady == true) {
                    Text(
                        text = "基础权限已开启，建议确认后台耗电和自启动。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                AppButton(
                    onClick = {
                        if (notificationReady) {
                            onOpenNotificationSettings()
                        } else {
                            onRequestNotificationPermission()
                        }
                    },
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "开启通知权限")
                }
                AppButton(
                    onClick = onOpenExactAlarmSettings,
                    variant = AppButtonVariant.Outline,
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "去开启精确闹钟")
                }
                AppButton(
                    onClick = onOpenBackgroundRunSettings,
                    variant = AppButtonVariant.Outline,
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "去检查后台耗电")
                }
                AppButton(
                    onClick = onOpenAutoStartSettings,
                    variant = AppButtonVariant.Outline,
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "去检查自启动")
                }
                Text(
                    text = "点击后会尽量打开相关设置页，不同手机可能仍需按路径手动查找。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "超级省电提醒",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "开启超级省电后，系统可能暂停提醒、后台运行和开机恢复。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "重要提醒前不要开启超级省电；如果开启过，退出超级省电后请打开一次“提醒”App，让计划恢复。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "常见手机设置路径",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "不同品牌名称可能略有差异。vivo / iQOO 可按这些路径检查：\n系统设置 → 电池 → 后台耗电管理 → 提醒 → 允许后台耗电\n系统设置 → 应用与权限 → 权限管理 → 自启动 → 提醒 → 允许",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "也可以查找类似路径：\n系统设置 → 电池 → 后台耗电管理 / 应用耗电管理 → 提醒 → 允许后台耗电或不限制",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "如果重启手机后没有提醒，请确认已允许本 App 自启动。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "其他手机可在系统设置中搜索“自启动”或“开机启动”。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "其他手机设置路径",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = { showOtherPaths = !showOtherPaths }) {
                        Text(text = if (showOtherPaths) "收起" else "展开查看")
                    }
                }
                if (showOtherPaths) {
                    Text(
                        text = "小米 / Redmi / POCO：\n设置 → 应用设置 → 应用管理 → 提醒 → 省电策略 → 无限制\n并在自启动管理中允许自启动\n\nOPPO / 一加 / realme：\n设置 → 电池 → 应用耗电管理 / 耗电异常优化 → 提醒 → 允许完全后台行为 / 不优化\n并开启自启动\n\n华为 / 荣耀：\n设置 → 应用和服务 → 应用启动管理 → 提醒 → 关闭自动管理\n然后开启自启动、关联启动、后台活动\n\n三星：\n设置 → 电池和设备维护 → 电池 → 后台使用限制 → 永不休眠的应用 → 添加 提醒\n\nPixel / 原生 Android：\n设置 → 应用 → 提醒 → 应用的电池使用情况 → 允许后台使用",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    statusText: String,
    tone: StatusBadgeTone
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        StatusBadge(
            text = statusText,
            tone = tone
        )
    }
}

@Composable
fun AboutAppScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
        }.getOrNull().orEmpty().ifBlank { "1.0" }
    }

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
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "提醒",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "一款轻量的日常提醒应用，支持固定时间与随机提醒，帮助你更从容地安排需要记住的小事。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                AppInfoRow(label = "应用名称", value = "提醒")
                AppInfoRow(label = "Application ID", value = "com.example.randomreminder")
                AppInfoRow(label = "当前版本", value = versionName)
            }
        }
    }
}

@Composable
fun ChangelogScreen(
    modifier: Modifier = Modifier
) {
    val sections = remember {
        listOf(
            "✨ UI Improvements" to listOf(
                "Unified information hierarchy across Today / Plan / History / Settings",
                "Improved card spacing and visual grouping",
                "Consistent layout system across all pages"
            ),
            "🎨 Theme System" to listOf(
                "Added Light / Dark / Follow System mode",
                "Introduced full Material 3 color system (background, surface, variant)",
                "Added ThemeColor support",
                "Improved visual consistency across all screens"
            ),
            "🧱 Design System" to listOf(
                "Unified Card, Badge, and spacing system",
                "Improved visual hierarchy (title > time > metadata)",
                "Reduced visual noise and improved readability"
            ),
            "🐛 Fixes" to listOf(
                "Fixed layout overflow in settings appearance page",
                "Fixed inconsistent theme application across screens",
                "Fixed UI spacing and alignment issues"
            ),
            "⚠️ Notes" to listOf(
                "No changes to reminder logic or notification system",
                "No database schema changes"
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "更新日志",
            style = MaterialTheme.typography.headlineMedium
        )

        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = "V1.2.0 - UI & Theme System Upgrade",
                    style = MaterialTheme.typography.titleLarge
                )
                sections.forEach { (title, entries) ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    entries.forEach { entry ->
                        Text(
                            text = "• $entry",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
