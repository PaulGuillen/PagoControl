package com.devpaul.pagocontrol

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.features.home.diagnostics.PaymentCloudReadOnlyProbe
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductionFirebaseReadOnlyTest {
    @Test fun serverReadRestoresIntoIsolatedRoomAndDeniesForeignAccountPath() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("verifyProductionFirebase") == "true")
        check(BuildConfig.FIREBASE_EMULATOR_HOST.isBlank()) { "Production configuration required" }
        val owner = checkNotNull(FirebaseAuth.getInstance().currentUser) { "Sign in on the test device before verifying" }
        try {
            val count = PaymentCloudReadOnlyProbe.verify(
                InstrumentationRegistry.getInstrumentation().targetContext,
                FirebaseFirestore.getInstance(), owner.uid,
            )
            println("Firebase verification: server=true, restored_sample=$count, foreign_account_denied=true, writes=0")
        } catch (error: Exception) {
            val safeReasons = setOf("Server response required", "No remote movements available to verify restoration", "Isolated restoration mismatch", "Foreign account path was not denied")
            val code = (error as? FirebaseFirestoreException)?.code?.name
                ?: error.message?.takeIf { it in safeReasons } ?: error.javaClass.simpleName
            throw AssertionError("Read-only Firebase verification failed: $code; no production writes performed")
        }
    }
}
