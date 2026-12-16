package com.devpaul.pagocontrol.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.repository.GmailMonitoringRepository
import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.PaymentNotificationRepository
import com.devpaul.pagocontrol.features.home.domain.validation.PaymentAmount
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.devpaul.pagocontrol.platform.notifications.MonitoringDiagnostics
import com.devpaul.pagocontrol.platform.notifications.hasNotificationAccess
import com.devpaul.pagocontrol.platform.notifications.requestPaymentListenerRebind
import com.devpaul.pagocontrol.session.AuthRepository
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PaymentNotificationListener : NotificationListenerService(), KoinComponent {
    private val repository: PaymentNotificationRepository by inject()
    private val consent: MonitoringConsentRepository by inject()
    private val gmail: GmailMonitoringRepository by inject()
    private val auth: AuthRepository by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private data class Event(val notification: StatusBarNotification, val owner: String?, val recovered: Boolean)
    private val events = Channel<Event>(256)

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            for (event in events) {
                try {
                    process(event)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    AppAnalytics.error("notification_capture", error)
                }
            }
        }
    }

    override fun onNotificationPosted(notification: StatusBarNotification) {
        enqueue(notification, recovered = false)
    }

    private fun enqueue(notification: StatusBarNotification, recovered: Boolean) {
        if (notification.packageName == packageName) return
        if (auth.session.value == null && !auth.isRestoringSession) return
        val flags = notification.notification.flags
        if (flags and Notification.FLAG_GROUP_SUMMARY != 0 || flags and Notification.FLAG_ONGOING_EVENT != 0) return
        MonitoringDiagnostics.event("notification_event", if (recovered) "active_snapshot" else "posted")
        if (events.trySend(Event(notification, auth.session.value?.id, recovered)).isFailure) {
            MonitoringDiagnostics.event("notification_event", "queue_full")
        }
    }

    private suspend fun process(event: Event) {
        if (!hasNotificationAccess(this)) return
        MonitoringDiagnostics.event("notification_session", if (auth.session.value == null) "restoring" else "available")
        val owner = NotificationSessionGate(auth).owner(event.owner)
        if (owner == null) {
            MonitoringDiagnostics.event("notification_session", "unavailable_or_changed")
            return
        }
        if (!consent.observe(owner).first()) {
            MonitoringDiagnostics.event("notification_capture", "consent_disabled")
            return
        }
        val since = consent.recoveryStart(owner)
        if (event.recovered && !NotificationRecoveryPolicy.canRecover(
                event.notification.postTime, System.currentTimeMillis(), since
            )) {
            MonitoringDiagnostics.event("notification_recovery", "outside_consent_or_age_window")
            return
        }
        val selected = if (event.notification.packageName == "com.google.android.gm") {
            gmail.observeGmailEnabled().first()
        } else event.notification.packageName in repository.observeSources().first()
        if (!selected || auth.session.value?.id != owner || !hasNotificationAccess(this)) return
        captureNotification(event.notification, owner, event.recovered)
    }

    private suspend fun captureNotification(notification: StatusBarNotification, owner: String, recovered: Boolean) {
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
                recovered = recovered,
            )
        )
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        MonitoringDiagnostics.event("notification_listener", "connected")
        // Query on the main thread, only after Android connects the listener.
        try {
            activeNotifications.orEmpty().sortedBy { it.postTime }.forEach { enqueue(it, recovered = true) }
        } catch (error: Exception) {
            AppAnalytics.error("notification_recovery", error)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        MonitoringDiagnostics.event("notification_listener", "disconnected")
        requestPaymentListenerRebind(this)
    }

    override fun onDestroy() {
        MonitoringDiagnostics.event("notification_listener", "destroyed")
        events.close()
        scope.cancel()
        super.onDestroy()
    }
}
