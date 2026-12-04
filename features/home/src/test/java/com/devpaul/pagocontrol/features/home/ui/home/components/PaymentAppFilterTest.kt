package com.devpaul.pagocontrol.features.home.ui.home.components

import org.junit.Assert.*
import org.junit.Test

class PaymentAppFilterTest {
    @Test fun keepsKnownWalletsAndBanksWithBrandOnlyNames() {
        listOf("com.bcp.innovacxion.yapeapp", "pe.com.interbank.mobilebanking",
            "com.pdp.bim", "com.pdp.bim.dev", "pe.solera.tarjetaoh", "com.bbva.nxt_peru").forEach {
            assertTrue(it, PaymentAppFilter.matches(it, "Brand", false, false))
        }
    }

    @Test fun hidesSystemStreamingSocialAndUnrelatedApps() {
        assertFalse(PaymentAppFilter.matches("com.android.settings", "Ajustes", true, false))
        assertFalse(PaymentAppFilter.matches("com.example.system", "Wallet service", true, false))
        assertFalse(PaymentAppFilter.matches("com.example.social", "Banco de memes", false, true))
        listOf("Netflix", "Instagram", "Facebook", "YouTube", "AR Zone", "App Tester",
            "Authenticator", "Assistant", "Wallpapers", "Yape Stickers").forEach {
            assertFalse(it, PaymentAppFilter.matches("com.example.app", it, false, false))
        }
        assertFalse(PaymentAppFilter.matches("com.google.android.gm", "Gmail", false, false))
    }

    @Test fun discoversFinancialNamesAndAllowsKnownPreinstalledWallets() {
        listOf("Banco de la Nacion", "Caja Arequipa", "Financiera Ejemplo", "Mi Billetera",
            "Example Bank", "Digital Wallet").forEach {
            assertTrue(it, PaymentAppFilter.matches("com.example.finance", it, false, false))
        }
        assertTrue(PaymentAppFilter.matches("com.google.android.apps.walletnfcrel", "Wallet", true, false))
    }
}
