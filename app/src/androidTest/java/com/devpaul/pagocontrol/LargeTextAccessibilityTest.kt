package com.devpaul.pagocontrol

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.devpaul.pagocontrol.designsystem.*
import com.devpaul.pagocontrol.features.onboarding.ui.onboarding.*
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.YearMonth

@RunWith(Parameterized::class)
class LargeTextAccessibilityTest(private val scale: Float) {
    companion object {
        @JvmStatic @Parameterized.Parameters(name = "fontScale={0}")
        fun scales() = listOf(arrayOf(1f), arrayOf(1.5f), arrayOf(2f))
    }
    @get:Rule val compose = createComposeRule()

    @Test fun navigationAndMonthKeepTheirFullLabels() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                PagoControlTheme(false) {
                    Column(Modifier.width(320.dp)) {
                        PagoMonthSelector(YearMonth.of(2026, 9), {})
                        PagoDock(false, {}, {})
                    }
                }
            }
        }
        assertVisibleTextFits()
    }

    @Test fun onboardingActionRemainsReadableAndReachable() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                PagoControlTheme(false) {
                    Box(Modifier.width(320.dp).height(568.dp)) {
                        OnboardingScreen(OnboardingUiState(page = 2)) {}
                    }
                }
            }
        }
        compose.onNodeWithText("Comenzar ahora").performScrollTo().assertIsDisplayed()
        assertVisibleTextFits()
    }

    private fun assertVisibleTextFits() {
        compose.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            results.forEach { result ->
                assertFalse("Text clipped at $scale: ${result.layoutInput.text} size=${result.size} paragraph=${result.multiParagraph.width}x${result.multiParagraph.height} lines=${result.lineCount}", result.didOverflowHeight || (0 until result.lineCount).any { line ->
                    result.isLineEllipsized(line) || result.getLineRight(line) - result.getLineLeft(line) > result.size.width + 1f
                })
            }
        }
    }
}
