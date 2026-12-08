package com.devpaul.pagocontrol.features.home.domain.repository

import com.devpaul.pagocontrol.session.UserSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MonitoringConsentTest {
    @Test fun ownerIsAuthorizedOnlyAfterAccountSpecificAcceptanceAndRevocationStopsIt() = runTest {
        val session = MutableStateFlow<UserSession?>(UserSession("first", "Test", ""))
        val decisions = mutableMapOf<String, MutableStateFlow<Boolean>>()
        val consent = object : MonitoringConsentRepository {
            override fun observe(userId: String) = decisions.getOrPut(userId) { MutableStateFlow(false) }
            override suspend fun setAccepted(userId: String, accepted: Boolean) { observe(userId).value = accepted }
        }
        val owners = mutableListOf<String?>()
        val job = backgroundScope.launch { consent.authorizedOwners(session).collect { owners += it } }
        runCurrent()
        assertEquals(listOf<String?>(null), owners)
        consent.setAccepted("first", true)
        runCurrent()
        assertEquals("first", owners.last())
        consent.setAccepted("first", false)
        runCurrent()
        assertEquals(null, owners.last())
        session.value = UserSession("second", "Test", "")
        runCurrent()
        assertEquals(null, owners.last())
        consent.setAccepted("second", true)
        runCurrent()
        assertEquals("second", owners.last())
        session.value = null
        runCurrent()
        assertEquals(listOf(null, "first", null, "second", null), owners)
        job.cancel()
    }
}
