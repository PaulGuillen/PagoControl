package com.devpaul.pagocontrol.platform.analytics

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppErrorDetailsTest {
    private val reporter = RecordingReporter()

    @Before fun prepare() {
        AppAnalytics.initialize(reporter)
        AppAnalytics.screenView("home")
        reporter.events.clear()
    }

    @Test fun nestedNetworkFailureKeepsRootTypeWithoutPrivateMessages() {
        val root = UnknownHostException("private.example.com/account/token")
        val failure = IllegalStateException("private@example.com", root)
        AppAnalytics.error("payment_sync", failure, context = ErrorContext("download_payments", 1, false))

        val details = reporter.reports.single()
        assertEquals("network_unreachable", details.code)
        assertEquals("network", details.category)
        assertEquals("transient", details.retryability)
        assertEquals("UnknownHostException", details.rootCauseType)
        assertEquals("IllegalStateException", details.errorType)
        assertEquals("download_payments", details.context.stage)
        assertFalse(details.toString().contains("private"))
        assertFalse(reporter.events.single().values.any { "token" in it })
    }

    @Test fun permissionDiagnosisDoesNotPretendToKnowWhichFirebaseSettingFailed() {
        AppAnalytics.error("payment_sync", IllegalStateException("secret"), "permission_denied",
            ErrorContext("upload_payments", 1, false))
        val details = reporter.reports.single()
        assertEquals("permission", details.category)
        assertEquals("requires_action", details.retryability)
        assertTrue(details.recovery.contains("reglas"))
        assertTrue(details.recovery.contains("no identifica"))
    }

    @Test fun genericIoFailureIsNotMisclassifiedAsNoInternet() {
        AppAnalytics.error("profile_notifications", IOException("/private/data/preferences"))
        assertEquals("io_failure", reporter.reports.single().code)
        assertEquals("unknown", reporter.reports.single().retryability)
    }

    @Test fun socketTimeoutIsDistinctFromGenericIo() {
        AppAnalytics.error("payment_sync", SocketTimeoutException("secret"))
        assertEquals("timeout", reporter.reports.single().code)
    }

    @Test fun coroutineTimeoutIsReportedButOrdinaryAndWrappedCancellationAreIgnored() = runTest {
        val timeout = try {
            withTimeout(10) { awaitCancellation() }
        } catch (error: TimeoutCancellationException) {
            error
        }
        AppAnalytics.error("payment_sync", timeout)
        assertEquals("timeout", reporter.reports.single().code)
        AppAnalytics.error("payment_sync", CancellationException())
        AppAnalytics.error("payment_sync", IllegalStateException("cancelled", CancellationException()))
        assertEquals(1, reporter.reports.size)
        assertEquals(1, reporter.events.size)
    }

    @Test fun intermediateRetriesAreEventsAndTerminalFailureHasOneNonFatal() {
        val failure = SocketTimeoutException("secret")
        AppAnalytics.error("payment_sync", failure, context = ErrorContext("upload_payments", 1, true))
        AppAnalytics.error("payment_sync", failure, context = ErrorContext("upload_payments", 2, true))
        assertTrue(reporter.reports.isEmpty())
        AppAnalytics.error("payment_sync", failure, context = ErrorContext("upload_payments", 3, false))
        assertEquals(3, reporter.events.size)
        assertEquals(1, reporter.reports.size)
        assertEquals("3", reporter.events.last()["attempt"])
        assertEquals("false", reporter.events.last()["retry_scheduled"])
    }

    @Test fun sameExceptionPropagatedAcrossLayersIsNotReportedTwice() {
        val failure = IOException("secret")
        AppAnalytics.error("notification_capture", failure)
        AppAnalytics.error("home_save", IllegalStateException("wrapper", failure))
        assertEquals(1, reporter.events.size)
        assertEquals(1, reporter.reports.size)
    }

    @Test fun independentOccurrencesWithTheSameTypeAreNotLost() {
        repeat(2) { AppAnalytics.error("notification_capture", IOException("secret")) }
        assertEquals(2, reporter.events.size)
        assertEquals(2, reporter.reports.size)
    }

    @Test fun validationAndRejectedCredentialsAreEventsWithoutNonFatalNoise() {
        AppAnalytics.error("login", IllegalArgumentException("private@example.com"), "invalid_email")
        AppAnalytics.error("login", IllegalStateException("password"), "invalid_credentials")
        assertEquals(2, reporter.events.size)
        assertTrue(reporter.reports.isEmpty())
    }

    @Test fun malformedDiagnosticIdentifiersAndUnknownCodesCannotLeakPrivateText() {
        AppAnalytics.error("private@example.com", IllegalStateException("secret"), "account/token",
            ErrorContext("/private/path", -1))
        val details = reporter.reports.single()
        assertEquals("redacted", details.operation)
        assertEquals("redacted", details.context.stage)
        assertNull(details.context.attempt)
        assertEquals("state_conflict", details.code)
        assertFalse(details.toString().contains("private"))
        assertFalse(details.toString().contains("token"))
    }

    @Test fun exceptionCauseCyclesAreBounded() {
        val first = IOException("secret")
        val second = IllegalStateException("secret", first)
        first.initCause(second)
        assertEquals(2, errorChain(first).size)
        AppAnalytics.error("payment_sync", first)
        assertEquals(1, reporter.reports.size)
    }

    @Test fun productionReportHasReadableStableTextAndNoOriginalExceptionGraph() {
        val original = IllegalStateException("private@example.com", UnknownHostException("private.host"))
        original.addSuppressed(IOException("secret"))
        val details = describeAppError("payment_sync", original, "unknown", "home",
            ErrorContext("download_payments", 3, false))
        val sanitized = sanitizedAnalyticsError("payment_sync", original, details)
        assertTrue(sanitized.message.orEmpty().contains("payment_sync/download_payments [network_unreachable]"))
        assertFalse(sanitized.toString().contains("private"))
        assertNull(sanitized.cause)
        assertTrue(sanitized.suppressed.isEmpty())
        assertEquals(original.stackTrace.toList(), sanitized.stackTrace.toList())
        assertNotNull(details.recovery)
    }

    @Test fun authDiagnosticsRejectPrivateValuesAndKeepSafeCorrelation() {
        val safe = describeAppError("google_login", null, "timeout", "login", ErrorContext(
            stage = "create_user_profile", flowId = "a".repeat(32), provider = "google",
            profileState = "missing", elapsedMs = 15000,
        )).parameters()
        assertEquals("a".repeat(32), safe["flow_id"])
        assertEquals("missing", safe["profile_state"])
        assertEquals("15000", safe["elapsed_ms"])
        val unsafe = describeAppError("google_login", null, "unknown", "login", ErrorContext(
            flowId = "private@example.com", provider = "secret", profileState = "account", elapsedMs = -1,
        )).parameters()
        assertFalse(unsafe.containsKey("flow_id"))
        assertFalse(unsafe.containsKey("auth_provider"))
        assertFalse(unsafe.containsKey("profile_state"))
        assertFalse(unsafe.containsKey("elapsed_ms"))
    }

    private class RecordingReporter : AnalyticsReporter {
        val events = mutableListOf<Map<String, String>>()
        val reports = mutableListOf<AppErrorDetails>()
        override fun logEvent(name: String, parameters: Map<String, String>) { events += parameters }
        override fun recordError(operation: String, error: Throwable) = Unit
        override fun recordError(operation: String, error: Throwable, details: AppErrorDetails) { reports += details }
    }
}
