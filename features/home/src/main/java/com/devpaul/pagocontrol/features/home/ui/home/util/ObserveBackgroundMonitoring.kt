package com.devpaul.pagocontrol.features.home.ui.home.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.devpaul.pagocontrol.platform.notifications.BackgroundMonitoringSettings
import com.devpaul.pagocontrol.platform.notifications.MonitoringDiagnostics
import com.devpaul.pagocontrol.platform.notifications.requestPaymentListenerRebind

/** Keep lifecycle diagnostics and reconnection without displaying a card on Home. */
@Composable
fun ObserveBackgroundMonitoring(access: Boolean, consent: Boolean) {
    if (LocalInspectionMode.current) return
    val context = LocalContext.current
    LifecycleResumeEffect(access, consent) {
        val status = BackgroundMonitoringSettings(context).status()
        MonitoringDiagnostics.event("monitoring_battery", when {
            status.backgroundRestricted -> "background_restricted"
            !status.ignoringOptimizations -> "optimized"
            else -> "standard_exemption_enabled"
        })
        if (access && consent) requestPaymentListenerRebind(context)
        onPauseOrDispose { }
    }
}
