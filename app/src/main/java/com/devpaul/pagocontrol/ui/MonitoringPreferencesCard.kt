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
) {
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
                description = stringResource(R.string.monitoring_reading_detail),
                checked = reading,
                enabled = enabled,
                onChange = onReading,
            )
            HorizontalDivider()
            MonitoringPreferenceRow(
                title = stringResource(R.string.monitoring_backup_title),
                description = stringResource(R.string.monitoring_backup_detail),
                checked = backup,
                enabled = enabled,
                onChange = onBackup,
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
