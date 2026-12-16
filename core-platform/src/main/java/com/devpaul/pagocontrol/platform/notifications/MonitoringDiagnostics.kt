package com.devpaul.pagocontrol.platform.notifications

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import timber.log.Timber

/** Call only with fixed status labels. No notification, transaction or account data. */
object MonitoringDiagnostics {
    fun event(operation: String, result: String) {
        Timber.tag("PaymentMonitoring").d("%s: %s", operation, result)
        AppAnalytics.outcome(operation, result)
    }
}
