package com.devpaul.pagocontrol.features.home

import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.navigation.NavDestination.Companion.hasRoute
import com.devpaul.pagocontrol.navigation.route.SplashRoute
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.devpaul.pagocontrol.features.home.domain.repository.PaymentSyncRepository
import com.devpaul.pagocontrol.features.home.domain.repository.MonitoringConsentRepository
import com.devpaul.pagocontrol.session.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import com.devpaul.pagocontrol.features.home.ui.home.HomeScreen
import com.devpaul.pagocontrol.features.home.ui.home.HomeUiIntent
import com.devpaul.pagocontrol.features.home.ui.home.HomeViewModel
import com.devpaul.pagocontrol.navigation.route.HomeRoute
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

fun NavGraphBuilder.homeGraph(
    name: String,
    themeIndex: Int,
    onThemeSelected: (Int) -> Unit,
    authorized: Boolean,
    onMovements: () -> Unit = {},
    onProfile: () -> Unit = {},
    onReports: () -> Unit = {}
) {
    navigation<HomeRoute.Graph>(startDestination = HomeRoute.Home) {
        composable<HomeRoute.Home>(enterTransition = {
            if (initialState.destination.hasRoute<SplashRoute.Splash>()) fadeIn(tween(150)) else null
        }) {
            if (authorized) {
                val viewModel = koinViewModel<HomeViewModel>()
                val state by viewModel.state.collectAsStateWithLifecycle()
                koinInject<PaymentSyncRepository>()
                val consent = koinInject<MonitoringConsentRepository>()
                val auth = koinInject<AuthRepository>()
                val session by auth.session.collectAsStateWithLifecycle()
                val uid = session?.id
                val consentFlow: Flow<Boolean?> = remember(uid, consent) {
                    if (uid == null) flowOf(null) else consent.observe(uid).map { it }
                }
                val accepted by consentFlow.collectAsStateWithLifecycle(initialValue = null)
                val lifecycle = LocalLifecycleOwner.current.lifecycle
                LaunchedEffect(viewModel, lifecycle) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        while (true) {
                            viewModel.onIntent(HomeUiIntent.RefreshDate)
                            delay(60_000)
                        }
                    }
                }
                HomeScreen(
                    state = state,
                    name = name,
                    onIntent = viewModel::onIntent,
                    themeIndex = themeIndex,
                    onThemeSelected = onThemeSelected,
                    onMovements = onMovements,
                    onProfile = onProfile,
                    onReports = onReports,
                    monitoringConsent = accepted,
                    trackingAccountId = uid,
                    onTrackingAccessGranted = {
                        if (uid != null && auth.session.value?.id == uid) {
                            consent.setAccepted(uid, true)
                        }
                    },

                    )
            }
        }
    }
}
