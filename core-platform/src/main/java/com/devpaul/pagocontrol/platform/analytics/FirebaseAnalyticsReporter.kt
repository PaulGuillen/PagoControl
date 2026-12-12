package com.devpaul.pagocontrol.platform.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.CustomKeysAndValues
import timber.log.Timber

class FirebaseAnalyticsReporter(
    context: Context,
    private val enabled: Boolean,
    environment: String
) : AnalyticsReporter {
    private val analytics = FirebaseAnalytics.getInstance(context.applicationContext)
    private val crashlytics = FirebaseCrashlytics.getInstance()

    init {
        analytics.setAnalyticsCollectionEnabled(enabled)
        crashlytics.setCrashlyticsCollectionEnabled(enabled)
        if (enabled) {
            analytics.setUserProperty("app_environment", environment)
            crashlytics.setCustomKey("app_environment", environment)
        }
    }

    override fun setWalletContext(parameters: Map<String, String>) {
        if (!enabled) return
        parameters.forEach { (key, value) ->
            crashlytics.setCustomKey(key, value)
            if (key != "registered_wallets") analytics.setUserProperty(key, value)
        }
    }

    override fun logEvent(name: String, parameters: Map<String, String>) {
        if (!enabled) {
            Timber.tag("PagoAnalytics").d("event=%s, parameters=%s", name, parameters)
            return
        }
        val bundle = Bundle()
        parameters.forEach { (key, value) -> bundle.putString(key, value.take(100)) }
        analytics.logEvent(name, bundle)
        if (name == "auth_step") crashlytics.log("auth_step " + parameters.entries.joinToString(" ") { "${it.key}=${it.value}" })
        if (name == FirebaseAnalytics.Event.SCREEN_VIEW) crashlytics.setCustomKey(
            "screen_name",
            parameters["screen_name"].orEmpty()
        )
    }

    override fun recordError(operation: String, error: Throwable) {
        if (enabled) crashlytics.recordException(sanitizedAnalyticsError(operation, error))
    }

    override fun recordError(operation: String, error: Throwable, details: AppErrorDetails) {
        if (!enabled) return
        val keys = CustomKeysAndValues.Builder()
        details.parameters().forEach { (key, value) -> keys.putString(key, value) }
        keys.putString("error_summary", details.summary)
        keys.putString("recovery_action", details.recovery)
        crashlytics.recordException(sanitizedAnalyticsError(operation, error, details), keys.build())
    }
}

internal fun sanitizedAnalyticsError(
    operation: String,
    error: Throwable,
    details: AppErrorDetails? = null,
): Throwable =
    ReportedAppException(if (details == null) "${diagnosticIdentifier(operation)}: ${error.javaClass.simpleName}"
        else "${details.operation}/${details.context.stage} [${details.code}]: ${details.summary}").apply {
        stackTrace = error.stackTrace
    }

private class ReportedAppException(message: String) : RuntimeException(message)
