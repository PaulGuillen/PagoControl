package com.devpaul.pagocontrol.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.BackupConsentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.PaymentSyncRepository
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.devpaul.pagocontrol.session.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun MonitoringPreferencesRoute() {
    val auth = koinInject<AuthRepository>()
    val reading = koinInject<MonitoringConsentRepository>()
    val backup = koinInject<BackupConsentRepository>()
    val sync = koinInject<PaymentSyncRepository>()
    val session by auth.session.collectAsStateWithLifecycle()
    val uid = session?.id
    val readingFlow = remember(uid, reading) { uid?.let(reading::observe) ?: flowOf(false) }
    val backupFlow = remember(uid, backup) { uid?.let(backup::observeBackup) ?: flowOf(false) }
    val readEnabled by readingFlow.collectAsStateWithLifecycle(initialValue = false)
    val backupEnabled by backupFlow.collectAsStateWithLifecycle(initialValue = false)
    val syncState by sync.state.collectAsStateWithLifecycle()
    var saving by remember(uid) { mutableStateOf(false) }
    var failed by remember(uid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val change: (Boolean, Boolean) -> Unit = { isBackup, enabled ->
        if (uid != null && !saving) {
            saving = true
            failed = false
            scope.launch {
                try {
                    check(auth.session.value?.id == uid)
                    if (isBackup) backup.setBackupEnabled(uid, enabled)
                    else reading.setAccepted(uid, enabled)
                    AppAnalytics.selection(
                        if (isBackup) "cloud_backup" else "notification_reading",
                        enabled.toString()
                    )
                    if (!isBackup && enabled && context.packageName !in NotificationManagerCompat.getEnabledListenerPackages(
                            context
                        )
                    ) {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    failed = true
                    AppAnalytics.error("save_monitoring_preferences", error)
                } finally {
                    saving = false
                }
            }
        }
    }
    MonitoringPreferencesCard(
        reading = readEnabled,
        backup = backupEnabled,
        enabled = uid != null && !saving,
        failed = failed,
        securityBlocked = backupEnabled && syncState.securityBlocked,
        onReading = { change(false, it) },
        onBackup = { change(true, it) },
    )
}
