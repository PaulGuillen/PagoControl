package com.devpaul.pagocontrol.features.home.ui.home.util

fun homeGuideScrollIndex(mail: Boolean, step: Int, access: Boolean, pending: Boolean): Int {
    val keys = buildList {
        add("home-header")
        add("home-greeting")
        add("monitoring-privacy")
        if (!access) add("notification-access")
        add("home-sections")
        add("home-summary")
        if (mail) add("home-mail-totals")
        add("home-sources")
        if (pending) add("home-pending")
        add("home-chart")
        add("home-recent")
    }
    val key = when (step) {
        0 -> if (access) "home-summary" else "notification-access"
        1 -> "home-sources"
        2 -> "home-chart"
        else -> "home-recent"
    }
    return keys.indexOf(key)
}
