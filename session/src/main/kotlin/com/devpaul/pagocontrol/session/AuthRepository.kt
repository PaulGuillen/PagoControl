package com.devpaul.pagocontrol.session

import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val isDemo: Boolean get() = false
    val session: StateFlow<UserSession?>
    val isRestoringSession: Boolean get() = false

    /** Wait for persisted authentication only; never wait for a future interactive sign-in. */
    suspend fun restoreSession(): UserSession? = session.value

    suspend fun signIn(email: String, password: String): SignInResult

    suspend fun signOut()

    suspend fun updateName(name: String): AccountResult = AccountResult.Unavailable
}
