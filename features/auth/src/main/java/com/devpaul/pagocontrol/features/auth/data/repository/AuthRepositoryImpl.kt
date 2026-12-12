package com.devpaul.pagocontrol.features.auth.data.repository

import com.devpaul.pagocontrol.features.auth.data.datasource.AuthRemoteDataSource
import com.devpaul.pagocontrol.features.auth.data.datasource.remote.AuthFlowException
import com.devpaul.pagocontrol.features.auth.data.datasource.remote.ProfileSetupException
import com.devpaul.pagocontrol.features.auth.data.security.AuthAction
import com.devpaul.pagocontrol.features.auth.data.security.AuthAttemptLimiter
import com.devpaul.pagocontrol.features.auth.domain.entity.AuthUser
import com.devpaul.pagocontrol.features.auth.domain.exception.AuthError
import com.devpaul.pagocontrol.features.auth.domain.exception.AuthException
import com.devpaul.pagocontrol.features.auth.domain.repository.AuthRepository
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.devpaul.pagocontrol.platform.analytics.ErrorContext
import com.devpaul.pagocontrol.session.UserSession
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.koin.core.annotation.Single

@Single(binds = [AuthRepository::class])
class AuthRepositoryImpl(
    private val source: AuthRemoteDataSource,
    private val attemptLimiter: AuthAttemptLimiter
) : AuthRepository {
    override fun currentUser(): AuthUser? = source.session.value?.toDomain()

    override suspend fun currentUserProfile(): AuthUser? =
        firebaseCall("load_user_profile") { source.refreshProfile()?.toDomain() }

    override suspend fun signIn(email: String, password: String): AuthUser {
        return firebaseCall("login") {
            attemptLimiter.recordAttempt(AuthAction.Login)
            source.signIn(email, password)
            checkNotNull(currentUser())
        }
    }

    override suspend fun signInWithGoogle(idToken: String): AuthUser {
        return firebaseCall("google_login") {
            attemptLimiter.recordAttempt(AuthAction.Login)
            source.signInWithGoogle(idToken)
            checkNotNull(currentUser())
        }
    }

    override suspend fun register(name: String, email: String, password: String): AuthUser {
        return firebaseCall("register") {
            attemptLimiter.recordAttempt(AuthAction.Register)
            source.register(name, email, password)
            checkNotNull(currentUser())
        }
    }

    override suspend fun sendPasswordReset(email: String) {
        firebaseCall("password_reset") {
            attemptLimiter.recordAttempt(AuthAction.PasswordReset)
            try {
                source.sendPasswordReset(email)
            } catch (error: FirebaseAuthException) {
                if (error.errorCode != "ERROR_USER_NOT_FOUND") throw error
            }
        }
    }

    override suspend fun updateUserName(name: String): AuthUser = firebaseCall("profile_identity") {
        source.updateName(name)
        checkNotNull(currentUser())
    }

    override suspend fun signOut() = firebaseCall("sign_out") { source.signOut() }

    private suspend fun <T> firebaseCall(action: String, operation: suspend () -> T): T = try {
        operation()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        val failure = if (error is AuthFlowException && error !is ProfileSetupException) error.cause ?: error else error
        val mapped = AuthException(
            when (failure) {
                is AuthException -> failure.error
                is ProfileSetupException -> AuthError.PROFILE_INCOMPLETE
                is FirebaseNetworkException -> AuthError.NETWORK
                is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS
                is FirebaseAuthException -> when (failure.errorCode) {
                    "ERROR_INVALID_EMAIL" -> AuthError.INVALID_EMAIL
                    "ERROR_EMAIL_ALREADY_IN_USE" -> AuthError.EMAIL_ALREADY_IN_USE
                    "ERROR_WEAK_PASSWORD" -> AuthError.SHORT_PASSWORD
                    "ERROR_USER_DISABLED" -> AuthError.USER_DISABLED
                    "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS" -> AuthError.INVALID_CREDENTIALS
                    "ERROR_TOO_MANY_REQUESTS" -> AuthError.TOO_MANY_REQUESTS
                    else -> AuthError.UNKNOWN
                }

                else -> AuthError.UNKNOWN
            }, error
        )
        val nested = generateSequence(error as Throwable) { it.cause }.take(16).toList()
        val firestoreError = nested.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        val authError = nested.filterIsInstance<FirebaseAuthException>().firstOrNull()
        val code = when {
            nested.any { it is kotlinx.coroutines.TimeoutCancellationException } -> "timeout"
            firestoreError != null -> firestoreError.code.name.lowercase()
            nested.any { it is FirebaseNetworkException } -> "network"
            nested.any { it is FirebaseTooManyRequestsException } -> "too_many_requests"
            authError?.errorCode in setOf("ERROR_USER_TOKEN_EXPIRED", "ERROR_INVALID_USER_TOKEN") -> "session_expired"
            authError?.errorCode == "ERROR_OPERATION_NOT_ALLOWED" -> "operation_not_allowed"
            authError?.errorCode == "ERROR_NETWORK_REQUEST_FAILED" -> "network"
            else -> mapped.error.name.lowercase()
        }
        AppAnalytics.error(action, error, code,
            (error as? AuthFlowException)?.diagnosticContext
                ?: ErrorContext(stage = "auth_request"))
        throw mapped
    }

    private fun UserSession.toDomain() = AuthUser(id, name, email)
}
