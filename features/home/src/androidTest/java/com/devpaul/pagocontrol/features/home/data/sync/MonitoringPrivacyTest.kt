package com.devpaul.pagocontrol.features.home.data.sync

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.features.home.data.datasource.local.DataStoreMonitoringConsentRepository
import com.devpaul.pagocontrol.features.home.data.datasource.local.PaymentDatabase
import com.devpaul.pagocontrol.features.home.data.repository.RoomPaymentRepository
import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.repository.MovementNotifier
import com.devpaul.pagocontrol.session.AuthRepository
import com.devpaul.pagocontrol.session.SignInResult
import com.devpaul.pagocontrol.session.UserSession
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MonitoringPrivacyTest {
    @Test
    fun captureRequiresConsentAndRevocationPreservesExistingDataWithoutNewCaptures() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val consent = DataStoreMonitoringConsentRepository(context)
        val owner = "privacy-test-${UUID.randomUUID()}"
        val auth = object : AuthRepository {
            override val session = MutableStateFlow<UserSession?>(UserSession(owner, "Test", ""))
            override suspend fun signIn(email: String, password: String) = SignInResult.Success
            override suspend fun signOut() {
                session.value = null
            }
        }
        val database = Room.inMemoryDatabaseBuilder(context, PaymentDatabase::class.java).build()
        try {
            val repository = RoomPaymentRepository(database, MovementNotifier {}, auth, consent)
            repository.setSource("com.pdp.bim", true)
            fun notification(id: String) = PaymentNotification(
                id, "com.pdp.bim", "Bim", "Bim",
                "TEST USER te envió S/ 1.00.", 1_000, 100
            )
            assertFalse(consent.observe(owner).first())
            repository.capture(notification("before"))
            assertNull(database.notifications().find("before", owner))
            consent.setAccepted(owner, true)
            assertFalse(consent.observeBackup(owner).first())
            consent.setBackupEnabled(owner, true)
            assertTrue(consent.observe(owner).first())
            consent.setBackupEnabled(owner, false)
            assertTrue(consent.observe(owner).first())
            repository.capture(notification("wrong-owner").copy(capturedOwnerId = "other-$owner"))
            assertNull(database.notifications().find("wrong-owner", owner))
            repository.capture(notification("accepted"))
            assertNotNull(database.notifications().find("accepted", owner))
            consent.setAccepted(owner, false)
            repository.capture(notification("revoked"))
            assertNull(database.notifications().find("revoked", owner))
            assertNotNull(database.notifications().find("accepted", owner))
            assertFalse(consent.observe("other-$owner").first())
        } finally {
            consent.setAccepted(owner, false)
            consent.setBackupEnabled(owner, false)
            database.close()
        }
    }
}
