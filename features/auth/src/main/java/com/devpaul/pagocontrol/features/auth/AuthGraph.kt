package com.devpaul.pagocontrol.features.auth

import com.devpaul.pagocontrol.navigation.route.AuthRoute

import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.devpaul.pagocontrol.features.auth.ui.login.googleIdToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.devpaul.pagocontrol.features.auth.ui.login.LoginScreen
import com.devpaul.pagocontrol.features.auth.ui.login.LoginViewModel
import com.devpaul.pagocontrol.features.auth.ui.login.LoginUiIntent
import com.devpaul.pagocontrol.features.auth.ui.register.RegisterScreen
import com.devpaul.pagocontrol.features.auth.ui.register.RegisterViewModel
import com.devpaul.pagocontrol.features.auth.ui.register.RegisterUiIntent
import com.devpaul.pagocontrol.features.auth.ui.forgotpassword.ForgotPasswordScreen
import com.devpaul.pagocontrol.features.auth.ui.forgotpassword.ForgotPasswordViewModel
import com.devpaul.pagocontrol.features.auth.ui.forgotpassword.ForgotPasswordUiIntent
import org.koin.androidx.compose.koinViewModel
import android.util.Log

fun NavGraphBuilder.authGraph(
    googleWebClientId: String,
    themeIndex: Int, onThemeSelected: (Int) -> Unit,
    onRegister: () -> Unit, onForgotPassword: () -> Unit, onLogin: () -> Unit,
) {
    navigation<AuthRoute.Graph>(startDestination = AuthRoute.Login) {
        composable<AuthRoute.Login> {
            val viewModel = koinViewModel<LoginViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            LoginScreen(
                state = state,
                onIntent = viewModel::onIntent,
                themeIndex = themeIndex,
                onThemeSelected = onThemeSelected,
                onRegister = { viewModel.onIntent(LoginUiIntent.ClearError); onRegister() },
                onForgotPassword = { viewModel.onIntent(LoginUiIntent.ClearError); onForgotPassword() },
                onGoogle = {
                    if (viewModel.beginGoogle()) scope.launch {
                        try {
                            viewModel.googleToken(googleIdToken(context, googleWebClientId))
                        } catch (error: GetCredentialCancellationException) {
                            if (BuildConfig.DEBUG) {
                                Log.i("GoogleAccess", "Credential request cancelled by provider; type=${error.type}")
                            }
                            viewModel.googleCancelled(showMessage = true)
                        } catch (_: NoCredentialException) {
                            viewModel.googleUnavailable(noAccounts = true)
                        } catch (cancelled: CancellationException) {
                            viewModel.googleCancelled()
                            throw cancelled
                        } catch (_: Exception) { viewModel.googleUnavailable() }
                    }
                },
            )
        }
        composable<AuthRoute.Register> {
            val viewModel = koinViewModel<RegisterViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            RegisterScreen(
                state = state,
                onIntent = viewModel::onIntent,
                onLogin = { viewModel.onIntent(RegisterUiIntent.ClearError); onLogin() },
                themeIndex = themeIndex,
                onThemeSelected = onThemeSelected,
            )
        }
        composable<AuthRoute.ForgotPassword> {
            val viewModel = koinViewModel<ForgotPasswordViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            ForgotPasswordScreen(
                state = state,
                onIntent = viewModel::onIntent,
                onLogin = { viewModel.onIntent(ForgotPasswordUiIntent.ClearError); onLogin() },
            )
        }
    }
}
