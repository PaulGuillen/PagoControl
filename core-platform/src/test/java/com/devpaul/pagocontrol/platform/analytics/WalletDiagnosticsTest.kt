package com.devpaul.pagocontrol.platform.analytics

import org.junit.Assert.*
import org.junit.Test

class WalletDiagnosticsTest {
    @Test fun selectedSourcesAreDeduplicatedAndUnknownPackagesAreRedacted() {
        val tags = walletDiagnosticParameters(listOf("com.bcp.innovacxion.yapeapp", "com.bcp.innovacxion.yapeapp", "com.pdp.bim", "private.package", "com.google.android.gm"), WalletContextState.LOADED)
        assertEquals("yape,bim,other", tags["registered_wallets"])
        assertEquals("3", tags["registered_wallet_count"])
        assertEquals("true", tags["wallet_yape"])
        assertEquals("false", tags["wallet_bbva"])
        assertFalse(tags.toString().contains("private"))
        assertFalse(tags.toString().contains("com.google"))
    }

    @Test fun emptySelectionIsDistinctFromNotYetLoaded() {
        assertEquals("none", walletDiagnosticParameters(emptyList(), WalletContextState.LOADED)["registered_wallets"])
        assertEquals("unknown", walletDiagnosticParameters(emptyList(), WalletContextState.LOADING)["registered_wallets"])
    }

    @Test fun signOutAndLoadingCannotReusePreviousSelections() {
        for (state in listOf(WalletContextState.SIGNED_OUT, WalletContextState.LOADING, WalletContextState.UNAVAILABLE)) {
            val tags = walletDiagnosticParameters(listOf("com.bcp.innovacxion.yapeapp"), state)
            assertEquals("false", tags["wallet_yape"])
            assertEquals("0", tags["registered_wallet_count"])
        }
    }
}
