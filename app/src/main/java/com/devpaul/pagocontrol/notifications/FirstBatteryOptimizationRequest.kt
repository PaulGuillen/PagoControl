package com.devpaul.pagocontrol.notifications

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.devpaul.pagocontrol.platform.notifications.BackgroundMonitoringSettings
import com.devpaul.pagocontrol.platform.notifications.DeviceBatteryPolicy

/** Onboarding only: battery setup does not require signing in or enabling notification reading. */
@Composable
internal fun FirstBatteryOptimizationRequest(notificationPermissionFinished: Boolean, onFinished: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val settings = remember(context) { BackgroundMonitoringSettings(context) }
    val finish by rememberUpdatedState(onFinished)
    var awaitingResult by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        awaitingResult = false
        finish()
    }
    LaunchedEffect(notificationPermissionFinished, lifecycle) {
        if (!notificationPermissionFinished || awaitingResult) return@LaunchedEffect
        lifecycle.withResumed {
            if (DeviceBatteryPolicy.shouldRequest(
                    notificationPermissionFinished = notificationPermissionFinished,
                    ignoring = settings.status().ignoringOptimizations, attempted = settings.attempted,
                )) {
                settings.markExemptionAttempted()
                awaitingResult = true
                try {
                    launcher.launch(settings.exemptionIntent())
                } catch (_: Exception) {
                    awaitingResult = false
                    finish()
                }
            } else finish()
        }
    }
}
