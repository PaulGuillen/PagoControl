package com.devpaul.pagocontrol.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.devpaul.pagocontrol.platform.notifications.BackgroundMonitoringSettings
import com.devpaul.pagocontrol.ui.AutoStartSetupDialog

@Composable
internal fun FirstAutoStartRequest(ready: Boolean) {
    val context = LocalContext.current
    val settings = remember(context) { BackgroundMonitoringSettings(context) }
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(ready) {
        if (ready && settings.supportsAutoStart && !settings.autoStartPrompted) {
            visible = true
        }
    }
    if (visible) AutoStartSetupDialog(
        settings = settings,
        enable = true,
        onDismiss = {
            settings.autoStartPrompted = true
            visible = false
        },
        onConfirmed = {
            settings.autoStartConfirmed = true
            settings.autoStartPrompted = true
            visible = false
        },
    )
}
