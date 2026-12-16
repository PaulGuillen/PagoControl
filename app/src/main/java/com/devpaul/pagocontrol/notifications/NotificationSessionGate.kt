package com.devpaul.pagocontrol.notifications

import com.devpaul.pagocontrol.session.AuthRepository
import kotlinx.coroutines.withTimeoutOrNull

internal class NotificationSessionGate(private val auth: AuthRepository) {
    suspend fun owner(eventOwner: String?): String? {
        val restored = if (eventOwner != null) auth.session.value
            else withTimeoutOrNull(3_000) { auth.restoreSession() }
        if (restored == null) return null
        if (eventOwner != null && restored.id != eventOwner) return null
        return restored.id.takeIf { auth.session.value?.id == it }
    }
}
