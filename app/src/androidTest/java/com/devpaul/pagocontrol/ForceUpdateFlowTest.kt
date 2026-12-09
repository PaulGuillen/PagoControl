package com.devpaul.pagocontrol

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises a previously confirmed Play requirement without needing a published update. */
@RunWith(AndroidJUnit4::class)
class ForceUpdateFlowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences = context.getSharedPreferences("play_update_requirement", Context.MODE_PRIVATE)
    private var originalRequirement = 0
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before fun seedConfirmedRequirement() {
        originalRequirement = preferences.getInt("version", 0)
        preferences.edit().putInt("version", BuildConfig.VERSION_CODE + 1).commit()
    }

    @After fun restoreRequirement() {
        scenario?.close()
        preferences.edit().putInt("version", originalRequirement).commit()
    }

    @Test fun mandatoryScreenReplacesNavigationAndSurvivesRecreation() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        assertBlocked()
        scenario?.recreate()
        assertBlocked()
    }

    private fun assertBlocked() {
        compose.waitUntil(15_000) {
            compose.onAllNodes(hasText(context.getString(R.string.update_action)))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(context.getString(R.string.update_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.update_action)).assertIsDisplayed()
        compose.onNodeWithText("Movimientos").assertDoesNotExist()
        compose.onNodeWithText("Perfil").assertDoesNotExist()
    }
}
