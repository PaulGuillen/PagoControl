package com.devpaul.pagocontrol.features.auth.ui.login

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.devpaul.pagocontrol.designsystem.AccountLink
import com.devpaul.pagocontrol.designsystem.EntryColors
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.features.auth.R
import com.devpaul.pagocontrol.features.auth.ui.components.AuthDivider
import com.devpaul.pagocontrol.features.auth.ui.components.AuthField
import com.devpaul.pagocontrol.features.auth.ui.components.AuthHeading
import com.devpaul.pagocontrol.features.auth.ui.components.AuthLayout
import com.devpaul.pagocontrol.features.auth.ui.components.AuthPrimaryButton
import com.devpaul.pagocontrol.features.auth.ui.components.AuthProviderButton

@Composable
fun LoginScreen(
    state: LoginUiState,
    onIntent: (LoginUiIntent) -> Unit,
    themeIndex: Int,
    onThemeSelected: (Int) -> Unit,
    onRegister: () -> Unit = {},
    onForgotPassword: () -> Unit = {},
    onGoogle: () -> Unit = {},
) {
    AuthLayout(themeIndex = themeIndex, onThemeSelected = onThemeSelected) {
        AuthHeading(
            stringResource(R.string.flow_login_title),
            stringResource(R.string.flow_login_description)
        )
        AuthProviderButton(enabled = !state.loading, loading = state.googleLoading, onClick = onGoogle)
        state.error?.let {
            Text(
                stringResource(
                    when (it) {
                        LoginError.InvalidCredentials -> R.string.flow_credentials_error
                        LoginError.Network -> R.string.flow_network_error
                        LoginError.TooManyRequests -> R.string.flow_too_many_requests
                        LoginError.UserDisabled -> R.string.flow_user_disabled
                        LoginError.ProfileIncomplete -> R.string.flow_profile_incomplete
                        LoginError.Unavailable -> R.string.flow_unavailable
                        LoginError.GoogleUnavailable -> R.string.google_sign_in_error
                        LoginError.NoGoogleAccounts -> R.string.google_no_accounts
                        LoginError.GoogleCancelled -> R.string.google_cancelled
                    }
                ), color = MaterialTheme.colorScheme.error
            )
        }
        AuthDivider(stringResource(R.string.flow_login_separator))
        AuthField(
            value = state.email,
            onValueChange = { onIntent(LoginUiIntent.EmailChanged(it)) },
            label = stringResource(R.string.flow_email),
            error = state.emailInvalid,
            enabled = !state.loading,
            keyboardType = KeyboardType.Email,
        )
        AuthField(
            value = state.password,
            onValueChange = { onIntent(LoginUiIntent.PasswordChanged(it)) },
            label = stringResource(R.string.flow_password),
            error = state.passwordInvalid,
            enabled = !state.loading,
            password = true,
            visible = state.passwordVisible,
            onToggleVisibility = { onIntent(LoginUiIntent.TogglePassword) },
            onSubmit = { onIntent(LoginUiIntent.Submit) },
        )
        TextButton(onClick = onForgotPassword, enabled = !state.loading) {
            Text(
                text = stringResource(R.string.flow_forgot_link),
                color = if (EntryColors.isDark) EntryColors.Gold else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        AuthPrimaryButton(
            text = stringResource(R.string.flow_login_button),
            loading = state.loading && !state.googleLoading,
            enabled = !state.loading,
        ) { onIntent(LoginUiIntent.Submit) }
        AccountLink(
            text = stringResource(R.string.flow_register_link),
            action = stringResource(R.string.flow_register_action),
            actionSpacing = 6.sp,
            onClick = onRegister,
            enabled = !state.loading,
        )
    }
}

@Preview(name = "Login claro", showBackground = true)
@Composable
private fun LoginLightPreview() {
    PagoControlTheme(false) {
        LoginScreen(
            state = LoginUiState(),
            onIntent = {},
            themeIndex = 1,
            onThemeSelected = {})
    }
}

@Preview(name = "Login oscuro", showBackground = true)
@Composable
private fun LoginDarkPreview() {
    PagoControlTheme(true) {
        LoginScreen(
            state = LoginUiState(),
            onIntent = {},
            themeIndex = 2,
            onThemeSelected = {})
    }
}
