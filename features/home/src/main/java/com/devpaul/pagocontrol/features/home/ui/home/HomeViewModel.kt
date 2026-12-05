package com.devpaul.pagocontrol.features.home.ui.home

import java.time.YearMonth
import androidx.lifecycle.viewModelScope
import com.devpaul.pagocontrol.features.home.domain.entity.DashboardResult
import com.devpaul.pagocontrol.features.home.domain.repository.GmailMonitoringRepository
import com.devpaul.pagocontrol.features.home.domain.repository.HomeGuidePreferences
import com.devpaul.pagocontrol.features.home.domain.repository.HomeRepository
import com.devpaul.pagocontrol.features.home.domain.repository.PaymentNotificationRepository
import com.devpaul.pagocontrol.features.home.ui.home.model.HomeContent
import com.devpaul.pagocontrol.features.home.ui.home.util.currentChartBar
import com.devpaul.pagocontrol.features.home.ui.home.util.currentChartDate
import com.devpaul.pagocontrol.platform.BaseViewModel
import com.devpaul.pagocontrol.session.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class HomeViewModel(
    private val home: HomeRepository,
    private val auth: AuthRepository,
    private val notifications: PaymentNotificationRepository,
    private val gmail: GmailMonitoringRepository,
    private val guides: HomeGuidePreferences,
) : BaseViewModel<HomeUiState>(HomeUiState()) {
    private var chartDate = currentChartDate()
    private var completedGuides: Set<String>? = null
    private var dashboardJob: Job? = null
    private var pendingJob: Job? = null
    private var sourcesJob: Job? = null
    private var gmailJobs: List<Job> = emptyList()

    init {
        load()
        observeNotifications()
        observeGmail()
        viewModelScope.launch {
            try {
                completedGuides = guides.completedGuides.first() + completedGuides.orEmpty()
                updateState {
                    it.copy(
                        guideStep = if (it.section.guideKey in completedGuides.orEmpty()) null else it.guideStep
                            ?: 0
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                completedGuides = emptySet()
            }
        }
    }

    fun onIntent(intent: HomeUiIntent) {
        when (intent) {
            HomeUiIntent.RefreshDate -> {
                val today = currentChartDate()
                if (today != chartDate) {
                    chartDate = today
                    updateState { if (it.chartMonth == YearMonth.now() && it.chartWeek == null)
                        it.copy(selectedBar = currentChartBar(it.monthly)) else it }
                }
            }

            HomeUiIntent.ShowGuide -> updateState { it.copy(guideStep = 0) }
            HomeUiIntent.NextGuideStep -> {
                val step = state.value.guideStep ?: return
                if (step == 3) dismissGuide() else updateState { it.copy(guideStep = step + 1) }
            }

            HomeUiIntent.PreviousGuideStep -> updateState {
                it.copy(
                    guideStep = it.guideStep?.minus(
                        1
                    )?.coerceAtLeast(0)
                )
            }

            HomeUiIntent.DismissGuide -> dismissGuide()
            is HomeUiIntent.SelectSection -> {
                if (state.value.section != intent.section) updateState {
                    it.copy(
                        section = intent.section,
                        guideStep = if (completedGuides != null && intent.section.guideKey !in completedGuides.orEmpty()) 0 else null
                    )
                }
            }

            HomeUiIntent.Retry -> {
                load(); observeNotifications(); observeGmail()
            }

            is HomeUiIntent.SelectPeriod -> updateState {
                it.copy(
                    monthly = intent.monthly,
                    selectedBar = if (intent.monthly) it.chartMonth.monthValue - 1
                        else if (it.chartMonth == YearMonth.now() && it.chartWeek == null) currentChartBar(false) else 0,
                )
            }

            is HomeUiIntent.SelectWeek -> {
                if (intent.start in com.devpaul.pagocontrol.features.home.ui.home.util.chartWeeks(state.value.chartMonth)) {
                    updateState { it.copy(chartWeek = intent.start, selectedBar = 0) }
                }
            }

            is HomeUiIntent.SelectMonth -> updateState {
                it.copy(
                    chartMonth = intent.month,
                    chartWeek = null,
                    selectedBar = if (it.monthly) intent.month.monthValue - 1
                        else if (intent.month == YearMonth.now()) currentChartBar(false) else 0,
                )
            }

            is HomeUiIntent.SelectBar -> {
                val count = if (state.value.monthly) 12 else 7
                if (intent.index in 0 until count) updateState {
                    it.copy(
                        selectedBar = intent.index,
                        chartWeek = if (it.monthly) null else it.chartWeek,
                        chartMonth = if (it.monthly) it.chartMonth.withMonth(intent.index + 1) else it.chartMonth,
                    )
                }
            }

            HomeUiIntent.SignOut -> signOut()
            is HomeUiIntent.SetNotificationSource -> saveNotification {
                notifications.setSource(intent.packageName, intent.enabled)
            }

            is HomeUiIntent.OwnTransfer -> saveNotification(mail = intent.mail) {
                notifications.markOwnTransfer(id = intent.id, amountCents = intent.amountCents)
            }

            is HomeUiIntent.ConfirmPayment -> saveNotification(mail = intent.mail) {
                notifications.confirm(intent.id, intent.amountCents)
            }

            is HomeUiIntent.DiscardNotification -> saveNotification(mail = intent.mail) {
                notifications.discard(
                    intent.id
                )
            }

            is HomeUiIntent.SetGmailMonitoring -> saveNotification(mail = true) {
                gmail.setGmailEnabled(
                    intent.enabled
                )
            }

            is HomeUiIntent.DeleteMovement -> saveNotification(mail = intent.mail) {
                notifications.discard(
                    intent.id
                )
            }
        }
    }

    private fun dismissGuide() {
        val section = state.value.section.guideKey
        completedGuides = completedGuides.orEmpty() + section
        updateState { it.copy(guideStep = null) }
        viewModelScope.launch {
            try {
                guides.completeGuide(section)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                completedGuides = completedGuides.orEmpty() - section
            }
        }
    }

    private fun load() {
        dashboardJob?.cancel()
        updateState { it.copy(content = HomeContent.Loading) }
        dashboardJob = viewModelScope.launch {
            try {
                home.observeDashboard().collect { result ->
                    updateState {
                        it.copy(
                            content = when (result) {
                                is DashboardResult.Success -> HomeContent.Ready(result.dashboard)
                                DashboardResult.SessionRequired, DashboardResult.Unavailable -> HomeContent.Error
                            }
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState { it.copy(content = HomeContent.Error) }
            }
        }
    }

    private fun observeNotifications() {
        updateState { it.copy(notificationError = false) }
        pendingJob?.cancel()
        sourcesJob?.cancel()
        pendingJob = viewModelScope.launch {
            try {
                notifications.observePending()
                    .collect { pending -> updateState { it.copy(pendingNotifications = pending) } }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState { it.copy(notificationError = true) }
            }
        }
        sourcesJob = viewModelScope.launch {
            try {
                notifications.observeSources()
                    .collect { sources -> updateState { it.copy(notificationSources = sources) } }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState { it.copy(notificationError = true) }
            }
        }
    }

    private fun observeGmail() {
        gmailJobs.forEach { it.cancel() }
        updateState { it.copy(gmailError = false) }
        gmailJobs = listOf(
            observeGmailFlow {
                gmail.observeGmailDashboard().collect { result ->
                    updateState {
                        it.copy(
                            gmailContent = when (result) {
                                is DashboardResult.Success -> HomeContent.Ready(result.dashboard)
                                else -> HomeContent.Error
                            }
                        )
                    }
                }
            },
            observeGmailFlow {
                gmail.observeGmailPending()
                    .collect { pending -> updateState { it.copy(gmailPendingNotifications = pending) } }
            },
            observeGmailFlow {
                gmail.observeGmailEnabled()
                    .collect { enabled -> updateState { it.copy(gmailMonitoring = enabled) } }
            },
        )
    }

    private fun observeGmailFlow(operation: suspend () -> Unit): Job = viewModelScope.launch {
        try {
            operation()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            updateState { it.copy(gmailError = true, gmailContent = HomeContent.Error) }
        }
    }

    private fun saveNotification(mail: Boolean = false, operation: suspend () -> Unit) {
        if (state.value.savingNotification) return
        updateState {
            it.copy(
                savingNotification = true,
                notificationError = if (mail) it.notificationError else false,
                gmailError = if (mail) false else it.gmailError
            )
        }
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState { if (mail) it.copy(gmailError = true) else it.copy(notificationError = true) }
            } finally {
                updateState { it.copy(savingNotification = false) }
            }
        }
    }

    private fun signOut() {
        if (state.value.signingOut) return
        updateState { it.copy(signingOut = true) }
        viewModelScope.launch {
            try {
                auth.signOut()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState { it.copy(content = HomeContent.Error) }
            } finally {
                updateState { it.copy(signingOut = false) }
            }
        }
    }
}
