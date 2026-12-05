package com.devpaul.pagocontrol.features.auth.ui.register

sealed interface RegisterUiIntent {
    data class NameChanged(val value: String) : RegisterUiIntent
    data class EmailChanged(val value: String) : RegisterUiIntent
    data class PasswordChanged(val value: String) : RegisterUiIntent
    data object TogglePassword : RegisterUiIntent
    data object Submit : RegisterUiIntent
    data object ClearError : RegisterUiIntent
}
