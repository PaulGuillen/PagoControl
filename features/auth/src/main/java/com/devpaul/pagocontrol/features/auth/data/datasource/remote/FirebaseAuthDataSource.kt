package com.devpaul.pagocontrol.features.auth.data.datasource.remote

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.devpaul.pagocontrol.features.auth.data.datasource.AuthRemoteDataSource
import com.devpaul.pagocontrol.session.UserSession
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.koin.core.annotation.Single

@Single(binds = [AuthRemoteDataSource::class])
class FirebaseAuthDataSource(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val context: Context,
) : AuthRemoteDataSource {
    private val mutableSession = MutableStateFlow(auth.currentUser?.toSession())
    private val initialAuthState = CompletableDeferred<UserSession?>()
    override val isRestoringSession: Boolean get() = !initialAuthState.isCompleted
    override val session = mutableSession.asStateFlow()
    private val mutex = Mutex()
    @Volatile
    private var changingUser = false

    init {
        auth.addAuthStateListener { instance ->
            if (!changingUser) mutableSession.value = instance.currentUser?.toSession()
            initialAuthState.complete(instance.currentUser?.toSession())
        }
    }

    override suspend fun restoreSession(): UserSession? {
        return initialAuthState.await()
    }

    override suspend fun signIn(email: String, password: String) = authenticate("password") { _ ->
        requireNotNull(auth.signInWithEmailAndPassword(email, password).await().user)
    }

    override suspend fun signInWithGoogle(idToken: String) = authenticate("google") { _ ->
        requireNotNull(auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user)
    }

    override suspend fun register(name: String, email: String, password: String) = authenticate("registration") { trace ->
        val user = trace.step("create_auth_account") { requireNotNull(auth.createUserWithEmailAndPassword(email, password).await().user) }
        trace.step("update_auth_display_name", profile = true) {
            user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build())
                .await()
        }
        user
    }

    private suspend fun authenticate(provider: String, operation: suspend (AuthFlowTrace) -> FirebaseUser) =
        withContext(NonCancellable) {
            mutex.withLock {
                val trace = AuthFlowTrace(provider)
                changingUser = true
                try {
                    val user = trace.step("firebase_authenticate") { operation(trace) }
                    val name = withTimeout(15_000) { ensureProfile(user, trace) }
                    trace.step("publish_session") {
                        mutableSession.value = user.toSession().copy(name = name)
                    }
                } catch (error: Exception) {
                    auth.signOut()
                    mutableSession.value = null
                    throw error
                } finally {
                    changingUser = false
                }
            }
        }

    private suspend fun ensureProfile(user: FirebaseUser, trace: AuthFlowTrace): String {
        val document = firestore.collection("users").document(user.uid)
        val existing = trace.step("read_user_profile", profile = true) { document.get().await() }
        trace.profileState = if (existing.exists()) "existing" else "missing"
        if (existing.exists()) return existing.getString("name")?.takeIf { it.isNotBlank() }
            ?: user.toSession().name
        val name = user.toSession().name
        trace.step("create_user_profile", profile = true) {
            document.set(
                mapOf(
                    "userID" to user.uid,
                    "name" to name,
                    "email" to user.email.orEmpty(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            trace.profileState = "created"
        }
        return name
    }

    override suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    override suspend fun refreshProfile(): UserSession? {
        val user = auth.currentUser ?: return null
        val name = withTimeout(15_000) {
            firestore.collection("users").document(user.uid).get().await().getString("name")
        }
        val refreshed =
            user.toSession().copy(name = name?.takeIf { it.isNotBlank() } ?: user.toSession().name)
        if (auth.currentUser?.uid == user.uid && !changingUser) mutableSession.value = refreshed
        return refreshed.takeIf { auth.currentUser?.uid == user.uid }
    }

    override suspend fun updateName(name: String) = withContext(NonCancellable) {
        mutex.withLock {
            val user = checkNotNull(auth.currentUser)
            withTimeout(15_000) {
                firestore.collection("users").document(user.uid)
                    .set(mapOf("name" to name), SetOptions.merge()).await()
            }
            user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build())
                .await()
            mutableSession.value = user.toSession()
        }
    }

    override suspend fun signOut() = withContext(NonCancellable) {
        mutex.withLock {
            auth.signOut()
            mutableSession.value = null
            // Firebase sign-out must succeed even when a credential provider is unavailable.
            runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
            Unit
        }
    }

    private fun FirebaseUser.toSession() = UserSession(
        id = uid,
        name = displayName?.trim()?.takeIf { it.length in 2..80 }
            ?: email?.substringBefore('@')?.take(80)?.takeIf { it.length >= 2 }
            ?: "Usuario",
        email = email.orEmpty(),
    )
}
