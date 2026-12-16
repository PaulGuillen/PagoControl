package com.devpaul.pagocontrol.platform.notifications

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics

fun hasNotificationAccess(context: Context): Boolean =
    context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

private var lastRebindAt: Long? = null

/** One bounded request per 30 seconds; no periodic work or private OEM components. */
@Synchronized
fun requestPaymentListenerRebind(context: Context) {
    if (!hasNotificationAccess(context)) return
    val now = SystemClock.elapsedRealtime()
    if (lastRebindAt?.let { now - it < 30_000 } == true) return
    try {
        val info = context.packageManager.queryIntentServices(
            Intent(NotificationListenerService.SERVICE_INTERFACE).setPackage(context.packageName), 0,
        ).firstOrNull()?.serviceInfo ?: return
        lastRebindAt = now
        NotificationListenerService.requestRebind(ComponentName(info.packageName, info.name))
        AppAnalytics.outcome("notification_listener", "rebind_requested")
    } catch (error: Exception) {
        AppAnalytics.error("notification_rebind", error)
    }
}
