package com.devpaul.pagocontrol.features.home.domain.repository

import kotlinx.coroutines.flow.Flow

interface MonitoringConsentRepository {
    fun observe(userId: String): Flow<Boolean>
    suspend fun setAccepted(userId: String, accepted: Boolean)

    /** Earliest recoverable event in the current consent period. Null means monitoring is off. */
    suspend fun recoveryStart(userId: String): Long? = null
}
