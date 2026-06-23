package com.feng.randomreminder.permission

import android.content.Context

class FirstLaunchPermissionGuidanceStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PreferencesName,
        Context.MODE_PRIVATE
    )

    fun shouldShow(): Boolean =
        shouldShowFirstLaunchPermissionGuidance(
            alreadyShown = preferences.getBoolean(ShownKey, false)
        )

    fun markShown() {
        preferences.edit().putBoolean(ShownKey, true).apply()
    }

    private companion object {
        const val PreferencesName = "first_launch_guidance"
        const val ShownKey = "permission_guidance_shown"
    }
}

internal fun shouldShowFirstLaunchPermissionGuidance(alreadyShown: Boolean): Boolean =
    !alreadyShown

internal enum class FirstLaunchPermissionGuidanceAction {
    OpenPermissionInfo,
    Dismiss
}

internal fun handleFirstLaunchPermissionGuidanceAction(
    action: FirstLaunchPermissionGuidanceAction,
    markShown: () -> Unit,
    openPermissionInfo: () -> Unit
) {
    markShown()
    if (action == FirstLaunchPermissionGuidanceAction.OpenPermissionInfo) {
        openPermissionInfo()
    }
}
