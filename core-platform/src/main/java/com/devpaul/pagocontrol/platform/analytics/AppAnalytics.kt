package com.devpaul.pagocontrol.platform.analytics

import java.util.concurrent.CancellationException
import java.lang.ref.WeakReference
import kotlinx.coroutines.TimeoutCancellationException

interface AnalyticsReporter {
    fun setWalletContext(parameters: Map<String, String>) = Unit

    fun logEvent(name: String, parameters: Map<String, String>)

    fun recordError(operation: String, error: Throwable)

    fun recordError(operation: String, error: Throwable, details: AppErrorDetails) =
        recordError(operation, error)
}

object AppAnalytics {
    @Volatile
    private var reporter: AnalyticsReporter? = null

    @Volatile
    private var currentScreen = "app_start"

    private val reportedExceptions = ArrayDeque<WeakReference<Throwable>>()

    fun initialize(reporter: AnalyticsReporter) {
        this.reporter = reporter
        synchronized(reportedExceptions) { reportedExceptions.clear() }
    }

    fun screenView(screen: String) {
        currentScreen = screen
        send("screen_view", mapOf("screen_name" to screen, "screen_class" to screen))
    }

    fun click(action: String) {
        send("ui_click", mapOf("action" to action))
    }

    fun selection(control: String, option: String) {
        send("ui_selection", mapOf("control" to control, "option" to option))
    }

    fun outcome(operation: String, result: String) {
        send("operation_result", mapOf("operation" to operation, "result" to result))
    }

    fun walletSources(packages: List<String> = emptyList(), state: WalletContextState = WalletContextState.LOADED) {
        try {
            reporter?.setWalletContext(walletDiagnosticParameters(packages, state))
        } catch (_: Exception) {
            // Diagnostics must not interrupt monitoring or authentication.
        }
    }

    fun authStep(context: ErrorContext, result: String) {
        val details = describeAppError("auth_flow", null, "unknown", currentScreen, context)
        send("auth_step", details.parameters().filterKeys {
            it in setOf("stage", "flow_id", "auth_provider", "profile_state", "elapsed_ms")
        } + ("result" to result.takeIf { it in setOf("started", "success", "cancelled") }.orEmpty()))
    }

    fun componentView(component: String) {
        send("component_view", mapOf("component" to component))
    }

    fun error(
        operation: String,
        error: Throwable? = null,
        code: String = "unknown",
        context: ErrorContext = ErrorContext(),
    ) {
        if (reporter == null) return
        val chain = error?.let(::errorChain).orEmpty()
        if (chain.any { it is CancellationException && it !is TimeoutCancellationException }) return
        // Deduplicate propagation without retaining private exception contents.
        if (error != null && context.retryScheduled != true && synchronized(reportedExceptions) {
            reportedExceptions.removeAll { it.get() == null }
            val duplicate = reportedExceptions.any { reference -> chain.any { it === reference.get() } }
            if (!duplicate) {
                chain.forEach { reportedExceptions.addLast(WeakReference(it)) }
                while (reportedExceptions.size > 128) reportedExceptions.removeFirst()
            }
            duplicate
        }) return
        val details = describeAppError(operation, error, code, currentScreen, context)
        send("app_error", details.parameters())
        // Keep intermediate retries in Analytics; report only the terminal non-fatal.
        if (error != null && details.category != "validation" &&
            details.code !in setOf("invalid_credentials", "user_disabled", "attempt_limit_reached") && context.retryScheduled != true
        ) {
            try {
                reporter?.recordError(details.operation, error, details)
            } catch (_: Exception) {
                return
            }
        }
    }

    private fun send(name: String, parameters: Map<String, String>) {
        try {
            reporter?.logEvent(name, mapOf("screen_name" to currentScreen) + parameters)
        } catch (_: Exception) {
            return
        }
    }
}

fun trackedClick(action: String, onClick: () -> Unit): () -> Unit = {
    AppAnalytics.click(action)
    onClick()
}
