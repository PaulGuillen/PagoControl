package com.devpaul.pagocontrol.domain

object LoginValidation {
    const val MIN_PASSWORD_LENGTH = 6
    fun validEmail(email: String): Boolean =
        email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))

    fun validPassword(password: String): Boolean = password.length >= MIN_PASSWORD_LENGTH
}
