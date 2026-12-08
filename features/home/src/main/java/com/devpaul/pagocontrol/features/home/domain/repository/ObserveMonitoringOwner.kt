package com.devpaul.pagocontrol.features.home.domain.repository

import com.devpaul.pagocontrol.session.UserSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
fun MonitoringConsentRepository.authorizedOwners(session: Flow<UserSession?>): Flow<String?> =
    session.map { it?.id }.distinctUntilChanged().flatMapLatest { uid ->
        if (uid == null) flowOf(null) else observe(uid).map { accepted -> uid.takeIf { accepted } }
    }.distinctUntilChanged()
