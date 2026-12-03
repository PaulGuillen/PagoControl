package com.devpaul.pagocontrol.notifications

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

/** Ask once on the first authenticated visit to Home; Profile handles later retries. */
@Composable
internal fun FirstNotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preferences: StartupPreferences = koinInject()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(preferences, lifecycle) {
        try {
            if (preferences.notificationPermissionRequested.first()) return@LaunchedEffect
            val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            // Persist before launching so rejection, recreation and later logins never repeat the prompt.
            preferences.markNotificationPermissionRequested()
            if (!granted) lifecycle.withResumed {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } catch (_: IOException) {
            // Leave the request pending if local preferences are temporarily unavailable.
        }
    }
}
