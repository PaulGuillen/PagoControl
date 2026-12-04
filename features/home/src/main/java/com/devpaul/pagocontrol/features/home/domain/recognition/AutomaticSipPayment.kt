package com.devpaul.pagocontrol.features.home.domain.recognition

import com.devpaul.pagocontrol.features.home.domain.entity.PaymentNotification
import com.devpaul.pagocontrol.features.home.domain.validation.PaymentAmount
import java.text.Normalizer
import java.util.Locale

data class AutomaticSipPayment(val sender: String, val amountCents: Long) {
    companion object {
        const val PACKAGE_NAME = "pe.solera.tarjetaoh"
        private val received = Regex(
            "^(.+?)\\s+te\\s+pag[o\\u00f3]\\s+(?:S/\\.?|PEN)\\s*([0-9]+(?:[.,][0-9]+)*)\\.?$",
            RegexOption.IGNORE_CASE,
        )

        fun recognize(notification: PaymentNotification): AutomaticSipPayment? {
            if (notification.packageName != PACKAGE_NAME) return null
            val title = Normalizer.normalize(notification.title, Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
                .replace(Regex("\\s+"), " ").trim()
            if (title != "tarjeta de debito | recibiste un pago") return null
            val text = notification.text.replace(Regex("\\s+"), " ").trim()
            val match = received.matchEntire(text) ?: return null
            val amount = PaymentAmount.parse(match.groupValues[2]) ?: return null
            return AutomaticSipPayment(match.groupValues[1].trim(), amount)
        }
    }
}
