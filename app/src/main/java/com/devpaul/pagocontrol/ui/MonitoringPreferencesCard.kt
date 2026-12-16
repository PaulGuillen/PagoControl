package com.devpaul.pagocontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.devpaul.pagocontrol.R
import com.devpaul.pagocontrol.ui.model.MonitoringConfirmation

@Composable
fun MonitoringPreferencesCard(
    reading: Boolean,
    backup: Boolean,
    enabled: Boolean,
    failed: Boolean,
    securityBlocked: Boolean,
    onReading: (Boolean) -> Unit,
    onBackup: (Boolean) -> Unit,
    message: String? = null,
    onPermissions: (() -> Unit)? = null,
    batteryExempt: Boolean = false,
    batteryRestricted: Boolean = false,
    batterySettingsFailed: Boolean = false,
    onBatteryChange: ((Boolean) -> Unit)? = null,
    autoStartConfirmed: Boolean = false,
    onAutoStartChange: ((Boolean) -> Unit)? = null,
) {
    var confirmation by rememberSaveable { mutableStateOf<MonitoringConfirmation?>(null) }
    confirmation?.let { pending ->
        MonitoringConfirmationDialog(
            confirmation = pending,
            onDismiss = { confirmation = null },
            onConfirm = {
                confirmation = null
                if (enabled) {
                    when (pending) {
                        MonitoringConfirmation.DisableBackup -> onBackup(false)
                        MonitoringConfirmation.DisableBattery -> onBatteryChange?.invoke(false)
                        MonitoringConfirmation.Reading -> onReading(true)
                    }
                }
            },
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            text = stringResource(R.string.monitoring_preferences_section),
            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                MonitoringPreferenceRow(
                    icon = Icons.Outlined.Search,
                    title = stringResource(R.string.monitoring_reading_title),
                    description = stringResource(R.string.monitoring_reading_summary),
                    checked = reading,
                    enabled = enabled,
                    onChange = {
                        if (it) confirmation = MonitoringConfirmation.Reading else onReading(
                            false
                        )
                    },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 84.dp, end = 20.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
                MonitoringPreferenceRow(
                    icon = Icons.Outlined.CloudUpload,
                    title = stringResource(R.string.monitoring_backup_title),
                    description = stringResource(R.string.monitoring_backup_summary),
                    checked = backup,
                    enabled = enabled,
                    onChange = {
                        if (it) onBackup(true) else confirmation = MonitoringConfirmation.DisableBackup
                    },
                )
                if (onBatteryChange != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 84.dp, end = 20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                    MonitoringPreferenceRow(
                        icon = Icons.Outlined.BatteryChargingFull,
                        title = stringResource(R.string.monitoring_battery_switch_title),
                        description = stringResource(when {
                            batteryRestricted -> R.string.monitoring_battery_switch_restricted
                            batteryExempt -> R.string.monitoring_battery_switch_enabled
                            else -> R.string.monitoring_battery_switch_summary
                        }),
                        checked = batteryExempt,
                        descriptionMaxLines = 2,
                        enabled = enabled,
                        onChange = {
                            if (it) onBatteryChange(true) else confirmation = MonitoringConfirmation.DisableBattery
                        },
                    )
                    if (batterySettingsFailed) Text(
                        text = stringResource(R.string.monitoring_battery_switch_error),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (onAutoStartChange != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 84.dp, end = 20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                    MonitoringPreferenceRow(
                        icon = Icons.Outlined.RestartAlt,
                        title = stringResource(R.string.monitoring_autostart_title),
                        description = stringResource(if (autoStartConfirmed) R.string.monitoring_autostart_enabled else R.string.monitoring_autostart_summary),
                        checked = autoStartConfirmed,
                        enabled = enabled,
                        descriptionMaxLines = 2,
                        onChange = onAutoStartChange,
                    )
                }
                if (message != null) Text(
                    text = message,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (securityBlocked) Text(
                    text = stringResource(R.string.monitoring_backup_blocked),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                if (onPermissions != null) TextButton(
                    enabled = enabled,
                    modifier = Modifier.padding(horizontal = 8.dp),
                    onClick = {
                        if (reading) onPermissions() else confirmation = MonitoringConfirmation.Reading
                    },
                ) {
                    Text(stringResource(R.string.monitoring_complete_permissions))
                }
                if (failed) Text(
                    text = stringResource(R.string.monitoring_preferences_error),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun MonitoringPreferenceRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
    descriptionMaxLines: Int = Int.MAX_VALUE,
) {
    Surface(
        onClick = { onChange(!checked) },
        enabled = enabled,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.20f),
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    maxLines = descriptionMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onChange,
                modifier = Modifier.semantics { contentDescription = title },
            )
        }
    }
}
