package com.devpaul.pagocontrol.features.reports.ui.reports

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
internal fun ReportSectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge)
}
