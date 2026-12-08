package com.devpaul.pagocontrol.features.movements.ui.movements

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import androidx.lifecycle.viewModelScope
import com.devpaul.pagocontrol.domain.MovementHistoryRepository
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.devpaul.pagocontrol.platform.BaseViewModel
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class MovementsViewModel(private val history: MovementHistoryRepository) : BaseViewModel<MovementsUiState>(MovementsUiState()) {
    private var historyJob: Job? = null

    init { observeHistory() }

    private fun observeHistory() {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            updateState { it.copy(loading = true, error = false) }
            try {
                history.observeManagedHistory().collect { movements ->
                    updateState { state ->
                        state.copy(
                            movements = movements.map { it.toHistoryMovement() },
                            reviewing = state.reviewing?.let { selected ->
                                movements.find { it.id == selected.id }?.toHistoryMovement()
                            },
                            loading = false,
                            error = false,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppAnalytics.error("movements_observe_history", error)
                updateState { it.copy(loading = false, error = true) }
            }
        }
    }

    fun onIntent(intent: MovementsUiIntent) {
        val analyticsAction = when (intent) {
            is MovementsUiIntent.Save -> "movements_save"
            is MovementsUiIntent.Exclude -> "movements_exclude"
            MovementsUiIntent.ToggleExcluded -> "movements_toggle_excluded"
            MovementsUiIntent.ClearExcluded -> "movements_clear_excluded"
            is MovementsUiIntent.Search -> null
            is MovementsUiIntent.Channel -> "movements_channel"
            is MovementsUiIntent.Month -> "movements_month"
            is MovementsUiIntent.Review -> "movements_review"
            MovementsUiIntent.Retry -> "movements_retry"
            MovementsUiIntent.Dismiss -> "movements_dismiss"
            MovementsUiIntent.ViewAll -> "movements_view_all"
            MovementsUiIntent.Back -> "movements_back"
            MovementsUiIntent.LoadMore -> "movements_load_more"
            MovementsUiIntent.Reset -> "movements_reset"
        }
        analyticsAction?.let(AppAnalytics::click)

        if (intent is MovementsUiIntent.Save || intent is MovementsUiIntent.Exclude) {
            if (state.value.saving) return
            viewModelScope.launch {
                updateState { it.copy(saving = true, saveError = false) }
                try {
                    when (intent) {
                        is MovementsUiIntent.Save -> history.correctMovement(intent.id, intent.description, intent.amount, intent.date)
                        is MovementsUiIntent.Exclude -> history.setMovementExcluded(intent.id, intent.excluded)
                        else -> Unit
                    }
                    AppAnalytics.outcome(if (intent is MovementsUiIntent.Save) "movement_correct" else "movement_exclude", "success")
                    updateState { it.copy(saving = false, reviewing = null) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    AppAnalytics.error(if (intent is MovementsUiIntent.Save) "movement_correct" else "movement_exclude", error)
                    updateState { it.copy(saving = false, saveError = true) }
                }
            }
            return
        }
        if (intent == MovementsUiIntent.Retry) {
            observeHistory()
            return
        }
        updateState { state ->
            when (intent) {
                is MovementsUiIntent.Save, is MovementsUiIntent.Exclude -> state
                MovementsUiIntent.ToggleExcluded -> state.copy(showExcluded = !state.showExcluded)
                MovementsUiIntent.ClearExcluded -> state.copy(showExcluded = false)
                MovementsUiIntent.Retry -> state
                is MovementsUiIntent.Search -> state.copy(query = intent.value, historyLimit = MovementsUiState.HISTORY_PAGE_SIZE)
                is MovementsUiIntent.Channel -> state.copy(channel = intent.value, historyLimit = MovementsUiState.HISTORY_PAGE_SIZE)
                is MovementsUiIntent.Month -> state.copy(month = intent.value, historyLimit = MovementsUiState.HISTORY_PAGE_SIZE)
                is MovementsUiIntent.Review -> state.copy(reviewing = intent.movement, saveError = false)
                MovementsUiIntent.Dismiss -> state.copy(reviewing = null)
                MovementsUiIntent.ViewAll -> state.copy(
                    showExcluded = false,
                    showAll = true,
                    channel = MovementChannel.Wallet,
                    historyLimit = MovementsUiState.HISTORY_PAGE_SIZE,
                )
                MovementsUiIntent.Back -> state.copy(showAll = false, reviewing = null)
                MovementsUiIntent.LoadMore -> if (state.hasMore) state.copy(
                    historyLimit = state.historyLimit + MovementsUiState.HISTORY_PAGE_SIZE
                ) else state
                MovementsUiIntent.Reset -> state.copy(
                    showExcluded = false,
                    query = "", channel = if (state.showAll) MovementChannel.Wallet else null,
                    month = YearMonth.from(state.referenceDate),
                    historyLimit = MovementsUiState.HISTORY_PAGE_SIZE,
                )
            }
        }
    }
}
