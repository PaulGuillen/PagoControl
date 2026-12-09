package com.devpaul.pagocontrol.platform.notifications

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService

/** Open this app's listener permission page, falling back to the system list when unavailable. */
fun notificationAccessSettingsIntent(context: Context): Intent {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }
    val services = context.packageManager.queryIntentServices(
        Intent(NotificationListenerService.SERVICE_INTERFACE).setPackage(context.packageName), 0,
    )
    val service = services.firstOrNull()?.serviceInfo
    if (service != null) {
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(service.packageName, service.name).flattenToString(),
        )
        if (detail.resolveActivity(context.packageManager) != null) return detail
    }
    return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
}
