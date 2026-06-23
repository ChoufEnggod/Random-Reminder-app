package com.feng.randomreminder.permission

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

object BackgroundPermissionNavigator {
    fun open(context: Context): Boolean {
        val packageName = context.packageName
        val packageLabel = context.applicationInfo.loadLabel(context.packageManager).toString()
        val intents = buildVendorIntents(packageName, packageLabel) + buildFallbackIntents(packageName)
        return intents.any { context.tryStartActivity(it) }
    }

    fun openAutoStart(context: Context): Boolean {
        val packageName = context.packageName
        val packageLabel = context.applicationInfo.loadLabel(context.packageManager).toString()
        val intents = buildAutoStartIntents(packageName, packageLabel) + listOf(
            appDetailsIntent(packageName),
            Intent(Settings.ACTION_APPLICATION_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return intents.any { context.tryStartActivity(it) }
    }

    private fun buildAutoStartIntents(
        packageName: String,
        packageLabel: String
    ): List<Intent> {
        val deviceName = "${Build.MANUFACTURER.orEmpty()} ${Build.BRAND.orEmpty()}".lowercase()
        return when {
            deviceName.hasAny("vivo", "iqoo") -> listOf(
                componentIntent("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
                componentIntent("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
            )
            deviceName.hasAny("oppo", "oneplus", "realme") -> oppoIntents()
            deviceName.hasAny("xiaomi", "redmi", "poco") -> xiaomiIntents(packageName, packageLabel)
            deviceName.hasAny("huawei", "honor") -> huaweiIntents()
            else -> emptyList()
        }
    }

    private fun buildVendorIntents(
        packageName: String,
        packageLabel: String
    ): List<Intent> {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        val deviceName = "$manufacturer $brand"
        return when {
            deviceName.hasAny("vivo", "iqoo") -> vivoIntents()
            deviceName.hasAny("oppo", "oneplus", "realme") -> oppoIntents()
            deviceName.hasAny("xiaomi", "redmi", "poco") -> xiaomiIntents(packageName, packageLabel)
            deviceName.hasAny("huawei", "honor") -> huaweiIntents()
            deviceName.hasAny("samsung") -> samsungIntents()
            else -> emptyList()
        }
    }

    private fun vivoIntents(): List<Intent> =
        listOf(
            componentIntent("com.iqoo.powersaving", "com.iqoo.powersaving.PowerSavingManagerActivity"),
            componentIntent("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
            componentIntent("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            componentIntent("com.vivo.abe", "com.vivo.abe.ui.AbeActivity")
        )

    private fun oppoIntents(): List<Intent> =
        listOf(
            componentIntent("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            componentIntent("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
            componentIntent("com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity"),
            componentIntent("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity")
        )

    private fun xiaomiIntents(
        packageName: String,
        packageLabel: String
    ): List<Intent> =
        listOf(
            componentIntent("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            componentIntent("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
                .putExtra("package_name", packageName)
                .putExtra("package_label", packageLabel),
            componentIntent("com.miui.securitycenter", "com.miui.powercenter.PowerSettings")
        )

    private fun huaweiIntents(): List<Intent> =
        listOf(
            componentIntent("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            componentIntent("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")
        )

    private fun samsungIntents(): List<Intent> =
        listOf(
            componentIntent("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            componentIntent("com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        )

    private fun buildFallbackIntents(packageName: String): List<Intent> =
        listOf(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            appDetailsIntent(packageName),
            Intent(Settings.ACTION_APPLICATION_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )

    private fun componentIntent(packageName: String, className: String): Intent =
        Intent().setComponent(ComponentName(packageName, className))

    private fun appDetailsIntent(packageName: String): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:$packageName"))

    private fun Context.tryStartActivity(intent: Intent): Boolean {
        val launchIntent = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (launchIntent.resolveActivity(packageManager) == null) return false
        return try {
            startActivity(launchIntent)
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun String.hasAny(vararg values: String): Boolean =
        values.any { contains(it) }
}
