package com.devpaul.pagocontrol.features.home.data.datasource.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import com.devpaul.pagocontrol.features.home.domain.repository.BackupConsentRepository
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

private val Context.monitoringConsentStore by preferencesDataStore(name = "monitoring_consent")

@Single(binds = [MonitoringConsentRepository::class, BackupConsentRepository::class])
class DataStoreMonitoringConsentRepository(context: Context) : MonitoringConsentRepository,
    BackupConsentRepository {
    private val store = context.applicationContext.monitoringConsentStore

    override fun observe(userId: String) = store.data.catch { error ->
        if (error !is IOException) throw error
        AppAnalytics.error("read_monitoring_consent", error)
        emit(emptyPreferences())
    }.map { it[booleanPreferencesKey("$userId.notification_data_v1")] == true }

    override suspend fun setAccepted(userId: String, accepted: Boolean) {
        require(userId.isNotBlank())
        store.edit {
            val key = booleanPreferencesKey("$userId.notification_data_v1")
            if (accepted && it[key] != true) {
                it[longPreferencesKey("$userId.monitoring_since")] = System.currentTimeMillis()
            }
            it[key] = accepted
        }
    }

    override suspend fun recoveryStart(userId: String): Long? {
        val key = longPreferencesKey("$userId.monitoring_since")
        val preferences = store.edit {
            // Existing installations start recovery now, never import pre-consent history.
            if (it[booleanPreferencesKey("$userId.notification_data_v1")] == true && it[key] == null) {
                it[key] = System.currentTimeMillis()
            }
        }
        return preferences[key].takeIf {
            preferences[booleanPreferencesKey("$userId.notification_data_v1")] == true
        }
    }

    override fun observeBackup(userId: String) = store.data.map {
        it[booleanPreferencesKey("$userId.cloud_backup_v1")] ?: true
    }.catch { error ->
        if (error !is IOException) throw error
        AppAnalytics.error("read_backup_consent", error)
        emit(false)
    }

    override suspend fun setBackupEnabled(userId: String, enabled: Boolean) {
        require(userId.isNotBlank())
        store.edit { it[booleanPreferencesKey("$userId.cloud_backup_v1")] = enabled }
    }
}
