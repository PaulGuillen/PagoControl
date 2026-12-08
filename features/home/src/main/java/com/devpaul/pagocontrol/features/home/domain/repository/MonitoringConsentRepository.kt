package com.devpaul.pagocontrol.features.home.domain.repository

import kotlinx.coroutines.flow.Flow

interface MonitoringConsentRepository {
    fun observe(userId: String): Flow<Boolean>
    suspend fun setAccepted(userId: String, accepted: Boolean)
}
