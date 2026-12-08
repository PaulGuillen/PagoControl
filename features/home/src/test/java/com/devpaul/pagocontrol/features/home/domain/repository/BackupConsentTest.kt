package com.devpaul.pagocontrol.features.home.domain.repository

import com.devpaul.pagocontrol.session.UserSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupConsentTest {
    @Test
    fun backupRequiresItsOwnOptInAndStopsWhenRevokedOrAccountChanges() = runTest {
        val session = MutableStateFlow<UserSession?>(UserSession("first", "Test", ""))
        val preferences = mutableMapOf<String, MutableStateFlow<Boolean>>()
        val backup = object : BackupConsentRepository {
            override fun observeBackup(userId: String) =
                preferences.getOrPut(userId) { MutableStateFlow(false) }

            override suspend fun setBackupEnabled(userId: String, enabled: Boolean) {
                observeBackup(userId).value = enabled
            }
        }
        val owners = mutableListOf<String?>()
        backgroundScope.launch { backup.authorizedBackupOwners(session).collect { owners += it } }
        runCurrent()
        assertEquals(listOf<String?>(null), owners)
        backup.setBackupEnabled("first", true)
        runCurrent()
        assertEquals("first", owners.last())
        session.value = UserSession("second", "Test", "")
        runCurrent()
        assertEquals(null, owners.last())
        backup.setBackupEnabled("second", true)
        runCurrent()
        assertEquals("second", owners.last())
        backup.setBackupEnabled("second", false)
        runCurrent()
        assertEquals(null, owners.last())
    }
}
