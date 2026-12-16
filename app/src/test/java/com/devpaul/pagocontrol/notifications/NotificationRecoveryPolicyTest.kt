package com.devpaul.pagocontrol.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRecoveryPolicyTest {
    private val now = 200_000_000L

    @Test fun recoversFiveFifteenAndThirtyMinuteEventsAfterConsent() {
        listOf(5, 15, 30).forEach { minutes ->
            assertTrue(NotificationRecoveryPolicy.canRecover(now - minutes * 60_000, now, now - 3_600_000))
        }
    }

    @Test fun rejectsPreConsentExpiredFutureAndUnconsentedEvents() {
        assertFalse(NotificationRecoveryPolicy.canRecover(now - 1, now, now))
        assertFalse(NotificationRecoveryPolicy.canRecover(now - 86_400_001, now, 1))
        assertFalse(NotificationRecoveryPolicy.canRecover(now + 1, now, 1))
        assertFalse(NotificationRecoveryPolicy.canRecover(now, now, null))
        assertFalse(NotificationRecoveryPolicy.canRecover(0, now, 0))
    }
}
