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
        private const val AMOUNT = "([0-9]+(?:[.,][0-9]+)*)"
        private const val BALANCE = "(?:\\. ahora tienes s/\\s*[0-9]+(?:[.,][0-9]+)* en tu bim)?\\.?"
        private const val RECEIVED = "(?:recibiste|has recibido)"
        private val amountFirst = Regex("^$RECEIVED\\s+s/\\s*$AMOUNT\\s+de\\s+(.+?)$BALANCE$", RegexOption.IGNORE_CASE)
        private val senderFirst = Regex("^$RECEIVED\\s+de\\s+(.+?)\\s+(?:por\\s+)?s/\\s*$AMOUNT$BALANCE$", RegexOption.IGNORE_CASE)
        private val header = Regex("^bim(?:\\s*[-\\u2013\\u2014]\\s*.+)?$", RegexOption.IGNORE_CASE)
        private val slogan = Regex("\\s*[\\u00a1]?paga todo con bim!\\s*$", RegexOption.IGNORE_CASE)
        private val sentToYou = Regex("^(.+?)\\s+te envi[oó]\\s+s/\\s*$AMOUNT\\.?$", RegexOption.IGNORE_CASE)
        fun recognize(notification: PaymentNotification): AutomaticBimPayment? {
            if (notification.packageName != PACKAGE_NAME || !header.matches(notification.title.trim())) return null
            val title = Normalizer.normalize(notification.title, Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
            val original = notification.text.replace(Regex("\\s+"), " ").replace(slogan, "").trim()
            // BIM also labels incoming transfers as "¡Envío exitoso!".
            // Require the explicit incoming wording before accepting that header.
            sentToYou.matchEntire(original)?.let { match ->
                val sender = match.groupValues[1].trim()
                if (sender.length !in 2..100 || !sender.any { it.isLetter() } ||
                    sender.contains("S/", ignoreCase = true)
                ) return null
                val amount = PaymentAmount.parse(match.groupValues[2]) ?: return null
                return AutomaticBimPayment(sender, amount)
            }
            if (title.contains("envio") || title.contains("enviado")) return null
            val text = Normalizer.normalize(original, Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
                .replace(Regex("\\s+"), " ").trim()
            received.matchEntire(text)?.let { match ->
                val amount = PaymentAmount.parse(match.groupValues[2]) ?: return null
                return AutomaticBimPayment(match.groupValues[1], amount)
            }
            val (sender, rawAmount) = amountFirst.matchEntire(original)?.let {
                it.groupValues[2] to it.groupValues[1]
            } ?: senderFirst.matchEntire(original)?.let {
                it.groupValues[1] to it.groupValues[2]
            } ?: return null
            if (sender.length !in 2..100 || sender.contains("S/", ignoreCase = true) ||
                (!sender.any { it.isLetter() } && !sender.matches(Regex("[+]?[0-9]{9,15}")))
            ) return null
            val amount = PaymentAmount.parse(rawAmount) ?: return null
            return AutomaticBimPayment(sender, amount)
        }
    }
}
