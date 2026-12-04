package com.devpaul.pagocontrol.features.home.domain.recognition

import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.validation.PaymentAmount
import java.text.Normalizer
import java.util.Locale

data class AutomaticBimPayment(val sender: String, val amountCents: Long) {
    companion object {
        const val PACKAGE_NAME = "com.pdp.bim"
        private val received = Regex(
            "^hola! el ([+]?[0-9]{9,15}) te mando s/\\s*([0-9]+(?:[.,][0-9]+)*)\\. ahora tienes s/\\s*[0-9]+(?:[.,][0-9]+)* en tu bim\\.?$",
        )
        fun recognize(notification: PaymentNotification): AutomaticBimPayment? {
            if (notification.packageName != PACKAGE_NAME || notification.title.trim().lowercase(Locale.ROOT) != "bim") return null
            val text = Normalizer.normalize(notification.text, Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
                .replace(Regex("\\s+"), " ").trim()
            val match = received.matchEntire(text) ?: return null
            val amount = PaymentAmount.parse(match.groupValues[2]) ?: return null
            return AutomaticBimPayment(match.groupValues[1], amount)
        }
    }
}
