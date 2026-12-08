package com.devpaul.pagocontrol.notifications

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.devpaul.pagocontrol.domain.StartupPreferences
import java.io.IOException
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

/** Ask once after Splash, when the next destination is resumed; Profile handles later retries. */
@Composable
internal fun FirstNotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preferences: StartupPreferences = koinInject()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        AppAnalytics.outcome("notification_permission", if (granted) "granted" else "denied")
    }
    LaunchedEffect(preferences, lifecycle) {
        try {
            if (preferences.notificationPermissionRequested.first()) return@LaunchedEffect
            val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) lifecycle.withResumed {
                AppAnalytics.click("request_notification_permission")
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            preferences.markNotificationPermissionRequested()
        } catch (error: IOException) {
            AppAnalytics.error("notification_permission_preferences", error)
            // Leave the request pending if local preferences are temporarily unavailable.
        }
    }
}
