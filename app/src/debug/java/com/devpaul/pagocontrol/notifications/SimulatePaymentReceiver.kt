package com.devpaul.pagocontrol.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.devpaul.pagocontrol.features.home.data.datasource.local.PaymentDatabase
import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.repository.GmailMonitoringRepository
import com.devpaul.pagocontrol.features.home.domain.repository.PaymentNotificationRepository
import com.devpaul.pagocontrol.features.home.domain.validation.GmailTransactionCandidate
import com.devpaul.pagocontrol.features.home.domain.validation.PaymentAmount
import com.devpaul.pagocontrol.session.AuthRepository
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Local fixtures for development builds. Not packaged in release. */
class SimulatePaymentReceiver : BroadcastReceiver(), KoinComponent {
    private val repository: PaymentNotificationRepository by inject()
    private val gmail: GmailMonitoringRepository by inject()
    private val database: PaymentDatabase by inject()
    private val auth: AuthRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val scenario = intent.getStringExtra("scenario") ?: "pair"
        val amount = intent.getStringExtra("amount") ?: "12.34"
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (scenario == "clear") {
                    val ids = database.openHelper.readableDatabase.query(
                        "SELECT id FROM payment_notifications WHERE ownerId = ? AND id LIKE 'debug-sim-%'",
                        arrayOf(auth.session.value?.id ?: "")
                    ).use { cursor ->
                        buildList {
                            while (cursor.moveToNext()) add(
                                cursor.getString(
                                    0
                                )
                            )
                        }
                    }
                    ids.forEach { repository.discard(it) }
                    pending.resultData = "Datos de simulacion retirados del balance y pendientes."
                    return@launch
                }
                require(
                    scenario in setOf(
                        "bcp",
                        "steam",
                        "pair",
                        "income",
                        "rejected",
                        "yape",
                        "plin",
                        "bim",
                        "sip"
                    )
                ) { "Escenario no valido" }
                require(PaymentAmount.parse(amount) != null) { "Importe no valido" }
                require(auth.session.value != null) { "Inicia sesion en PagoControl antes de simular." }
                if (scenario in setOf("yape", "plin", "bim", "sip")) {
                    val walletPackage = when (scenario) {
                        "yape" -> "com.bcp.innovacxion.yapeapp"
                        "plin" -> "pe.com.interbank.mobilebanking"
                        "sip" -> "pe.solera.tarjetaoh"
                        else -> "com.pdp.bim"
                    }
                    val wallet = when (scenario) { "yape" -> "Yape"; "plin" -> "Plin"; "sip" -> "Sip"; else -> "Bim" }
                    val requiredSource = if (scenario == "plin") "Interbank" else wallet
                    require(walletPackage in repository.observeSources().first()) {
                        "Activa $requiredSource en las fuentes de PagoControl antes de simular."
                    }
                    val title = when (scenario) {
                        "yape" -> "Confirmaci\u00f3n de Pago"
                        "plin" -> "Plin"
                        "sip" -> "Tarjeta de D\u00e9bito | Recibiste un pago"
                        else -> "Bim: pago recibido (prueba)"
                    }
                    val text = when (scenario) {
                        "yape" -> "Cliente de prueba te envi\u00f3 un pago por S/ $amount"
                        "plin" -> "Recibiste S/ $amount por Plin de Cliente de prueba"
                        "sip" -> "Cliente de prueba te pag\u00f3 S/$amount"
                        else -> "Recibiste S/ $amount de Cliente de prueba"
                    }
                    val simulationId = "debug-sim-${UUID.randomUUID()}-$scenario"
                    repository.capture(PaymentNotification(
                        id = simulationId,
                        packageName = walletPackage,
                        source = "$wallet (prueba)",
                        title = title,
                        text = text,
                        postedAt = System.currentTimeMillis(),
                        suggestedAmountCents = null,
                    ))
                    // Bim has no validated automatic parser yet. Confirm only this debug fixture
                    // through the normal repository so it updates all screens and notifies once.
                    if (scenario == "bim") {
                        repository.confirm(simulationId, requireNotNull(PaymentAmount.parse(amount)))
                    }
                    pending.resultData = "Ingreso $wallet de prueba enviado. Revisa PagoControl y escucha el anuncio."
                    return@launch
                }
                if (!gmail.observeGmailEnabled().first()) {
                    pending.resultData = "Activa Monitorear Gmail antes de simular."
                    return@launch
                }
                val batch = UUID.randomUUID().toString()
                suspend fun capture(key: String, title: String, text: String) {
                    repository.capture(
                        PaymentNotification(
                            id = "debug-sim-$batch-$key",
                            packageName = GmailTransactionCandidate.PACKAGE_NAME,
                            source = "Gmail (prueba)", title = title, text = text,
                            postedAt = System.currentTimeMillis(), suggestedAmountCents = null,
                        )
                    )
                }
                if (scenario == "bcp" || scenario == "pair") capture(
                    "bcp", "BCP Notificaciones",
                    "Realizaste un consumo de S/ $amount con tu Tarjeta de D\u00e9bito BCP en STEAM (PRUEBA).\nMonto\nTotal del consumo\nS/ $amount"
                )
                if (scenario == "steam" || scenario == "pair") capture(
                    "steam", "Steam Support (prueba)",
                    "Gracias por tu compra de prueba.\nJuego de ejemplo\nTotal: S/ $amount"
                )
                if (scenario == "income") capture(
                    "income",
                    "Interbank (prueba)",
                    "Transferencia recibida S/ $amount"
                )
                if (scenario == "rejected") capture(
                    "rejected",
                    "BCP Notificaciones",
                    "Compra rechazada S/ $amount (prueba)"
                )
                pending.resultData = "Simulacion $scenario enviada. Revisa Correo en PagoControl."
            } catch (error: Exception) {
                pending.resultCode = 1
                pending.resultData = error.message ?: "Error de simulacion"
            } finally {
                pending.finish()
            }
        }
    }
}
