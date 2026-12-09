package com.devpaul.pagocontrol.ui

import android.content.Context
import androidx.core.content.edit
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.devpaul.pagocontrol.BuildConfig
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class PlayUpdateController(context: Context) {
    private val manager = AppUpdateManagerFactory.create(context.applicationContext)
    private val preferences = context.getSharedPreferences("play_update_requirement", Context.MODE_PRIVATE)
    private val requirement = UpdateRequirement(BuildConfig.VERSION_CODE, preferences.getInt("version", 0))
    private val mutableState = MutableStateFlow<UpdateState>(
        if (requirement.required) UpdateState.Required else UpdateState.Loading,
    )
    val state = mutableState.asStateFlow()
    private var checking = false
    private var opening = false

    suspend fun check() {
        if (checking) return
        checking = true
        try {
            val info = withTimeout(10_000) { manager.appUpdateInfo.await() }
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
            ) {
                requirement.observe(info.availableVersionCode())
            }
            preferences.edit { putInt("version", requirement.requiredVersion) }
            publish()
        } catch (error: TimeoutCancellationException) {
            publish()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppAnalytics.error("check_play_update", error)
            publish()
        } finally {
            checking = false
        }
    }

    suspend fun openUpdate(
        activity: ComponentActivity,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ) {
        if (opening) return
        opening = true
        try {
            // Play requires a fresh AppUpdateInfo for every attempt.
            val info = withTimeout(10_000) { manager.appUpdateInfo.await() }
            val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
            if (available) {
                requirement.observe(info.availableVersionCode())
                preferences.edit { putInt("version", requirement.requiredVersion) }
                publish()
            }
            if (!available || !info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) ||
                !manager.startUpdateFlowForResult(
                    info, launcher, AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build(),
                )
            ) openPlayStore(activity)
        } catch (error: TimeoutCancellationException) {
            openPlayStore(activity)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppAnalytics.error("start_play_update", error)
            openPlayStore(activity)
        } finally {
            opening = false
        }
    }

    private fun publish() {
        mutableState.value = if (requirement.required) UpdateState.Required else UpdateState.NotRequired
    }
}
