package com.devpaul.pagocontrol.notifications

import com.devpaul.pagocontrol.session.AuthRepository
import com.devpaul.pagocontrol.session.SignInResult
import com.devpaul.pagocontrol.session.UserSession
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSessionGateTest {
    private class Auth : AuthRepository {
        override val session = MutableStateFlow<UserSession?>(null)
        val restoration = CompletableDeferred<UserSession?>()
        override suspend fun restoreSession(): UserSession? = restoration.await()
        override suspend fun signIn(email: String, password: String) = SignInResult.Success
        override suspend fun signOut() { session.value = null }
    }

    @Test fun waitsForPersistedSessionWithoutDroppingEvent() = runTest {
        val auth = Auth()
        val result = async { NotificationSessionGate(auth).owner(null) }
        runCurrent()
        val user = UserSession("owner", "", "")
        auth.session.value = user
        auth.restoration.complete(user)
        assertEquals("owner", result.await())
    }

    @Test fun boundsWaitWhenRestorationNeverCompletes() = runTest {
        assertNull(NotificationSessionGate(Auth()).owner(null))
        assertEquals(3_000L, testScheduler.currentTime)
    }

    @Test fun signedOutDoesNotWaitForFutureInteractiveSignIn() = runTest {
        val auth = Auth()
        auth.restoration.complete(null)
        assertNull(NotificationSessionGate(auth).owner(null))
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test fun rejectsAccountChangeAndSignOutDuringRestoration() = runTest {
        val auth = Auth()
        val user = UserSession("other", "", "")
        auth.session.value = user
        auth.restoration.complete(user)
        assertNull(NotificationSessionGate(auth).owner("original"))
        auth.session.value = null
        assertNull(NotificationSessionGate(auth).owner("other"))
    }
}
