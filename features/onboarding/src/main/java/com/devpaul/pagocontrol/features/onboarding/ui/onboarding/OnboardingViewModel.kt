package com.devpaul.pagocontrol.features.onboarding.ui.onboarding

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.devpaul.pagocontrol.domain.StartupPreferences
import com.devpaul.pagocontrol.platform.BaseViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class OnboardingViewModel(
    private val preferences: StartupPreferences,
    private val savedStateHandle: SavedStateHandle,
) : BaseViewModel<OnboardingUiState>(
    OnboardingUiState(
        page = (savedStateHandle.get<Int>("page") ?: 0).coerceIn(0, 2)
    )
) {
    fun onIntent(intent: OnboardingUiIntent) {
        val analyticsAction = when (intent) {
            OnboardingUiIntent.Next -> "onboarding_next"
            OnboardingUiIntent.Back -> "onboarding_back"
            is OnboardingUiIntent.Finish -> "onboarding_finish"
        }
        AppAnalytics.click(analyticsAction)

        if (state.value.saving || state.value.destination != null) return
        when (intent) {
            OnboardingUiIntent.Next -> {
                if (state.value.page == 2) finish(OnboardingDestination.Login)
                else selectPage(state.value.page + 1)
            }

            OnboardingUiIntent.Back -> selectPage((state.value.page - 1).coerceAtLeast(0))
            is OnboardingUiIntent.Finish -> finish(intent.destination)
        }
    }

    private fun selectPage(page: Int) {
        AppAnalytics.selection("onboarding_page", page.toString())
        savedStateHandle["page"] = page
        updateState { it.copy(page = page, failed = false) }
    }

    private fun finish(destination: OnboardingDestination) {
        updateState { it.copy(saving = true, failed = false) }
        viewModelScope.launch {
            try {
                preferences.completeOnboarding()
                AppAnalytics.outcome("onboarding_complete", "success")
                updateState { it.copy(saving = false, destination = destination) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppAnalytics.error("onboarding_finish", error)
                updateState { it.copy(saving = false, failed = true) }
            }
        }
    }
}
