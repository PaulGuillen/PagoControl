package com.devpaul.pagocontrol.ui

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics

fun openPlayStore(context: Context) {
    val appPackageName = context.packageName

    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, "market://details?id=$appPackageName".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (error: Exception) {
        AppAnalytics.error("open_play_store", error)
        context.startActivity(
            Intent(
                Intent.ACTION_VIEW,
                "https://play.google.com/store/apps/details?id=$appPackageName".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
