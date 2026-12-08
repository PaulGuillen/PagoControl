package com.devpaul.pagocontrol.notifications

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.repository.PaymentNotificationRepository
import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.GmailMonitoringRepository
import com.devpaul.pagocontrol.session.AuthRepository
import com.devpaul.pagocontrol.features.home.domain.validation.PaymentAmount
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PaymentNotificationListener : NotificationListenerService(), KoinComponent {
    private val repository: PaymentNotificationRepository by inject()
    private val consent: MonitoringConsentRepository by inject()
    private val gmail: GmailMonitoringRepository by inject()
    private val auth: AuthRepository by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(notification: StatusBarNotification) {
        if (notification.packageName == packageName) return
        val owner = auth.session.value?.id ?: return
        scope.launch {
            try {
                if (!consent.observe(owner).first()) return@launch
                val selected = if (notification.packageName == "com.google.android.gm") gmail.observeGmailEnabled().first()
                    else notification.packageName in repository.observeSources().first()
                if (!selected || auth.session.value?.id != owner) return@launch
                captureNotification(notification, owner)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppAnalytics.error("notification_capture", error)
                Log.e("PaymentNotifications", "No se pudo guardar la notificación local")
            }
        }
    }

    private suspend fun captureNotification(notification: StatusBarNotification, owner: String) {
        val payload = notification.notification
        if (payload.flags and Notification.FLAG_GROUP_SUMMARY != 0 || payload.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        val extras = payload.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().take(200)
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty().ifBlank {
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n").orEmpty()
        }.take(1000)
        if (title.isBlank() && text.isBlank()) return
        val source = runCatching {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(
                    notification.packageName,
                    0
                )
            ).toString()
        }.getOrDefault(notification.packageName)
        val identity = "${notification.key}|${notification.postTime}"
        val id = MessageDigest.getInstance("SHA-256").digest(identity.toByteArray())
            .joinToString("") { "%02x".format(it) }
        repository.capture(
            PaymentNotification(
                id = id, packageName = notification.packageName, source = source,
                title = title, text = text, postedAt = notification.postTime,
                suggestedAmountCents = PaymentAmount.suggest("$title $text"),
                capturedOwnerId = owner,
            )
        )
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        AppAnalytics.outcome("notification_listener", "connected")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        AppAnalytics.outcome("notification_listener", "disconnected")
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
