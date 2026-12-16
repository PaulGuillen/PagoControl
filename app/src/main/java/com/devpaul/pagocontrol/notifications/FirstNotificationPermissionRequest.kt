package com.devpaul.pagocontrol.notifications

import android.content.pm.PackageManager
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.devpaul.pagocontrol.domain.StartupPreferences
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import java.io.IOException
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

/** Initial onboarding permissions: notifications first, battery second. Profile handles later changes. */
@Composable
internal fun FirstNotificationPermissionRequest() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preferences: StartupPreferences = koinInject()
    var requesting by rememberSaveable { mutableStateOf(false) }
    var finished by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        AppAnalytics.outcome("notification_permission", if (granted) "granted" else "denied")
        requesting = false
        finished = true
    }
    LaunchedEffect(preferences, lifecycle) {
        try {
            if (requesting) return@LaunchedEffect
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || preferences.notificationPermissionRequested.first()) {
                finished = true
                return@LaunchedEffect
            }
            val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) lifecycle.withResumed {
                AppAnalytics.click("request_notification_permission")
                requesting = true
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else finished = true
            preferences.markNotificationPermissionRequested()
        } catch (error: IOException) {
            AppAnalytics.error("notification_permission_preferences", error)
            // Leave the request pending if local preferences are temporarily unavailable.
        }
    }
    var batteryFinished by rememberSaveable { mutableStateOf(false) }
    FirstBatteryOptimizationRequest(notificationPermissionFinished = finished && !requesting) {
        batteryFinished = true
    }
    FirstAutoStartRequest(ready = batteryFinished)
}
