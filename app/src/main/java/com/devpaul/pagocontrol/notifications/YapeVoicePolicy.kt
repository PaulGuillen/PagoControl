package com.devpaul.pagocontrol.notifications

import com.devpaul.pagocontrol.features.home.domain.entity.Movement

internal object YapeVoicePolicy {
    fun shouldAnnounce(movement: Movement, now: Long): Boolean =
        movement.packageName == "com.bcp.innovacxion.yapeapp" &&
            movement.automatic && !movement.ownTransfer && movement.amountCents > 0 &&
            movement.postedAt > 0 && now - movement.postedAt in 0L..60_000L
}
