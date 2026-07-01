package com.feng.randomreminder.ui.theme

enum class ThemeMode(
    val preferenceValue: String,
    val label: String
) {
    FollowSystem("follow_system", "跟随系统"),
    Light("light", "浅色模式"),
    Dark("dark", "深色模式");

    companion object {
        fun fromPreference(value: String?): ThemeMode =
            entries.firstOrNull { it.preferenceValue == value } ?: FollowSystem
    }
}

data class ThemeState(
    val mode: ThemeMode,
    val color: ThemeColor,
    val isDark: Boolean
)
