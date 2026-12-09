package com.devpaul.pagocontrol

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.features.auth.BuildConfig as AuthBuildConfig
import com.devpaul.pagocontrol.features.auth.R as AuthResources
import com.devpaul.pagocontrol.features.movements.R as MovementResources
import com.devpaul.pagocontrol.features.onboarding.R as OnboardingResources
import com.devpaul.pagocontrol.features.reports.R as ReportResources
import com.devpaul.pagocontrol.session.AccountRepository
import com.devpaul.pagocontrol.session.AccountResult
import com.devpaul.pagocontrol.session.AuthRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class AuthHomeFlowTest {
    private val testEmail = "flow-${System.nanoTime()}@example.com"
    private val testPassword = "TestPassword123!"
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun enterLogin() {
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
        runBlocking {
            val auth = GlobalContext.get().get<AuthRepository>()
            auth.signOut()
            assertEquals(
                AccountResult.Success,
                GlobalContext.get().get<AccountRepository>()
                    .register("Carlos", testEmail, testPassword)
            )
            auth.signOut()
        }
        val loginLabel = compose.activity.getString(AuthResources.string.flow_login_title)
        val skipLabel = compose.activity.getString(OnboardingResources.string.onboarding_skip)
        compose.waitUntil(10_000) {
            runCatching {
                if (compose.onNodeWithText(skipLabel).isDisplayed()) compose.onNodeWithText(skipLabel).performClick()
                compose.onNodeWithText(loginLabel).isDisplayed()
            }.getOrDefault(false)
        }
    }

    @Test
    fun loginThemeRecreationAndMovements() {
        compose.onNodeWithText(compose.activity.getString(AuthResources.string.flow_email))
            .performScrollTo().performTextInput(testEmail)
        compose.onNodeWithText(compose.activity.getString(AuthResources.string.flow_password))
            .performScrollTo().performTextInput(testPassword)
        compose.onNodeWithText(compose.activity.getString(AuthResources.string.flow_login_button))
            .performScrollTo().performClick()
        waitForHome()
        compose.onNodeWithText("Perfil").assertIsDisplayed()
        listOf("Inicio", "Movimientos", "Reportes", "Perfil").forEach { tab ->
            compose.onNode(hasText(tab) and hasClickAction()).performClick()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.onNodeWithText(compose.activity.getString(R.string.logout_confirmation_title))
                .assertIsDisplayed()
            compose.onNodeWithText(compose.activity.getString(R.string.logout_confirmation_cancel))
                .performClick()
        }
        compose.onNodeWithText("Inicio").performClick()
        compose.onNodeWithContentDescription("Cambiar apariencia").assertDoesNotExist()
        compose.onNodeWithContentDescription("Cerrar sesión").assertDoesNotExist()
        compose.onNodeWithText("Movimientos").performClick()
        compose.onNodeWithText(compose.activity.getString(MovementResources.string.empty)).assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(compose.activity.getString(MovementResources.string.empty)).assertIsDisplayed()
        compose.onNodeWithText("Reportes").performClick()
        compose.onNodeWithText(compose.activity.getString(ReportResources.string.reports_title)).assertIsDisplayed()
        compose.onNodeWithText(compose.activity.getString(ReportResources.string.reports_empty)).assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(compose.activity.getString(ReportResources.string.reports_title)).assertIsDisplayed()
        compose.onNodeWithText("Perfil").performClick()
        compose.onNodeWithText("Mi perfil").assertIsDisplayed()
        compose.onNodeWithText("Editar").performClick()
        compose.onNodeWithText("Nombre").performTextReplacement("Carlos Perfil")
        compose.onNodeWithText("Guardar").performClick()
        compose.waitUntil(10_000) {
            !compose.onNodeWithText("Editar perfil").isDisplayed() &&
                compose.onNodeWithText("Carlos Perfil").isDisplayed()
        }
        compose.onNodeWithText("Carlos Perfil").assertIsDisplayed()
        compose.onNodeWithText("Plan Free").assertDoesNotExist()
        compose.onNodeWithText("Apariencia").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Claro").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("Claro").onLast().performClick()
        compose.onNodeWithText("Notificaciones", useUnmergedTree = true).performScrollTo()
        val before = compose.onAllNodes(isToggleable()).onFirst()
            .fetchSemanticsNode().config[SemanticsProperties.ToggleableState]
        compose.onAllNodes(isToggleable()).onFirst().performClick()
        compose.waitForIdle()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Notificaciones", useUnmergedTree = true).performScrollTo()
        compose.onAllNodes(isToggleable()).onFirst().assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.ToggleableState,
                if (before == ToggleableState.On) ToggleableState.Off else ToggleableState.On
            ),
        )
        compose.onAllNodes(isToggleable()).onFirst().performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Centro de ayuda"))
        compose.onNodeWithText("Centro de ayuda").performClick()
        compose.onNodeWithText("¿Cómo podemos ayudarte?").assertIsDisplayed()
        compose.onNodeWithText("¿Cómo encuentro un movimiento?").performScrollTo().performClick()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Privacidad"))
        compose.onNodeWithText("Privacidad").performClick()
        compose.onNodeWithText("Tu información, con claridad").assertIsDisplayed()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Calificar PagoControl"))
        compose.onNodeWithText("Calificar PagoControl").performClick()
        compose.onNodeWithContentDescription("4 / 5 estrellas").performClick()
        compose.onNodeWithText("Comentario (opcional)").performTextInput("Muy útil")
        compose.onNodeWithText("Guardar valoración").performClick()
        compose.onNodeWithText("¡Gracias por tu opinión! Tu valoración se guardó en este dispositivo.")
            .assertIsDisplayed()
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Cerrar sesión"))
        compose.onNodeWithText("Cerrar sesión").performClick()
        compose.onAllNodesWithText("Cerrar sesión").onLast().performClick()
        compose.waitUntil(5_000) {
            compose.onNodeWithText(compose.activity.getString(AuthResources.string.flow_login_button))
                .isDisplayed()
        }
    }

    @Test
    fun backConfirmationSignsOutAndReturnsToLogin() {
        compose.onNodeWithText(compose.activity.getString(AuthResources.string.flow_email))
            .performScrollTo().performTextInput(testEmail)
        compose.onNodeWithText(compose.activity.getString(AuthResources.string.flow_password))
            .performScrollTo().performTextInput(testPassword)
        compose.onNodeWithText(compose.activity.getString(AuthResources.string.flow_login_button))
            .performScrollTo().performClick()
        waitForHome()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText(compose.activity.getString(R.string.logout_confirmation_confirm))
            .performClick()
        compose.waitUntil(5_000) {
            compose.onNodeWithText(compose.activity.getString(AuthResources.string.flow_login_button))
                .isDisplayed()
        }
        assertEquals(null, GlobalContext.get().get<AuthRepository>().session.value)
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
