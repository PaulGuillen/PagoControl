package com.devpaul.pagocontrol.features.auth.data.datasource.remote

import com.devpaul.pagocontrol.platform.analytics.AnalyticsReporter
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AuthFlowTraceTest {
    private val events = mutableListOf<Map<String, String>>()
    @Before fun prepare() {
        AppAnalytics.initialize(object : AnalyticsReporter {
            override fun logEvent(name: String, parameters: Map<String, String>) {
                if (name == "auth_step") events += parameters
            }
            override fun recordError(operation: String, error: Throwable) = Unit
        })
    }

    @Test fun failedProfileWriteKeepsItsStageAndCorrelatesWithSuccessfulAuthentication() = runTest {
        val trace = AuthFlowTrace("google")
        trace.step("firebase_authenticate") { Unit }
        trace.profileState = "missing"
        val failure = try {
            trace.step("create_user_profile", profile = true) { error("private@example.com") }
        } catch (error: ProfileSetupException) { error }
        assertEquals("create_user_profile", failure.diagnosticContext.stage)
        assertEquals("missing", failure.diagnosticContext.profileState)
        assertEquals("google", failure.diagnosticContext.provider)
        assertTrue(events.all { it["flow_id"] == failure.diagnosticContext.flowId })
        assertEquals(listOf("started", "success", "started"), events.map { it["result"] })
        assertFalse(events.toString().contains("private"))
    }

    @Test fun profileTimeoutKeepsTheExactStage() = runTest {
        val failure = try {
            withTimeout(10) {
                AuthFlowTrace("google").step("read_user_profile", profile = true) { awaitCancellation() }
            }
            error("Expected timeout")
        } catch (error: ProfileSetupException) { error }
        assertEquals("read_user_profile", failure.diagnosticContext.stage)
        assertTrue(failure.cause is kotlinx.coroutines.TimeoutCancellationException)
    }

    @Test fun cancellationIsNotTurnedIntoProfileFailure() = runTest {
        try {
            AuthFlowTrace("google").step("read_user_profile", profile = true) { throw CancellationException() }
            fail("Expected cancellation")
        } catch (_: CancellationException) { }
        assertEquals("cancelled", events.last()["result"])
    }
}
