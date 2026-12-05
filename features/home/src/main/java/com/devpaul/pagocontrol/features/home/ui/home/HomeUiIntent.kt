package com.devpaul.pagocontrol.features.home.ui.home

import java.time.YearMonth
import com.devpaul.pagocontrol.features.home.ui.home.model.HomeSection

sealed interface HomeUiIntent {
    data object RefreshDate : HomeUiIntent
    data object ShowGuide : HomeUiIntent
    data object NextGuideStep : HomeUiIntent
    data object PreviousGuideStep : HomeUiIntent
    data object DismissGuide : HomeUiIntent
    data class SelectSection(val section: HomeSection) : HomeUiIntent
    data object Retry : HomeUiIntent
    data class SelectPeriod(val monthly: Boolean) : HomeUiIntent
    data class SelectWeek(val start: java.time.LocalDate) : HomeUiIntent
    data class SelectMonth(val month: YearMonth) : HomeUiIntent
    data class SelectBar(val index: Int) : HomeUiIntent
    data object SignOut : HomeUiIntent
    data class SetNotificationSource(val packageName: String, val enabled: Boolean) : HomeUiIntent
    data class ConfirmPayment(val id: String, val amountCents: Long, val mail: Boolean = false) :
        HomeUiIntent

    data class OwnTransfer(val id: String, val amountCents: Long, val mail: Boolean = false) :
        HomeUiIntent

    data class DiscardNotification(val id: String, val mail: Boolean = false) : HomeUiIntent
    data class SetGmailMonitoring(val enabled: Boolean) : HomeUiIntent
    data class DeleteMovement(val id: String, val mail: Boolean = false) : HomeUiIntent
}
