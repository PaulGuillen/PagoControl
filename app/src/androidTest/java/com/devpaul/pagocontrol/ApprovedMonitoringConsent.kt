package com.devpaul.pagocontrol

import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import kotlinx.coroutines.flow.flowOf

object ApprovedMonitoringConsent : MonitoringConsentRepository {
    override fun observe(userId: String) = flowOf(true)
    override suspend fun setAccepted(userId: String, accepted: Boolean) = Unit
}
