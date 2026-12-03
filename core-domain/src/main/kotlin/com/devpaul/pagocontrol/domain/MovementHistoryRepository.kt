package com.devpaul.pagocontrol.domain

import kotlinx.coroutines.flow.Flow

data class RecordedMovement(
    val id: String,
    val title: String,
    val source: String,
    val packageName: String,
    val amountCents: Long,
    val postedAt: Long,
    val notificationTitle: String,
    val notificationText: String,
    val corrected: Boolean = false,
    val excluded: Boolean = false,
)

interface MovementHistoryRepository {
    fun observeManagedHistory(): Flow<List<RecordedMovement>> = observeMovementHistory()
    suspend fun correctMovement(id: String, description: String, amountCents: Long, postedAt: Long) { error("Unsupported") }
    suspend fun setMovementExcluded(id: String, excluded: Boolean) { error("Unsupported") }
    fun observeMovementHistory(): Flow<List<RecordedMovement>>
}
