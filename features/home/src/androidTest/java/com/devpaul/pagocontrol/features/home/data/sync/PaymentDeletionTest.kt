package com.devpaul.pagocontrol.features.home.data.sync

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.features.home.data.datasource.local.PaymentDatabase
import com.devpaul.pagocontrol.features.home.data.datasource.local.entity.NotificationEntity
import com.devpaul.pagocontrol.features.home.data.repository.RoomPaymentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.MovementNotifier
import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import kotlinx.coroutines.flow.flowOf
import com.devpaul.pagocontrol.session.AuthRepository
import com.devpaul.pagocontrol.session.SignInResult
import com.devpaul.pagocontrol.session.UserSession
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaymentDeletionTest {
    @Test fun deletingWalletUpdatesDashboardHistoryAndReportsAndPreservesOtherAccounts() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, PaymentDatabase::class.java).build()
        try {
            val auth = object : AuthRepository {
                override val session = MutableStateFlow<UserSession?>(UserSession("owner", "Test", "test@example.com"))
                override suspend fun signIn(email: String, password: String) = SignInResult.Success
                override suspend fun signOut() { session.value = null }
            }
            val repository = RoomPaymentRepository(database, MovementNotifier {}, auth, object : MonitoringConsentRepository {
                override fun observe(userId: String) = flowOf(true)
                override suspend fun setAccepted(userId: String, accepted: Boolean) = Unit
            })
            val dao = database.notifications()
            val row = NotificationEntity("wallet", "com.bcp.innovacxion.yapeapp", "Yape",
                "Pago", "Pago recibido", System.currentTimeMillis(), 1000,
                amountCents = 1000, status = "automatic", ownerId = "owner")
            dao.insert(row)
            dao.insert(row.copy(ownerId = "other"))
            dao.insert(row.copy(id = "confirmed", status = "confirmed", amountCents = 500))
            assertEquals(1500L, repository.observeDashboard().first().dashboard.balanceCents)
            assertEquals(2, repository.observeManagedHistory().first().size)
            assertEquals(2, repository.observeMovementHistory().first().size)
            withTimeout(10_000) {
                val dashboard = async { repository.observeDashboard().first { it.dashboard.balanceCents == 0L } }
                val managed = async { repository.observeManagedHistory().first { it.isEmpty() } }
                val reports = async { repository.observeMovementHistory().first { it.isEmpty() } }
                repository.discard("wallet")
                repository.discard("confirmed")
                assertTrue(dashboard.await().dashboard.movements.isEmpty())
                assertTrue(managed.await().isEmpty())
                assertTrue(reports.await().isEmpty())
            }
            assertEquals("automatic", dao.find("wallet", "other")?.status)
            assertEquals("discarded", dao.find("wallet", "owner")?.status)
            assertTrue(dao.find("wallet", "owner")?.pendingWriteId != null)
        } finally { database.close() }
    }
}
