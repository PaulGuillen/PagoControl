package com.devpaul.pagocontrol.features.auth.ui.login

import com.devpaul.pagocontrol.domain.result.UseCaseResult
import com.devpaul.pagocontrol.features.auth.domain.mapper.toSignInResult
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import androidx.lifecycle.SavedStateHandle
import com.devpaul.pagocontrol.platform.BaseViewModel
import androidx.lifecycle.viewModelScope
import com.devpaul.pagocontrol.features.auth.domain.usecase.SignInUseCase
import com.devpaul.pagocontrol.features.auth.domain.usecase.SignInWithGoogleUseCase
import com.devpaul.pagocontrol.features.auth.domain.exception.AuthError
import com.devpaul.pagocontrol.domain.LoginValidation
import com.devpaul.pagocontrol.session.SignInResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class LoginViewModel(
    private val signIn: SignInUseCase,
    private val savedStateHandle: SavedStateHandle,
    private val signInWithGoogle: SignInWithGoogleUseCase,
) : BaseViewModel<LoginUiState>(LoginUiState(email = savedStateHandle["email"] ?: "")) {

    fun beginGoogle(): Boolean {
        if (state.value.loading) return false
        AppAnalytics.click("google_login")
        updateState { it.copy(loading = true, googleLoading = true, error = null) }
        return true
    }

    fun googleCancelled(showMessage: Boolean = false) {
        updateState { it.copy(loading = false, googleLoading = false, error = if (showMessage) LoginError.GoogleCancelled else null) }
    }

    fun googleUnavailable(noAccounts: Boolean = false) {
        updateState { it.copy(loading = false, googleLoading = false, error = if (noAccounts) LoginError.NoGoogleAccounts else LoginError.GoogleUnavailable) }
    }

    fun googleToken(idToken: String) {
        viewModelScope.launch {
            try {
                val error = when (val result = signInWithGoogle(idToken)) {
                    is UseCaseResult.Success -> null
                    is UseCaseResult.Error -> when (result.error.error) {
                        AuthError.NETWORK -> LoginError.Network
                        AuthError.USER_DISABLED -> LoginError.UserDisabled
                        AuthError.PROFILE_INCOMPLETE -> LoginError.ProfileIncomplete
                        AuthError.TOO_MANY_REQUESTS, AuthError.ATTEMPT_LIMIT_REACHED -> LoginError.TooManyRequests
                        else -> LoginError.GoogleUnavailable
                    }
                }
                if (error == null) AppAnalytics.outcome("google_login", "success")
                else AppAnalytics.outcome("google_login", error.name.lowercase())
                updateState { it.copy(loading = false, googleLoading = false, password = "", error = error) }
            } catch (cancelled: CancellationException) {
                googleCancelled()
                throw cancelled
            } catch (error: Exception) {
                AppAnalytics.error("google_login", error)
                googleUnavailable()
            }
        }
    }

    fun onIntent(intent: LoginUiIntent) {
        if (state.value.loading) return
        when (intent) {
            is LoginUiIntent.EmailChanged -> {
                savedStateHandle["email"] = intent.value
                updateState { it.copy(email = intent.value, emailInvalid = false, error = null) }
            }

            is LoginUiIntent.PasswordChanged -> updateState {
                it.copy(password = intent.value, passwordInvalid = false, error = null)
            }

            LoginUiIntent.TogglePassword -> updateState { it.copy(passwordVisible = !it.passwordVisible) }
            LoginUiIntent.Submit -> submit()
            LoginUiIntent.ClearError -> updateState {
                it.copy(
                    error = null,
                    emailInvalid = false,
                    passwordInvalid = false
                )
            }
        }
    }

    private fun submit() {
        AppAnalytics.click("login_submit")
        val current = state.value
        val emailInvalid = !LoginValidation.validEmail(current.email)
        val passwordInvalid = current.password.isBlank()
        if (emailInvalid || passwordInvalid) {
            AppAnalytics.error("validate_login", code = "invalid_fields")
            updateState { it.copy(emailInvalid = emailInvalid, passwordInvalid = passwordInvalid) }
            return
        }
        updateState { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = try {
                when (val response = signIn(current.email, current.password)) {
                    is UseCaseResult.Success -> {
                        AppAnalytics.outcome("login", "success")
                        SignInResult.Success
                    }

                    is UseCaseResult.Error -> {
                        AppAnalytics.outcome("login", response.error.error.name.lowercase())
                        response.error.error.toSignInResult()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppAnalytics.error("login", error)
                SignInResult.Unavailable
            }
            updateState {
                it.copy(
                    loading = false,
                    password = if (result == SignInResult.Success) "" else it.password,
                    error = when (result) {
                        SignInResult.Success -> null
                        SignInResult.InvalidCredentials -> LoginError.InvalidCredentials
                        SignInResult.Unavailable -> LoginError.Unavailable
                        SignInResult.Network -> LoginError.Network
                        SignInResult.TooManyRequests -> LoginError.TooManyRequests
                        SignInResult.UserDisabled -> LoginError.UserDisabled
                        SignInResult.ProfileIncomplete -> LoginError.ProfileIncomplete
                    },
                )
            }
        }
    }
}
