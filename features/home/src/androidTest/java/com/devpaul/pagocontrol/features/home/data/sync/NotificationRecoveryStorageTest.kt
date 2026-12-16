package com.devpaul.pagocontrol.features.home.data.sync

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.features.home.data.datasource.local.PaymentDatabase
import com.devpaul.pagocontrol.features.home.data.repository.RoomPaymentRepository
import com.devpaul.pagocontrol.features.home.domain.entity.DashboardResult
import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.MovementNotifier
import com.devpaul.pagocontrol.session.AuthRepository
import com.devpaul.pagocontrol.session.SignInResult
import com.devpaul.pagocontrol.session.UserSession
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationRecoveryStorageTest {
    @Test fun recoveryIsSilentAndAtomicAcrossBurstsAndDatabaseReopen() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "recovery-test-${UUID.randomUUID()}.db"
        var database = Room.databaseBuilder(context, PaymentDatabase::class.java, name).build()
        val auth = object : AuthRepository {
            override val session = MutableStateFlow<UserSession?>(UserSession("test-owner", "", ""))
            override suspend fun signIn(email: String, password: String) = SignInResult.Success
            override suspend fun signOut() { session.value = null }
        }
        val consent = object : MonitoringConsentRepository {
            val accepted = MutableStateFlow(true)
            override fun observe(userId: String) = accepted
            override suspend fun setAccepted(userId: String, accepted: Boolean) { this.accepted.value = accepted }
        }
        var alerts = 0
        val notifier = MovementNotifier { alerts++ }
        val notification = PaymentNotification(
            id = "stable-event", packageName = "com.bcp.innovacxion.yapeapp", source = "Yape",
            title = "Confirmación de Pago", text = "Cliente de prueba te envió un pago por S/ 1.00",
            postedAt = System.currentTimeMillis(), suggestedAmountCents = 100,
            capturedOwnerId = "test-owner", recovered = true,
        )
        try {
            var repository = RoomPaymentRepository(database, notifier, auth, consent)
            repository.setSource(notification.packageName, true)
            coroutineScope {
                repeat(20) { launch(Dispatchers.Default) { repository.capture(notification) } }
            }
            assertEquals(0, alerts)
            assertEquals(100L, (repository.loadDashboard() as DashboardResult.Success).dashboard.incomeCents)
            database.close()
            database = Room.databaseBuilder(context, PaymentDatabase::class.java, name).build()
            repository = RoomPaymentRepository(database, notifier, auth, consent)
            repository.capture(notification.copy(recovered = false))
            assertEquals(0, alerts)
            repository.capture(notification.copy(id = "new-live-event", recovered = false))
            assertEquals(1, alerts)
            assertEquals(200L, (repository.loadDashboard() as DashboardResult.Success).dashboard.incomeCents)
            consent.setAccepted("test-owner", false)
            repository.capture(notification.copy(id = "revoked-consent"))
            assertEquals(200L, (repository.loadDashboard() as DashboardResult.Success).dashboard.incomeCents)
            auth.signOut()
            repository.capture(notification.copy(id = "signed-out"))
            assertEquals(1, alerts)
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }
}
