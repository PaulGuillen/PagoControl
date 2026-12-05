package com.devpaul.pagocontrol.features.auth.domain.validation

import com.devpaul.pagocontrol.domain.LoginValidation
import com.devpaul.pagocontrol.features.auth.domain.exception.AuthError
import com.devpaul.pagocontrol.features.auth.domain.exception.AuthException

internal const val MIN_PASSWORD_LENGTH = LoginValidation.MIN_PASSWORD_LENGTH

internal fun validateEmail(email: String) {
    if (!LoginValidation.validEmail(email)) {
        throw AuthException(AuthError.INVALID_EMAIL)
    }
}
