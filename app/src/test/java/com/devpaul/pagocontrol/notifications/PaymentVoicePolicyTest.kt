package com.devpaul.pagocontrol.notifications

import com.devpaul.pagocontrol.features.home.domain.entity.Movement
import org.junit.Assert.*
import org.junit.Test

class PaymentVoicePolicyTest {
    private val now = 100_000L
    private val payment = Movement("id", "Sender", "", "Captured wallet", 2000,
        postedAt = now, automatic = true, packageName = "com.example.wallet")

    @Test fun acceptsNewWalletPackagesAndConfirmedIncome() {
        assertTrue(PaymentVoicePolicy.shouldAnnounce(payment, now))
        assertTrue(PaymentVoicePolicy.shouldAnnounce(payment.copy(automatic = false), now))
        assertTrue(PaymentVoicePolicy.shouldAnnounce(payment.copy(packageName = "com.pdp.bim"), now))
    }

    @Test fun usesInstalledAppNameBeforeCapturedSource() {
        assertEquals("Installed Wallet", PaymentVoicePolicy.sourceName(payment, "Installed Wallet"))
        assertEquals("Captured wallet", PaymentVoicePolicy.sourceName(payment, null))
        assertEquals("Captured wallet", PaymentVoicePolicy.sourceName(payment, " "))
        assertNull(PaymentVoicePolicy.sourceName(payment.copy(source = ""), null))
    }

    @Test fun namesRecognizedBankPlinPaymentsAsPlin() {
        val plin = payment.copy(packageName = "pe.com.interbank.mobilebanking",
            notificationTitle = "Plin", notificationText = "Recibiste S/ 2.00 por Plin de Cliente de prueba")
        assertEquals("Plin", PaymentVoicePolicy.sourceName(plin, "Interbank"))
        assertEquals("Plin", PaymentVoicePolicy.sourceName(plin.copy(packageName = "com.bbva.nxt_peru"), "BBVA"))
        assertEquals("Plin", PaymentVoicePolicy.sourceName(plin.copy(
            notificationTitle = "Transferencia", notificationText = "Recibiste S/ 2.00"), "Interbank"))
    }

    @Test fun preservesBimAppNamesInAnnouncements() {
        assertEquals("Bim", PaymentVoicePolicy.sourceName(payment.copy(packageName = "com.pdp.bim"), "Bim"))
    }

    @Test fun announcesAnonymousInterbankPlinIncome() {
        val incoming = payment.copy(packageName = "pe.com.interbank.mobilebanking",
            amountCents = 20, notificationTitle = "Interbank",
            notificationText = "Te plinearon S/ 0.20")
        assertEquals("Plin", PaymentVoicePolicy.sourceName(incoming, "Interbank"))
        assertTrue(PaymentVoicePolicy.shouldAnnounce(incoming, now))
    }

    @Test fun namesSipPayments() {
        val sip = payment.copy(packageName = "pe.solera.tarjetaoh")
        assertEquals("Sip", PaymentVoicePolicy.sourceName(sip, "Sip: tu billetera digital"))
        assertTrue(PaymentVoicePolicy.shouldAnnounce(sip, now))
    }

    @Test fun rejectsMailExpensesTransfersAndOldPayments() {
        assertFalse(PaymentVoicePolicy.shouldAnnounce(payment.copy(packageName = "com.google.android.gm"), now))
        assertFalse(PaymentVoicePolicy.shouldAnnounce(payment.copy(packageName = ""), now))
        assertFalse(PaymentVoicePolicy.shouldAnnounce(payment.copy(amountCents = -2000), now))
        assertFalse(PaymentVoicePolicy.shouldAnnounce(payment.copy(amountCents = 0), now))
        assertFalse(PaymentVoicePolicy.shouldAnnounce(payment.copy(ownTransfer = true), now))
        assertFalse(PaymentVoicePolicy.shouldAnnounce(payment.copy(postedAt = 0), now))
        assertFalse(PaymentVoicePolicy.shouldAnnounce(payment.copy(postedAt = now + 1), now))
        assertFalse(PaymentVoicePolicy.shouldAnnounce(payment, now + 60_001))
    }
}
