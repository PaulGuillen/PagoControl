package com.devpaul.pagocontrol.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.devpaul.pagocontrol.platform.notifications.BackgroundMonitoringSettings
import com.devpaul.pagocontrol.platform.notifications.DeviceBatteryPolicy

/** Onboarding only: battery setup does not require signing in or enabling notification reading. */
@Composable
internal fun FirstBatteryOptimizationRequest(notificationPermissionFinished: Boolean) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val settings = remember(context) { BackgroundMonitoringSettings(context) }
    LaunchedEffect(notificationPermissionFinished, lifecycle) {
        if (!notificationPermissionFinished) return@LaunchedEffect
        lifecycle.withResumed {
            if (DeviceBatteryPolicy.shouldRequest(
                    notificationPermissionFinished = notificationPermissionFinished,
                    ignoring = settings.status().ignoringOptimizations, attempted = settings.attempted,
                )) settings.requestExemption()
        }
    }
}
