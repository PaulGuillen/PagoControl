package com.devpaul.pagocontrol.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.devpaul.pagocontrol.platform.notifications.BackgroundMonitoringSettings
import com.devpaul.pagocontrol.R

@Composable
internal fun AutoStartSetupDialog(
    settings: BackgroundMonitoringSettings,
    enable: Boolean,
    onDismiss: () -> Unit,
    onConfirmed: () -> Unit,
) {
    var opened by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.monitoring_autostart_title)) },
        text = {
            Column {
                Text(stringResource(if (enable) R.string.monitoring_autostart_detail else R.string.monitoring_autostart_disable_detail))
                if (failed) Text(stringResource(R.string.monitoring_autostart_error))
            }
        },
        confirmButton = {
            Column {
                TextButton(onClick = {
                    val success = settings.openAutoStartSettings()
                    opened = opened || success
                    failed = !success
                }) { Text(stringResource(R.string.monitoring_autostart_open)) }
                if (opened) TextButton(onClick = onConfirmed) {
                    Text(stringResource(if (enable) R.string.monitoring_autostart_confirm else R.string.monitoring_autostart_confirm_disabled))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.monitoring_autostart_later)) }
        },
    )
}
