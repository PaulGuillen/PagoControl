package com.devpaul.pagocontrol

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.features.home.data.datasource.local.DataStoreMonitoringConsentRepository
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupPreferencesTest {
    @Test
    fun backupDefaultsOnAndExplicitPauseSurvivesRepositoryRecreation() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = DataStoreMonitoringConsentRepository(context)
        val owner = "backup-default-${UUID.randomUUID()}"
        try {
            assertTrue(repository.observeBackup(owner).first())
            assertFalse(repository.observe(owner).first())
            repository.setBackupEnabled(owner, false)

            val reopened = DataStoreMonitoringConsentRepository(context)
            assertFalse(reopened.observeBackup(owner).first())
            assertTrue(reopened.observeBackup("other-$owner").first())
            reopened.setAccepted(owner, true)
            assertFalse(reopened.observeBackup(owner).first())
            reopened.setBackupEnabled(owner, true)
            assertTrue(reopened.observeBackup(owner).first())
            reopened.setAccepted(owner, false)
            assertTrue(reopened.observeBackup(owner).first())
        } finally {
            repository.setAccepted(owner, false)
            repository.setBackupEnabled(owner, false)
        }
    }
}
