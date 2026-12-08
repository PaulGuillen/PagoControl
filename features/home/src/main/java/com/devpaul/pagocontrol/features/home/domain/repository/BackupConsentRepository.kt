package com.devpaul.pagocontrol.features.home.domain.repository

import kotlinx.coroutines.flow.Flow

interface BackupConsentRepository {
    fun observeBackup(userId: String): Flow<Boolean>
    suspend fun setBackupEnabled(userId: String, enabled: Boolean)
}
