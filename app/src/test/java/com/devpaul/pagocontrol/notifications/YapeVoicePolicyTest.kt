package com.devpaul.pagocontrol.notifications

import com.devpaul.pagocontrol.features.home.domain.entity.Movement
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YapeVoicePolicyTest {
    private val now = 100_000L
    private val payment = Movement("id", "Sender", "", "Yape", 2000,
        postedAt = now, automatic = true, packageName = "com.bcp.innovacxion.yapeapp")

    @Test fun announcesOnlyFreshAutomaticYapeIncome() {
        assertTrue(YapeVoicePolicy.shouldAnnounce(payment, now))
        assertFalse(YapeVoicePolicy.shouldAnnounce(payment.copy(packageName = "pe.interbank.mobilebanking"), now))
        assertFalse(YapeVoicePolicy.shouldAnnounce(payment.copy(amountCents = -2000), now))
        assertFalse(YapeVoicePolicy.shouldAnnounce(payment.copy(automatic = false), now))
        assertFalse(YapeVoicePolicy.shouldAnnounce(payment.copy(ownTransfer = true), now))
        assertFalse(YapeVoicePolicy.shouldAnnounce(payment.copy(postedAt = 0), now))
        assertFalse(YapeVoicePolicy.shouldAnnounce(payment.copy(postedAt = now + 1), now))
        assertFalse(YapeVoicePolicy.shouldAnnounce(payment, now + 60_001))
    }
}
