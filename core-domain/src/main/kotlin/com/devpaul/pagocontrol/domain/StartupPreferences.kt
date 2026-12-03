package com.devpaul.pagocontrol.domain

import kotlinx.coroutines.flow.Flow

interface StartupPreferences {
    val notificationPermissionRequested: Flow<Boolean>

    suspend fun markNotificationPermissionRequested()

    val onboardingCompleted: Flow<Boolean>

    suspend fun completeOnboarding()
}
