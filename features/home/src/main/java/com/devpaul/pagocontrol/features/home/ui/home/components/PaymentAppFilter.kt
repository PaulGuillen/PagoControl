package com.devpaul.pagocontrol.features.home.ui.home.components

import java.text.Normalizer
import java.util.Locale

/** Picker discovery only; transaction recognition still validates notification content. */
internal object PaymentAppFilter {
    private val knownPackages = setOf(
        "com.bcp.innovacxion.yapeapp", "com.pdp.bim", "com.pdp.bim.dev",
        "pe.solera.tarjetaoh", "pe.com.interbank.mobilebanking",
        "pe.com.scotiabank.blpm.android.client", "com.bbva.nxt_peru",
        "com.mibanco.bancamovil", "com.bcp.bank.bcp",
        "com.paypal.android.p2pmobile", "com.google.android.apps.walletnfcrel",
    )
    private val financialName = Regex("\\b(banco|bank|banking|banca|caja|financiera|billetera|wallet)\\b")

    fun matches(packageName: String, label: String, systemApp: Boolean, excludedCategory: Boolean): Boolean {
        if (packageName == "com.google.android.gm") return false
        // Known payment apps may ship with a device (for example Wallet).
        if (packageName in knownPackages) return true
        if (systemApp || excludedCategory) return false
        val normalized = Normalizer.normalize(label, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
        return financialName.containsMatchIn(normalized)
    }
}
