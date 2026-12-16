package com.devpaul.pagocontrol.notifications

/** Prefer expanded content, but some devices provide it as an empty string. */
internal fun notificationText(bigText: CharSequence?, text: CharSequence?, lines: Array<out CharSequence>?): String =
    sequenceOf(bigText?.toString(), text?.toString(), lines?.joinToString("\n"))
        .firstOrNull { !it.isNullOrBlank() }.orEmpty().take(1000)
