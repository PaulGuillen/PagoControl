package com.devpaul.pagocontrol

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.features.auth.BuildConfig as AuthBuildConfig
import com.devpaul.pagocontrol.features.auth.R as AuthResources
import com.devpaul.pagocontrol.features.onboarding.R as OnboardingResources
import com.devpaul.pagocontrol.session.AuthRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class AccountScreensFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()
    @Before
    fun requireEmulators() {
        if (Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                compose.activity.packageName, Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        assumeTrue(
            "Requires Firebase emulators",
            AuthBuildConfig.FIREBASE_EMULATOR_HOST.isNotBlank()
        )
        compose.activity.getSharedPreferences("auth_attempt_limits", Context.MODE_PRIVATE).edit()
            .clear().commit()
        runBlocking { GlobalContext.get().get<AuthRepository>().signOut() }
    }

    @Test
    fun registerAndRecoveryValidateAndReturnToLogin() {
        val testEmail = "account-${System.nanoTime()}@example.com"
        val activity = compose.activity
        val skip = activity.getString(OnboardingResources.string.onboarding_skip)
        val loginTitle = activity.getString(AuthResources.string.flow_login_title)
        compose.waitUntil(10_000) {
            runCatching {
                compose.onNodeWithText(skip).isDisplayed() || compose.onNodeWithText(loginTitle).isDisplayed()
            }.getOrDefault(false)
        }
        if (compose.onNodeWithText(skip).isDisplayed()) compose.onNodeWithText(skip).performClick()
        compose.waitUntil(10_000) { compose.onNodeWithText(loginTitle).isDisplayed() }

        compose.onNodeWithText(activity.getString(AuthResources.string.flow_register_link))
            .performScrollTo().performClick()
        compose.onNodeWithText(activity.getString(AuthResources.string.flow_create_account))
            .performScrollTo().performClick()
        compose.onNodeWithText(activity.getString(AuthResources.string.flow_register_invalid))
            .performScrollTo().assertIsDisplayed()
        compose.onNode(hasText(activity.getString(AuthResources.string.flow_name)) and hasSetTextAction())
            .performScrollTo().performTextInput("Paul Demo")
        compose.onNode(hasText(activity.getString(AuthResources.string.flow_email)) and hasSetTextAction())
            .performScrollTo().performTextInput(testEmail)
        compose.onNode(hasText(activity.getString(AuthResources.string.flow_password)) and hasSetTextAction())
            .performScrollTo().performTextInput("Password123")
        compose.onNodeWithText(activity.getString(AuthResources.string.flow_create_account))
            .performScrollTo().performClick()
        waitForHome()
        runBlocking { GlobalContext.get().get<AuthRepository>().signOut() }
        compose.waitUntil(5_000) { compose.onNodeWithText(loginTitle).isDisplayed() }

        compose.onNodeWithText(activity.getString(AuthResources.string.flow_forgot_link))
            .performScrollTo().performClick()
        compose.onNodeWithText(activity.getString(AuthResources.string.flow_send_instructions))
            .performScrollTo().performClick()
        compose.onNodeWithText(activity.getString(AuthResources.string.flow_email_invalid))
            .performScrollTo().assertIsDisplayed()
        compose.onNode(hasContentDescription(activity.getString(AuthResources.string.flow_email)) and hasSetTextAction())
            .performScrollTo().performTextInput(testEmail)
        compose.onNodeWithText(activity.getString(AuthResources.string.flow_send_instructions))
            .performScrollTo().performClick()
        val recoverySuccess = activity.getString(AuthResources.string.flow_forgot_success)
        compose.waitUntil(10_000) { compose.onNodeWithText(recoverySuccess).isDisplayed() }
        compose.onNodeWithContentDescription("Volver").performScrollTo().performClick()
        compose.onNodeWithText(loginTitle).performScrollTo().assertIsDisplayed()
    }

    private fun waitForHome() {
        compose.waitUntil(15_000) {
            runCatching {
                // The first visit shows a modal guide before the navigation tabs.
                if (compose.onNodeWithText("Cancelar").isDisplayed()) {
                    compose.onNodeWithText("Cancelar").performClick()
                }
                compose.onNodeWithText("Perfil").isDisplayed()
            }.getOrDefault(false)
        }
    }

}
