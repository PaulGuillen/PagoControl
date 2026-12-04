package com.devpaul.pagocontrol.features.home.domain.recognition

import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.validation.WalletTransactionCandidate
import org.junit.Assert.*
import org.junit.Test

class AutomaticBimPaymentTest {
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
}
