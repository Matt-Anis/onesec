package com.mattanis.onesec.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

data class PermissionStatus(
    val accessibilityEnabled: Boolean,
    val overlayGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean,
) {
    val allCorePermissionsGranted: Boolean
        get() = accessibilityEnabled && overlayGranted
}

object PermissionStatusProvider {

    fun check(context: Context): PermissionStatus = PermissionStatus(
        accessibilityEnabled = isAccessibilityServiceEnabled(context),
        overlayGranted = Settings.canDrawOverlays(context),
        ignoringBatteryOptimizations = isIgnoringBatteryOptimizations(context),
    )

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false

        val expectedComponent = ComponentName(context, OneSecAccessibilityService::class.java)
        val flattenedFull = expectedComponent.flattenToString()
        val flattenedShort = expectedComponent.flattenToShortString()

        return enabledServices
            .split(':')
            .any { entry ->
                entry.equals(flattenedFull, ignoreCase = true) ||
                    entry.equals(flattenedShort, ignoreCase = true)
            }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun overlaySettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun batteryOptimizationSettingsIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}
