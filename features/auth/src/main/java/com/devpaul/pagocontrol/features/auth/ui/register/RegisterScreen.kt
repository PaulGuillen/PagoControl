package com.devpaul.pagocontrol.features.auth.ui.register

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.features.auth.R
import com.devpaul.pagocontrol.designsystem.AccountLink
import com.devpaul.pagocontrol.domain.LoginValidation
import com.devpaul.pagocontrol.features.auth.ui.components.AuthField
import com.devpaul.pagocontrol.features.auth.ui.components.AuthHeading
import com.devpaul.pagocontrol.features.auth.ui.components.AuthLayout
import com.devpaul.pagocontrol.features.auth.ui.components.AuthPrimaryButton

@Composable
fun RegisterScreen(
    state: RegisterUiState, onIntent: (RegisterUiIntent) -> Unit, onLogin: () -> Unit,
    themeIndex: Int = 0, onThemeSelected: (Int) -> Unit = {},
) {
    AuthLayout(onBack = onLogin, themeIndex = themeIndex, onThemeSelected = onThemeSelected, showThemeSelector = false) {
        AuthHeading(
            stringResource(R.string.flow_register_title),
            stringResource(R.string.flow_register_description)
        )
        if (state.completed) {
            Text(stringResource(R.string.flow_register_success))
            AuthPrimaryButton(
                text = stringResource(R.string.flow_back_login),
                loading = false,
                onClick = onLogin
            )
        } else {
            AuthField(
                value = state.name,
                onValueChange = { onIntent(RegisterUiIntent.NameChanged(it)) },
                label = stringResource(R.string.flow_name),
                error = state.validationAttempted && state.name.trim().length < 2,
                enabled = !state.loading,
            )
            AuthField(
                value = state.email,
                onValueChange = { onIntent(RegisterUiIntent.EmailChanged(it)) },
                label = stringResource(R.string.flow_email),
                error = state.validationAttempted && !state.email.trim()
                    .matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")),
                enabled = !state.loading,
                keyboardType = KeyboardType.Email,
            )
            AuthField(
                value = state.password,
                onValueChange = { onIntent(RegisterUiIntent.PasswordChanged(it)) },
                label = stringResource(R.string.flow_password),
                error = state.validationAttempted && !LoginValidation.validPassword(state.password),
                enabled = !state.loading,
                password = true,
                visible = state.passwordVisible,
                onToggleVisibility = { onIntent(RegisterUiIntent.TogglePassword) },
                onSubmit = { onIntent(RegisterUiIntent.Submit) },
            )
            state.error?.let { error ->
                Text(
                    stringResource(
                        when (error) {
                            RegisterError.InvalidInput -> R.string.flow_register_invalid
                            RegisterError.Network -> R.string.flow_network_error
                            RegisterError.Unavailable -> R.string.flow_unavailable
                            RegisterError.EmailAlreadyInUse -> R.string.flow_email_in_use
                            RegisterError.TooManyRequests -> R.string.flow_too_many_requests
                            RegisterError.ProfileIncomplete -> R.string.flow_profile_incomplete
                        }
                    ), color = MaterialTheme.colorScheme.error
                )
            }
            AuthPrimaryButton(
                text = stringResource(R.string.flow_create_account),
                loading = state.loading
            ) { onIntent(RegisterUiIntent.Submit) }
            AccountLink(
                text = stringResource(R.string.flow_already_account),
                action = stringResource(R.string.flow_login_button),
                actionSpacing = 6.sp,
                onClick = onLogin,
                enabled = !state.loading,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterLightPreview() {
    PagoControlTheme(false) {
        RegisterScreen(
            state = RegisterUiState(),
            onIntent = {},
            onLogin = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterDarkPreview() {
    PagoControlTheme(true) {
        RegisterScreen(
            state = RegisterUiState(),
            onIntent = {},
            onLogin = {})
    }
}
