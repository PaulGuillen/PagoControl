package com.devpaul.pagocontrol.features.home.domain.recognition

import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.validation.WalletTransactionCandidate
import org.junit.Assert.*
import org.junit.Test

class AutomaticSipPaymentTest {
    private val notification = PaymentNotification("sip", "pe.solera.tarjetaoh", "Sip",
        "Tarjeta de D\u00e9bito | Recibiste un pago",
        "Paul Antony Guillen Acuna te pag\u00f3 S/1.00", 1000, 99999)

    @Test fun recognizesPhotographedIncomeAndExtractsActualAmount() {
        assertTrue(WalletTransactionCandidate.matches(notification))
        assertEquals(AutomaticSipPayment("Paul Antony Guillen Acuna", 100),
            AutomaticSipPayment.recognize(notification))
        assertEquals(250L, AutomaticSipPayment.recognize(notification.copy(
            text = "Cliente de prueba te pag\u00f3 S/2.50"))?.amountCents)
    }

    @Test fun rejectsOtherPackagesAndUnrecognizedOrAmbiguousMessages() {
        assertNull(AutomaticSipPayment.recognize(notification.copy(packageName = "another.app")))
        assertNull(AutomaticSipPayment.recognize(notification.copy(title = "Compra realizada")))
        listOf("Pagaste S/1.00", "Cliente te pago S/0.00", "Cliente te pago S/1.00 S/2.00",
            "Cliente te pago S/1.00 rechazado", "Cliente te pago", "Compra por S/1.00").forEach {
            assertNull(it, AutomaticSipPayment.recognize(notification.copy(text = it)))
        }
    }
}
