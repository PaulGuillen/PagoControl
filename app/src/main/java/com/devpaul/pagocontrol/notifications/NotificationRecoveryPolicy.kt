package com.devpaul.pagocontrol.notifications

internal object NotificationRecoveryPolicy {
    private const val MAX_AGE_MS = 24 * 60 * 60 * 1000L

    fun canRecover(postedAt: Long, now: Long, consentSince: Long?): Boolean =
        consentSince != null && postedAt >= consentSince && postedAt > 0 &&
            now - postedAt in 0L..MAX_AGE_MS
}
