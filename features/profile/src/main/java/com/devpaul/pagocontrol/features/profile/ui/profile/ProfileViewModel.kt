package com.devpaul.pagocontrol.features.profile.ui.profile

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import androidx.lifecycle.viewModelScope
import com.devpaul.pagocontrol.domain.ProfileRepository
import com.devpaul.pagocontrol.domain.ProfilePreferences
import com.devpaul.pagocontrol.platform.BaseViewModel
import com.devpaul.pagocontrol.session.AuthRepository
import com.devpaul.pagocontrol.session.AccountResult
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class ProfileViewModel(
    private val profile: ProfileRepository,
    private val auth: AuthRepository,
) : BaseViewModel<ProfileUiState>(ProfileUiState(emailEditable = auth.isDemo)) {
    private val user = auth.session.value
    private var observing: Job? = null
    private var savedPreferences = ProfilePreferences()

    init {
        observe()
    }

    fun onIntent(intent: ProfileUiIntent) {
        val analyticsAction = when (intent) {
            is ProfileUiIntent.Open -> "profile_open"
            is ProfileUiIntent.Name -> null
            is ProfileUiIntent.Email -> null
            is ProfileUiIntent.Notifications -> "profile_notifications"
            is ProfileUiIntent.Stars -> null
            is ProfileUiIntent.Comment -> null
            ProfileUiIntent.SaveIdentity -> "profile_save_identity"
            ProfileUiIntent.SaveRating -> "profile_save_rating"
            ProfileUiIntent.Dismiss -> "profile_dismiss"
            ProfileUiIntent.Upcoming -> "profile_upcoming"
            ProfileUiIntent.Retry -> "profile_retry"
        }
        analyticsAction?.let(AppAnalytics::click)

        if (state.value.saving) return
        when (intent) {
            is ProfileUiIntent.Open -> updateState {
                it.copy(
                    dialog = intent.dialog, draftName = it.name, draftEmail = it.email,
                    stars = if (intent.dialog == ProfileDialog.Rating) savedPreferences.rating else it.stars,
                    comment = if (intent.dialog == ProfileDialog.Rating) savedPreferences.ratingComment else it.comment,
                )
            }

            is ProfileUiIntent.Name -> updateState { it.copy(draftName = intent.value.take(80)) }
            is ProfileUiIntent.Email -> updateState { it.copy(draftEmail = intent.value.take(254)) }
            is ProfileUiIntent.Stars -> if (intent.value in 1..5) updateState { it.copy(stars = intent.value) }
            is ProfileUiIntent.Comment -> updateState { it.copy(comment = intent.value.take(500)) }
            is ProfileUiIntent.Notifications -> user?.let { current ->
                save("profile_notifications") {
                    profile.setNotifications(current.id, intent.enabled)
                    true
                }
            }

            ProfileUiIntent.SaveIdentity -> {
                val current = user ?: return
                val snapshot = state.value
                if (snapshot.canSaveIdentity && snapshot.dialog == ProfileDialog.Edit) save("profile_identity") {
                    if (auth.isDemo) {
                        profile.saveIdentity(current.id, snapshot.draftName.trim(), snapshot.draftEmail.trim())
                        true
                    } else auth.updateName(snapshot.draftName.trim()) == AccountResult.Success
                }
            }

            ProfileUiIntent.SaveRating -> {
                val current = user ?: return
                val snapshot = state.value
                if (snapshot.stars in 1..5 && snapshot.dialog == ProfileDialog.Rating) save(
                    "profile_rating", ProfileNotice.SavedRating
                ) {
                    profile.saveRating(current.id, snapshot.stars, snapshot.comment)
                    true
                }
            }

            ProfileUiIntent.Dismiss -> updateState { it.copy(dialog = null, notice = null) }
            ProfileUiIntent.Upcoming -> updateState { it.copy(notice = ProfileNotice.Upcoming) }
            ProfileUiIntent.Retry -> observe()
        }
    }

    private fun observe() {
        observing?.cancel()
        val current = user ?: run { updateState { it.copy(loading = false) }; return }
        updateState { it.copy(loading = true, notice = null) }
        observing = viewModelScope.launch {
            try {
                combine(
                    profile.observe(current.id),
                    auth.session
                ) { preferences, authenticated -> preferences to authenticated }.collect { (preferences, authenticated) ->
                    savedPreferences = preferences
                    updateState {
                        it.copy(
                            name = if (auth.isDemo) preferences.name
                                ?: current.name else authenticated?.name.orEmpty(),
                            email = if (auth.isDemo) preferences.email
                                ?: current.email else authenticated?.email.orEmpty(),
                            notificationsEnabled = preferences.notificationsEnabled,
                            stars = if (it.dialog == ProfileDialog.Rating) it.stars else preferences.rating,
                            comment = if (it.dialog == ProfileDialog.Rating) it.comment else preferences.ratingComment,
                            loading = false,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppAnalytics.error("profile_observe", error)
                updateState { it.copy(loading = false, notice = ProfileNotice.LoadError) }
            }
        }
    }

    private fun save(operationName: String, notice: ProfileNotice? = null, operation: suspend () -> Boolean) {
        updateState { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                if (!operation()) {
                    // Authentication already reported the rejected update.
                    AppAnalytics.outcome(operationName, "rejected")
                    updateState { it.copy(notice = ProfileNotice.SaveError) }
                    return@launch
                }
                AppAnalytics.outcome(operationName, "success")
                updateState { it.copy(dialog = null, notice = notice) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppAnalytics.error(operationName, error)
                updateState { it.copy(notice = ProfileNotice.SaveError) }
            } finally {
                updateState { it.copy(saving = false) }
            }
        }
    }
}
