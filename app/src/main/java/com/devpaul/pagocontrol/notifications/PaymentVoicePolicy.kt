package com.devpaul.pagocontrol.notifications

import com.devpaul.pagocontrol.features.home.domain.entity.Movement
import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.recognition.AutomaticBankWalletPayment

internal object PaymentVoicePolicy {
    fun sourceName(movement: Movement, installedAppName: String?): String? {
        if (movement.packageName == "pe.com.interbank.mobilebanking") return "Plin"
        if (movement.packageName == "pe.solera.tarjetaoh") return "Sip"
        val plin = AutomaticBankWalletPayment.recognize(PaymentNotification(
            id = movement.id, packageName = movement.packageName, source = movement.source,
            title = movement.notificationTitle, text = movement.notificationText,
            postedAt = movement.postedAt, suggestedAmountCents = null,
        ))
        if (plin != null) return "Plin"
        return (installedAppName?.takeIf { it.isNotBlank() } ?: movement.source)
            .replace(Regex("\\s+"), " ").trim().take(80).takeIf { it.isNotBlank() }
    }

    // Called only after an income has been recorded, automatically or by confirmation.
    fun shouldAnnounce(movement: Movement, now: Long): Boolean =
        movement.packageName.isNotBlank() && movement.packageName != "com.google.android.gm" &&
            !movement.ownTransfer && movement.amountCents > 0 &&
            movement.postedAt > 0 && now - movement.postedAt in 0L..60_000L
}
