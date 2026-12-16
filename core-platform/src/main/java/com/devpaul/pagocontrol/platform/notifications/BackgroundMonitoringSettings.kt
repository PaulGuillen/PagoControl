package com.devpaul.pagocontrol.platform.notifications

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

data class BackgroundMonitoringStatus(
    val ignoringOptimizations: Boolean,
    val backgroundRestricted: Boolean,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val androidVersion: String,
    val apiLevel: Int,
) {
    val family: DeviceBatteryFamily get() = DeviceBatteryPolicy.family(manufacturer, brand)
}

class BackgroundMonitoringSettings(context: Context) {
    private val context = context.applicationContext
    private val preferences = this.context.getSharedPreferences("background_monitoring", Context.MODE_PRIVATE)

    fun status(): BackgroundMonitoringStatus = BackgroundMonitoringStatus(
        ignoringOptimizations = context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName),
        backgroundRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            context.getSystemService(ActivityManager::class.java).isBackgroundRestricted,
        manufacturer = Build.MANUFACTURER, brand = Build.BRAND, model = Build.MODEL,
        androidVersion = Build.VERSION.RELEASE, apiLevel = Build.VERSION.SDK_INT,
    )

    val attempted: Boolean get() = preferences.getBoolean("exemption_attempted", false)
    fun markExemptionAttempted() {
        preferences.edit().putBoolean("exemption_attempted", true).apply()
    }

    fun exemptionIntent(): Intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        .setData(Uri.parse("package:${context.packageName}"))

    val supportsAutoStart: Boolean get() = status().family == DeviceBatteryFamily.XIAOMI
    var autoStartPrompted: Boolean
        get() = preferences.getBoolean("autostart_prompted", false)
        set(value) { preferences.edit().putBoolean("autostart_prompted", value).apply() }

    /** User confirmation only: the OEM does not expose a public read API. */
    var autoStartConfirmed: Boolean
        get() = preferences.getBoolean("autostart_confirmed", false)
        set(value) {
            preferences.edit().putBoolean("autostart_confirmed", value).apply()
            if (value) requestPaymentListenerRebind(context)
        }

    fun openAutoStartSettings(): Boolean =
        (supportsAutoStart && open(Intent().setClassName(
            "com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity",
        ))) || openAppSettings()
    var dismissed: Boolean
        get() = preferences.getBoolean("advice_dismissed", false)
        set(value) { preferences.edit().putBoolean("advice_dismissed", value).apply() }

    fun requestExemption(): Boolean {
        if (status().ignoringOptimizations) return true
        // Persist before launching: declining, rotation or process death must not cause a loop.
        preferences.edit().putBoolean("exemption_attempted", true).apply()
        MonitoringDiagnostics.event("monitoring_battery", "exemption_requested")
        return open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            .setData(Uri.parse("package:${context.packageName}"))) || openBatterySettings()
    }

    fun openBatterySettings(): Boolean =
        open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) || openAppSettings()

    /** The switch reflects Android's state; only the system/user can actually change it. */
    fun changeExemption(enabled: Boolean): Boolean {
        // A manual decision must also suppress any later automatic request.
        preferences.edit().putBoolean("exemption_attempted", true).apply()
        return if (enabled) requestExemption() else openBatterySettings()
    }

    fun openAppSettings(): Boolean = open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        .setData(Uri.parse("package:${context.packageName}")))

    private fun open(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Exception) {
        MonitoringDiagnostics.event("monitoring_settings", "activity_unavailable")
        false
    }
}
