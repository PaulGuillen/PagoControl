package com.devpaul.pagocontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.devpaul.pagocontrol.R
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.ui.model.MonitoringConfirmation

@Composable
fun MonitoringConfirmationDialog(
    confirmation: MonitoringConfirmation,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val windowSize = LocalWindowInfo.current.containerSize
    val maxHeight = (with(LocalDensity.current) { windowSize.height.toDp() } * 0.85f).coerceAtMost(540.dp)
    val backup = confirmation == MonitoringConfirmation.DisableBackup
    val battery = confirmation == MonitoringConfirmation.DisableBattery
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth().heightIn(max = maxHeight),
            shape = RoundedCornerShape(if (battery) 32.dp else 28.dp),
            color = if (battery) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier.padding(if (battery) 28.dp else 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (battery) 20.dp else 12.dp),
            ) {
                if (battery) Icon(
                    imageVector = Icons.Outlined.BatteryChargingFull,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                ) else Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                battery -> Icons.Outlined.BatteryChargingFull
                                backup -> Icons.Outlined.CloudUpload
                                else -> Icons.Outlined.Search
                            },
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(when {
                        battery -> R.string.monitoring_disable_battery_title
                        backup -> R.string.monitoring_disable_backup_title
                        else -> R.string.monitoring_confirm_reading
                    }),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Column(
                    modifier = Modifier.weight(weight = 1f, fill = false).heightIn(max = 180.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(when {
                            battery -> R.string.monitoring_disable_battery_detail
                            backup -> R.string.monitoring_disable_backup_detail
                            else -> R.string.monitoring_reading_detail
                        }),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = if (battery) TextAlign.Center else TextAlign.Start,
                    )
                }
                Button(
                    onClick = if (battery) onDismiss else onConfirm,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = if (battery) ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) else ButtonDefaults.buttonColors(),
                ) {
                    Text(stringResource(when {
                        battery -> R.string.monitoring_keep_battery
                        backup -> R.string.monitoring_disable_backup_confirm
                        else -> R.string.monitoring_confirm_accept
                    }), textAlign = TextAlign.Center)
                }
                TextButton(
                    onClick = if (battery) onConfirm else onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (battery) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Text(stringResource(when {
                        battery -> R.string.monitoring_disable_battery_confirm
                        backup -> R.string.monitoring_keep_backup
                        else -> R.string.monitoring_confirm_cancel
                    }), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Preview(name = "Desactivar batería")
@Preview(name = "Desactivar batería · letra grande", widthDp = 320, fontScale = 1.6f)
@Composable
private fun DisableBatteryDialogPreview() {
    PagoControlTheme {
        MonitoringConfirmationDialog(MonitoringConfirmation.DisableBattery, onConfirm = {}, onDismiss = {})
    }
}
