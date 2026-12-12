package com.devpaul.pagocontrol.analytics

import com.devpaul.pagocontrol.features.home.domain.repository.PaymentNotificationRepository
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.devpaul.pagocontrol.platform.analytics.ErrorContext
import com.devpaul.pagocontrol.platform.analytics.WalletContextState
import com.devpaul.pagocontrol.session.AuthRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.koin.core.annotation.Single

@Single
class WalletDiagnosticsObserver(
    private val auth: AuthRepository,
    private val notifications: PaymentNotificationRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    fun start() {
        if (job != null) return
        AppAnalytics.walletSources(state = WalletContextState.LOADING)
        job = scope.launch {
            observeWalletDiagnostics(auth.session.map { it?.id }, notifications::observeSources) { packages, state ->
                AppAnalytics.walletSources(packages, state)
            }
        }
    }
}

internal suspend fun observeWalletDiagnostics(
    accounts: Flow<String?>,
    sources: () -> Flow<List<String>>,
    update: (List<String>, WalletContextState) -> Unit,
) {
    accounts.distinctUntilChanged().collectLatest { uid ->
        update(emptyList(), if (uid == null) WalletContextState.SIGNED_OUT else WalletContextState.LOADING)
        if (uid != null) {
            try {
                sources().distinctUntilChanged().collect { update(it, WalletContextState.LOADED) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                update(emptyList(), WalletContextState.UNAVAILABLE)
                AppAnalytics.error("wallet_diagnostics", error, context = ErrorContext("load_registered_wallets"))
            }
        }
    }
}
