package com.devpaul.pagocontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import com.devpaul.pagocontrol.ui.model.MonitoringConfirmation
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devpaul.pagocontrol.R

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
) {
    var confirmation by rememberSaveable { mutableStateOf<MonitoringConfirmation?>(null) }
    confirmation?.let { pending ->
        MonitoringConfirmationDialog(
            confirmation = pending,
            onDismiss = { confirmation = null },
            onConfirm = {
                confirmation = null
                if (enabled) {
                    if (pending == MonitoringConfirmation.Backup) onBackup(true) else onReading(true)
                }
            },
        )
    }
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.monitoring_preferences_title),
                style = MaterialTheme.typography.titleMedium
            )
            MonitoringPreferenceRow(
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
            HorizontalDivider()
            MonitoringPreferenceRow(
                title = stringResource(R.string.monitoring_backup_title),
                description = stringResource(R.string.monitoring_backup_summary),
                checked = backup,
                enabled = enabled,
                onChange = {
                    if (it) confirmation = MonitoringConfirmation.Backup else onBackup(
                        false
                    )
                },
            )
            if (message != null) Text(
                text = message,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (securityBlocked) Text(
                text = stringResource(R.string.monitoring_backup_blocked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            if (failed) Text(
                text = stringResource(R.string.monitoring_preferences_error),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun MonitoringPreferenceRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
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
