package com.devpaul.pagocontrol.features.auth.data.datasource.remote

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.devpaul.pagocontrol.platform.analytics.ErrorContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import java.util.UUID

/** One random identifier per attempt; contains no account or credential data. */
internal class AuthFlowTrace(private val provider: String) {
    private val id = UUID.randomUUID().toString().replace("-", "")
    private val started = System.nanoTime()
    var profileState = "unknown"

    private fun context(stage: String) = ErrorContext(
        stage = stage, flowId = id, provider = provider, profileState = profileState,
        elapsedMs = (System.nanoTime() - started) / 1_000_000,
    )

    suspend fun <T> step(stage: String, profile: Boolean = false, block: suspend () -> T): T {
        AppAnalytics.authStep(context(stage), "started")
        try {
            val value = block()
            AppAnalytics.authStep(context(stage), "success")
            return value
        } catch (error: Exception) {
            if (error is AuthFlowException) throw error
            if (error is CancellationException && error !is TimeoutCancellationException) {
                AppAnalytics.authStep(context(stage), "cancelled")
                throw error
            }
            throw if (profile) ProfileSetupException(error, context(stage))
                else AuthFlowException(error, context(stage))
        }
    }
}
