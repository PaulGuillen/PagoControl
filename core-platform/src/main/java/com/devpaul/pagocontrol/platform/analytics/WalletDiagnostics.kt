package com.devpaul.pagocontrol.platform.analytics

enum class WalletContextState { LOADING, LOADED, SIGNED_OUT, UNAVAILABLE }

/** Only selected monitoring sources are tagged; unknown package names are never uploaded. */
internal fun walletDiagnosticParameters(packages: List<String>, state: WalletContextState): Map<String, String> {
    val known = linkedMapOf(
        "com.bcp.innovacxion.yapeapp" to "yape",
        "com.pdp.bim" to "bim",
        "pe.solera.tarjetaoh" to "sip",
        "pe.com.interbank.mobilebanking" to "interbank",
        "pe.com.scotiabank.blpm.android.client" to "scotiabank",
        "com.bbva.nxt_peru" to "bbva",
        "com.mibanco.bancamovil" to "mibanco",
        "com.bcp.bank.bcp" to "bcp",
        "com.paypal.android.p2pmobile" to "paypal",
        "com.google.android.apps.walletnfcrel" to "google_wallet",
    )
    val selected = if (state == WalletContextState.LOADED) packages.toSet() - "com.google.android.gm" else emptySet()
    val other = selected.any { it !in known }
    return buildMap {
        put("wallet_context_state", state.name.lowercase(java.util.Locale.ROOT))
        put("registered_wallet_count", selected.size.toString())
        put("registered_wallets", if (state == WalletContextState.LOADING || state == WalletContextState.UNAVAILABLE) "unknown"
            else (known.filterKeys { it in selected }.values + if (other) listOf("other") else emptyList()).joinToString(",").ifEmpty { "none" })
        known.forEach { (pkg, name) -> put("wallet_$name", (pkg in selected).toString()) }
        put("wallet_other", other.toString())
    }
}
