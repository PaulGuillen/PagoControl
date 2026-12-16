package com.devpaul.pagocontrol.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.devpaul.pagocontrol.features.home.domain.repository.BackupConsentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.PaymentSyncRepository
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.devpaul.pagocontrol.platform.notifications.BackgroundMonitoringSettings
import com.devpaul.pagocontrol.platform.notifications.notificationAccessSettingsIntent
import com.devpaul.pagocontrol.platform.notifications.requestPaymentListenerRebind
import com.devpaul.pagocontrol.R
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
    val backupEnabled by backupFlow.collectAsStateWithLifecycle(initialValue = uid != null)
    val syncState by sync.state.collectAsStateWithLifecycle()
    var saving by remember(uid) { mutableStateOf(false) }
    var failed by remember(uid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var message by rememberSaveable(uid) { mutableStateOf<Int?>(null) }
    var pendingPermission by rememberSaveable(uid) { mutableStateOf<String?>(null) }
    fun readingAllowed() = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
    var accessGranted by remember { mutableStateOf(readingAllowed()) }
    val batterySettings = remember(context) { BackgroundMonitoringSettings(context) }
    var batteryStatus by remember { mutableStateOf(batterySettings.status()) }
    var autoStartConfirmed by remember { mutableStateOf(batterySettings.autoStartConfirmed) }
    var autoStartChange by rememberSaveable { mutableStateOf<Boolean?>(null) }
    autoStartChange?.let { enable ->
        AutoStartSetupDialog(
            settings = batterySettings,
            enable = enable,
            onDismiss = { autoStartChange = null },
            onConfirmed = {
                batterySettings.autoStartConfirmed = enable
                batterySettings.autoStartPrompted = true
                autoStartConfirmed = enable
                autoStartChange = null
                if (readEnabled && readingAllowed()) requestPaymentListenerRebind(context)
            },
        )
    }
    var batterySettingsFailed by rememberSaveable { mutableStateOf(false) }
    var awaitingBackup by rememberSaveable(uid) { mutableStateOf(false) }
    val saveReading: (Boolean) -> Unit = { enabled ->
        if (uid != null && !saving) {
            saving = true
            failed = false
            scope.launch {
                try {
                    check(auth.session.value?.id == uid)
                    reading.setAccepted(uid, enabled)
                    message = if (enabled) R.string.monitoring_reading_enabled else R.string.monitoring_reading_paused
                    AppAnalytics.selection("transfer_tracking", enabled.toString())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    failed = true
                    message = null
                    AppAnalytics.error("save_movement_notifications", error)
                } finally {
                    saving = false
                }
            }
        }
    }
    val requestReadingAccess: () -> Unit = {
        if (readingAllowed()) {
            accessGranted = true
            pendingPermission = null
            saveReading(true)
        } else {
            pendingPermission = "reading"
            message = R.string.monitoring_reading_permission
            runCatching {
                context.startActivity(notificationAccessSettingsIntent(context))
            }.onFailure {
                pendingPermission = null
                failed = true
                AppAnalytics.error("open_notification_access_settings", it)
            }
        }
    }
    LifecycleResumeEffect(uid) {
        accessGranted = readingAllowed()
        batteryStatus = batterySettings.status()
        autoStartConfirmed = batterySettings.autoStartConfirmed
        if (accessGranted && readEnabled) requestPaymentListenerRebind(context)
        if (pendingPermission == "reading") {
            pendingPermission = null
            if (accessGranted) saveReading(true)
            else message = R.string.monitoring_reading_permission
        }
        onPauseOrDispose { }
    }
    LaunchedEffect(syncState, awaitingBackup, uid) {
        if (awaitingBackup && syncState.ownerId == uid && uid != null) {
            when {
                syncState.securityBlocked -> {
                    message = null
                    awaitingBackup = false
                }

                syncState.hasError -> {
                    message = R.string.monitoring_backup_failed
                }

                !syncState.isSyncing && syncState.initialDownloadComplete && syncState.pendingWrites == 0 -> {
                    message = R.string.monitoring_backup_enabled
                    awaitingBackup = false
                }
            }
        }
    }
    val changeBackup: (Boolean) -> Unit = { enabled ->
        if (uid != null && !saving) {
            saving = true
            failed = false
            message = null
            scope.launch {
                try {
                    check(auth.session.value?.id == uid)
                    backup.setBackupEnabled(uid, enabled)
                    AppAnalytics.selection("cloud_backup", enabled.toString())
                    awaitingBackup = enabled
                    message = if (enabled) R.string.monitoring_backup_checking else R.string.monitoring_backup_paused
                    if (enabled) sync.requestSync()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    failed = true
                    awaitingBackup = false
                    message = null
                    AppAnalytics.error("save_monitoring_preferences", error)
                } finally {
                    saving = false
                }
            }
        }
    }
    val changeNotifications: (Boolean) -> Unit = { enabled ->
        message = null
        failed = false
        if (!enabled) {
            pendingPermission = null
            saveReading(false)
        } else requestReadingAccess()
    }
    MonitoringPreferencesCard(
        reading = readEnabled && accessGranted,
        backup = backupEnabled,
        enabled = uid != null && !saving,
        failed = failed,
        securityBlocked = backupEnabled && syncState.securityBlocked,
        onReading = changeNotifications,
        onBackup = changeBackup,
        batteryExempt = batteryStatus.ignoringOptimizations,
        autoStartConfirmed = autoStartConfirmed,
        onAutoStartChange = if (batterySettings.supportsAutoStart) ({ autoStartChange = it }) else null,
        batteryRestricted = batteryStatus.backgroundRestricted,
        batterySettingsFailed = batterySettingsFailed,
        onBatteryChange = { enabled ->
            batterySettingsFailed = !batterySettings.changeExemption(enabled)
            batteryStatus = batterySettings.status()
        },
        onPermissions = if (!accessGranted) ({ changeNotifications(true) }) else null,
        message = (when {
            readEnabled && !accessGranted -> R.string.monitoring_reading_permission
            else -> message
        })?.let { stringResource(it) },
    )
}
