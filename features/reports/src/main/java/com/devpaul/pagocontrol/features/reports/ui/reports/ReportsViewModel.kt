package com.devpaul.pagocontrol.features.reports.ui.reports

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import androidx.lifecycle.viewModelScope
import com.devpaul.pagocontrol.domain.ExpenseCategory
import com.devpaul.pagocontrol.domain.MovementHistoryRepository
import com.devpaul.pagocontrol.domain.ReportRepository
import com.devpaul.pagocontrol.platform.BaseViewModel
import com.devpaul.pagocontrol.session.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class ReportsViewModel(
    private val history: MovementHistoryRepository,
    private val repository: ReportRepository,
    private val auth: AuthRepository,
) :
    BaseViewModel<ReportsUiState>(ReportsUiState()) {
    private var observation: Job? = null
    init { observe() }

    private fun observe() {
        observation?.cancel()
        observation = viewModelScope.launch {
            auth.session.collectLatest { session ->
                updateState { ReportsUiState() }
                if (session == null) {
                    updateState { it.copy(loading = false) }
                    return@collectLatest
                }
                try {
                    combine(history.observeMovementHistory(), repository.observe(session.id)) { movements, settings -> movements to settings }
                        .collect { (movements, settings) ->
                            withContext(Dispatchers.Default) { state.value.copy(movements = movements, settings = settings).report }
                            updateState { it.copy(movements = movements, settings = settings, loading = false, error = false) }
                        }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    AppAnalytics.error("reports_observe", error)
                    updateState { it.copy(loading = false, error = true) }
                }
            }
        }
    }

    private fun save(operation: String, action: suspend (String) -> Unit) {
        val userId = auth.session.value?.id ?: return
        if (state.value.saving) return
        updateState { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                action(userId)
                AppAnalytics.outcome(operation, "success")
                if (auth.session.value?.id == userId) updateState { it.copy(dialog = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppAnalytics.error(operation, error)
                if (auth.session.value?.id == userId) updateState { it.copy(notice = ReportsNotice.SaveError) }
            } finally { if (auth.session.value?.id == userId) updateState { it.copy(saving = false) } }
        }
    }

    fun onIntent(intent: ReportsUiIntent) {
        val analyticsAction = when (intent) {
            ReportsUiIntent.DismissNotice -> "reports_dismiss_notice"
            ReportsUiIntent.Retry -> "reports_retry"
            is ReportsUiIntent.Open -> "reports_open"
            is ReportsUiIntent.SaveExpense -> "reports_save_expense"
            is ReportsUiIntent.DeleteExpense -> "reports_delete_expense"
            is ReportsUiIntent.AddCategory -> "reports_add_category"
            is ReportsUiIntent.Category -> "reports_category"
            is ReportsUiIntent.AddEmailSubscription -> "reports_add_email_subscription"
            is ReportsUiIntent.SubscriptionVisibility -> "reports_subscription_visibility"
            is ReportsUiIntent.SaveSubscription -> "reports_save_subscription"
            is ReportsUiIntent.DeleteSubscription -> "reports_delete_subscription"
            is ReportsUiIntent.Period -> "reports_period"
            is ReportsUiIntent.Month -> "reports_month"
            is ReportsUiIntent.CustomRange -> "reports_custom_range"
            is ReportsUiIntent.Point -> null
            ReportsUiIntent.Dismiss -> "reports_dismiss"
        }
        analyticsAction?.let(AppAnalytics::click)

        when (intent) {
            ReportsUiIntent.DismissNotice -> updateState { it.copy(notice = null) }
            ReportsUiIntent.Retry -> observe()
            is ReportsUiIntent.Open -> updateState { it.copy(dialog = intent.dialog) }
            is ReportsUiIntent.SaveExpense -> save("reports_save_expense") { repository.saveExpense(it, intent.expense) }
            is ReportsUiIntent.DeleteExpense -> save("reports_delete_expense") { repository.removeExpense(it, intent.id) }
            is ReportsUiIntent.AddCategory -> save("reports_add_category") { repository.addCategory(it, ExpenseCategory.custom(intent.name)) }
            is ReportsUiIntent.Category -> save("reports_category") { userId ->
                repository.setCategory(userId, intent.id, intent.category)
                if (intent.category == ExpenseCategory.Subscriptions) {
                    val raw = state.value.movements.find { it.id == intent.id }
                    val name = raw?.let { SubscriptionCatalog.detect("${it.title} ${it.notificationTitle} ${it.notificationText}", state.value.settings.rules) }
                        ?: state.value.report.expenses.find { it.id == intent.id }?.title
                    if (name != null) repository.setSubscriptionHidden(userId, name, false)
                }
            }
            is ReportsUiIntent.AddEmailSubscription -> save("reports_add_email_subscription") { userId ->
                repository.setCategory(userId, intent.movementId, ExpenseCategory.Subscriptions)
                repository.setSubscriptionHidden(userId, intent.name, false)
            }
            is ReportsUiIntent.SubscriptionVisibility -> save("reports_subscription_visibility") { repository.setSubscriptionHidden(it, intent.name, intent.hidden) }
            is ReportsUiIntent.SaveSubscription -> save("reports_save_subscription") { repository.saveRule(it, intent.rule) }
            is ReportsUiIntent.DeleteSubscription -> save("reports_delete_subscription") { repository.removeRule(it, intent.id) }
            is ReportsUiIntent.Month -> updateState {
                it.copy(month = intent.value, period = ReportPeriod.Month, selectedPoint = 0, customDialog = false)
            }
            is ReportsUiIntent.Period -> updateState {
                if (intent.value == ReportPeriod.Custom) it.copy(customDialog = true)
                else it.copy(period = intent.value, selectedPoint = 0)
            }

            is ReportsUiIntent.CustomRange -> if (intent.firstMonth in 1..12 && intent.lastMonth in intent.firstMonth..12) updateState {
                it.copy(
                    period = ReportPeriod.Custom,
                    firstMonth = intent.firstMonth,
                    lastMonth = intent.lastMonth,
                    selectedPoint = 0,
                    customDialog = false
                )
            }

            is ReportsUiIntent.Point -> if (intent.index in state.value.report.points.indices) updateState {
                it.copy(
                    selectedPoint = intent.index
                )
            }

            ReportsUiIntent.Dismiss -> updateState { it.copy(customDialog = false, dialog = null, notice = null) }
        }
    }

}
