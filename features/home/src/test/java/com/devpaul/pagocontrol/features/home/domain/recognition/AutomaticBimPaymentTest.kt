package com.devpaul.pagocontrol.features.home.domain.recognition

import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.validation.WalletTransactionCandidate
import org.junit.Assert.*
import org.junit.Test

class AutomaticBimPaymentTest {
    @Test fun recognizesProductionIncomingTransferDespiteSuccessfulSendHeader() {
        val incoming = PaymentNotification("bim", "com.pdp.bim", "Bim", "Bim – ¡Envío exitoso!",
            "CELIA GUTIERREZ TAFUR te envió S/ 1.00.\n\n¡Paga todo con Bim!", 1000, 100)
        assertEquals(AutomaticBimPayment("CELIA GUTIERREZ TAFUR", 100), AutomaticBimPayment.recognize(incoming))
        assertEquals(100L, WalletTransactionCandidate.suggestedAmount(incoming))
        assertTrue(WalletTransactionCandidate.matches(incoming))
        assertNull(AutomaticBimPayment.recognize(incoming.copy(text = "Has enviado S/ 1.00 a CELIA GUTIERREZ TAFUR.")))
        assertNull(AutomaticBimPayment.recognize(incoming.copy(text = "CELIA GUTIERREZ TAFUR te envió S/ 0.00.")))
        assertNull(AutomaticBimPayment.recognize(incoming.copy(packageName = "other.app")))
    }

    private val notification = PaymentNotification("bim", "com.pdp.bim", "Bim", "BIM",
        "Hola! El 51999999999 te mando S/2.0. Ahora tienes S/1517.74 en tu Bim.", 1000, 151774)

    @Test fun mapsPhotographedIncomeWithoutUsingTheRemainingBalance() {
        assertEquals(AutomaticBimPayment("51999999999", 200), AutomaticBimPayment.recognize(notification))
        assertTrue(WalletTransactionCandidate.matches(notification))
        assertEquals(200L, WalletTransactionCandidate.suggestedAmount(notification))
    }

    @Test fun handlesAccentsLineBreaksAndDecimalAmounts() {
        assertEquals(250L, AutomaticBimPayment.recognize(notification.copy(
            text = "Hola! El 51999999999 te mand\u00f3 S/2.50.\nAhora tienes S/1518.24 en tu Bim."))?.amountCents)
    }

    @Test fun rejectsUnrelatedPackagesOtpOutgoingAndZeroAmounts() {
        assertNull(AutomaticBimPayment.recognize(notification.copy(packageName = "unrelated.app")))
        assertNull(AutomaticBimPayment.recognize(notification.copy(title = "Promocion")))
        listOf("Tu codigo Bim es 123456", "Enviaste S/2.00", "Ahora tienes S/1517.74 en tu Bim.",
            "Hola! El 51999999999 te mando S/0.0. Ahora tienes S/1517.74 en tu Bim.",
            "Hola! El 51999999999 te mando S/-2.0. Ahora tienes S/1517.74 en tu Bim.").forEach {
            assertNull(it, AutomaticBimPayment.recognize(notification.copy(text = it)))
        }
    }

    @Test fun mapsReceivedAmountsAndPreservesSenderNames() {
        listOf(
            "Recibiste S/ 25.50 de María Torres.",
            "Recibiste de María Torres S/ 25.50",
            "Recibiste de María Torres por S/ 25.50.",
            "Recibiste S/ 25.50 de María Torres. Ahora tienes S/ 1517.74 en tu Bim.",
        ).forEach { text ->
            val payment = notification.copy(text = text)
            assertEquals(text, AutomaticBimPayment("María Torres", 2550), AutomaticBimPayment.recognize(payment))
            assertEquals(2550L, WalletTransactionCandidate.suggestedAmount(payment))
        }
    }

    @Test fun rejectsUnconfirmedReceivedMessagesAndInvalidAmounts() {
        listOf(
            "Recibiste S/ 0.00 de Ana Torres",
            "Recibiste de Ana Torres S/ -25.00",
            "Puedes recibir S/ 25.00 de Ana Torres",
            "Recibiste S/ 25.00",
            "Recibiste de Ana Torres USD 25.00",
        ).forEach { text -> assertNull(text, AutomaticBimPayment.recognize(notification.copy(text = text))) }
    }

    @Test fun photographedSuccessfulSendIsNeverRecognizedAsIncome() {
        val outgoing = notification.copy(
            title = "Bim – ¡Envío exitoso!",
            text = "Has enviado S/ 1.00 a CELIA GUTIERREZ T.\n¡Paga todo con Bim!",
        )
        assertNull(AutomaticBimPayment.recognize(outgoing))
        assertNull(AutomaticBimPayment.recognize(outgoing.copy(text = "Has recibido S/ 1.00 de CELIA GUTIERREZ T.")))
    }

    @Test fun supportsExplicitReceiptUnderBrandedHeaderAndRemovesSlogan() {
        val incoming = notification.copy(
            title = "Bim – ¡Pago recibido!",
            text = "Has recibido S/ 1.00 de CELIA GUTIERREZ T.\n¡Paga todo con Bim!",
        )
        assertEquals(AutomaticBimPayment("CELIA GUTIERREZ T", 100), AutomaticBimPayment.recognize(incoming))
        assertEquals(100L, WalletTransactionCandidate.suggestedAmount(incoming))
        assertTrue(WalletTransactionCandidate.matches(incoming))
    }
}
