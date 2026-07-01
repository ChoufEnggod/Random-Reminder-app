package com.example.randomreminder

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.feng.randomreminder.data.local.dao.ReminderPlanStatus
import com.feng.randomreminder.data.local.database.AppDatabase
import com.feng.randomreminder.notification.AndroidReminderAlarmBackend
import com.feng.randomreminder.notification.NotificationPermissionCompat
import com.feng.randomreminder.notification.ReminderPermissionChecker
import com.feng.randomreminder.notification.ReminderPermissionState
import com.feng.randomreminder.notification.ReminderNotificationChannels
import com.feng.randomreminder.notification.ReminderNotificationConfig
import com.feng.randomreminder.notification.ReminderScheduler
import com.feng.randomreminder.notification.ReminderTestAlarmScheduler
import com.feng.randomreminder.permission.BackgroundPermissionNavigator
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.randomreminder.ui.theme.RandomReminderTheme
import com.feng.randomreminder.ui.navigation.NavigationShell
import com.feng.randomreminder.ui.theme.ThemeColor
import com.feng.randomreminder.ui.theme.ThemeMode
import com.feng.randomreminder.ui.theme.ThemePreferenceStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope

class MainActivity : ComponentActivity() {
    private var initialReminderDetailId by mutableStateOf<String?>(null)
    var reminderPermissionState by mutableStateOf<ReminderPermissionState?>(null)
        private set
    private var lastNotificationAllowed: Boolean? = null
    private var lastReminderChannelAllowed: Boolean? = null
    private var lastExactAlarmAllowed: Boolean? = null
    private val permissionPrefs by lazy {
        getSharedPreferences("reminder_permissions", MODE_PRIVATE)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshNotificationPermissionsAndSchedule()
        if (!granted && !NotificationPermissionCompat.hasNotificationPermission(this)) {
            openNotificationSettings()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialReminderDetailId = intent.safeReminderIdExtra()
        configureRefreshRatePreference()
        setContent {
            val themePreferenceStore = remember {
                ThemePreferenceStore(this@MainActivity)
            }
            val themeMode by themePreferenceStore.themeMode.collectAsState(
                initial = ThemeMode.FollowSystem
            )
            val themeColor by themePreferenceStore.themeColor.collectAsState(
                initial = ThemeColor.Default
            )
            val themeScope = rememberCoroutineScope()

            RandomReminderTheme(
                themeMode = themeMode,
                themeColor = themeColor
            ) {
                RandomReminderApp(
                    initialReminderDetailId = initialReminderDetailId,
                    permissionState = reminderPermissionState,
                    themeMode = themeMode,
                    themeColor = themeColor,
                    onThemeModeChange = { mode ->
                        themeScope.launch {
                            themePreferenceStore.setThemeMode(mode)
                        }
                    },
                    onThemeColorChange = { color ->
                        themeScope.launch {
                            themePreferenceStore.setThemeColor(color)
                        }
                    },
                    onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
                    onOpenExactAlarmSettings = ::openExactAlarmSettings,
                    onOpenNotificationSettings = ::openNotificationSettings,
                    onOpenBackgroundRunSettings = ::openBackgroundRunSettings,
                    onOpenAutoStartSettings = ::openAutoStartSettings
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshNotificationPermissionsAndSchedule()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initialReminderDetailId = intent.safeReminderIdExtra()
    }

    private fun configureRefreshRatePreference() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return

        window.decorView.post {
            val display = window.decorView.display ?: return@post
            val preferredRefreshRate = display.supportedModes
                .map { it.refreshRate }
                .filter { it >= 60f }
                .maxOrNull()
                ?: display.refreshRate

            window.attributes = window.attributes.apply {
                this.preferredRefreshRate = preferredRefreshRate
            }
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        val state = ReminderPermissionChecker.check(this)
        if (state.notificationPermissionGranted && !state.reminderChannelEnabled) {
            openNotificationSettings()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (state.notificationPermissionGranted) {
                openNotificationSettings()
            } else {
                val attemptedRuntimeRequest = permissionPrefs.getBoolean(
                    NotificationPermissionAttemptedKey,
                    false
                )
                val canAskAgain = !attemptedRuntimeRequest ||
                    shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                if (canAskAgain) {
                    permissionPrefs.edit()
                        .putBoolean(NotificationPermissionAttemptedKey, true)
                        .apply()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openNotificationSettings()
                }
            }
        } else {
            openNotificationSettings()
        }
    }

    fun openExactAlarmSettings() {
        startActivitySafely(
            intent = NotificationPermissionCompat.exactAlarmSettingsIntent(this),
            fallback = NotificationPermissionCompat.appSettingsIntent(this),
            fallbackMessage = "无法直接打开精确闹钟设置，请在应用设置中检查提醒权限。"
        )
    }

    fun openNotificationSettings() {
        startActivitySafely(
            intent = NotificationPermissionCompat.notificationSettingsIntent(this),
            fallback = NotificationPermissionCompat.appSettingsIntent(this),
            fallbackMessage = "无法直接打开通知设置，请在应用设置中检查通知权限。"
        )
    }

    fun openBackgroundRunSettings() {
        val opened = BackgroundPermissionNavigator.open(this)
        if (!opened) {
            Toast.makeText(
                this,
                "请手动进入系统设置 → 电池 → 后台耗电管理，找到提醒，并选择允许后台耗电。",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openAutoStartSettings() {
        val opened = BackgroundPermissionNavigator.openAutoStart(this)
        if (!opened) {
            Toast.makeText(
                this,
                "请在系统设置中搜索“自启动”或“开机启动”，找到提醒并选择允许。",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun scheduleTestAlarm() {
        val registered = ReminderTestAlarmScheduler.scheduleOneMinuteTestAlarm(this)
        Toast.makeText(
            this,
            if (registered) {
                "已安排 60 秒后的测试 Alarm，请退到桌面或锁屏观察通知。"
            } else {
                "测试 Alarm 未能注册，请查看 ReminderSchedule 日志。"
            },
            Toast.LENGTH_LONG
        ).show()
    }

    private fun startActivitySafely(
        intent: Intent,
        fallback: Intent,
        fallbackMessage: String
    ) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, fallbackMessage, Toast.LENGTH_LONG).show()
            startFallbackSettings(fallback)
        } catch (_: RuntimeException) {
            Toast.makeText(this, fallbackMessage, Toast.LENGTH_LONG).show()
            startFallbackSettings(fallback)
        }
    }

    private fun startFallbackSettings(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: RuntimeException) {
            Toast.makeText(this, "无法打开系统设置，请手动进入应用设置检查提醒权限。", Toast.LENGTH_LONG).show()
        }
    }

    private fun rescheduleAllPendingReminderPlans() {
        lifecycleScope.launch(Dispatchers.IO) {
            val database = AppDatabase.getInstance(this@MainActivity)
            val now = System.currentTimeMillis()
            val plans = database.reminderPlanDao().getSchedulablePendingPlansAfter(
                pendingStatus = ReminderPlanStatus.PENDING,
                nowMillis = now
            )
            ReminderScheduler(
                alarmBackend = AndroidReminderAlarmBackend(this@MainActivity),
                clock = { now }
            ).scheduleFuturePendingPlans(plans)
        }
    }

    fun refreshNotificationPermissionsAndSchedule() {
        ReminderNotificationChannels.createReminderChannel(this)
        val state = ReminderPermissionChecker.check(this)
        reminderPermissionState = state
        val notificationAllowed = state.notificationPermissionGranted
        val reminderChannelAllowed = state.reminderChannelEnabled
        val exactAlarmAllowed = state.exactAlarmGranted
        val shouldReschedule =
            lastNotificationAllowed == null ||
                lastReminderChannelAllowed == null ||
                lastExactAlarmAllowed == null ||
                (lastNotificationAllowed == false && notificationAllowed) ||
                (lastReminderChannelAllowed == false && reminderChannelAllowed) ||
                (lastExactAlarmAllowed == false && exactAlarmAllowed)

        lastNotificationAllowed = notificationAllowed
        lastReminderChannelAllowed = reminderChannelAllowed
        lastExactAlarmAllowed = exactAlarmAllowed

        if (shouldReschedule) {
            rescheduleAllPendingReminderPlans()
        }
    }

    private fun Intent.safeReminderIdExtra(): String? =
        getStringExtra(ReminderNotificationConfig.ExtraReminderId)
            ?.takeIf { it.isNotBlank() }

    private companion object {
        const val NotificationPermissionAttemptedKey = "notification_permission_attempted"
    }
}

@Composable
fun RandomReminderApp(
    initialReminderDetailId: String? = null,
    permissionState: ReminderPermissionState? = null,
    themeMode: ThemeMode = ThemeMode.FollowSystem,
    themeColor: ThemeColor = ThemeColor.Default,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onThemeColorChange: (ThemeColor) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onOpenBackgroundRunSettings: () -> Unit = {},
    onOpenAutoStartSettings: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        NavigationShell(
            initialReminderDetailId = initialReminderDetailId,
            permissionState = permissionState,
            themeMode = themeMode,
            themeColor = themeColor,
            onThemeModeChange = onThemeModeChange,
            onThemeColorChange = onThemeColorChange,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onOpenBackgroundRunSettings = onOpenBackgroundRunSettings,
            onOpenAutoStartSettings = onOpenAutoStartSettings
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RandomReminderAppPreview() {
    RandomReminderTheme {
        RandomReminderApp()
    }
}
