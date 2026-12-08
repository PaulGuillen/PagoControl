package com.devpaul.pagocontrol

import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.features.home.domain.entity.Dashboard
import com.devpaul.pagocontrol.features.home.domain.entity.Movement
import com.devpaul.pagocontrol.features.home.ui.home.HomeScreen
import com.devpaul.pagocontrol.features.home.ui.home.HomeUiIntent
import com.devpaul.pagocontrol.features.home.ui.home.HomeUiState
import com.devpaul.pagocontrol.features.home.ui.home.model.HomeContent
import com.devpaul.pagocontrol.features.home.ui.home.model.HomeSection
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Collections
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class CoachmarkPerformanceTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun measureBothGuidesWithWeeklyAndMonthlyCharts() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("coachmarkPerf") == "true" && Build.VERSION.SDK_INT >= 31)
        val phase = args.getString("phase").takeIf { it == "before" || it == "after" } ?: "sample"
        val today = LocalDate.now()
        val movements = (0 until 1000).map { index ->
            Movement(
                "synthetic-$index", "Test", "", "Test", if (index % 3 == 0) -100 else 200,
                postedAt = today.minusDays((index % 90).toLong())
                    .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            )
        }
        val dashboard = Dashboard(100, 200, 100, 1, 1, List(7) { 100 }, List(12) { 100 }, movements)
        var state by mutableStateOf(
            HomeUiState(
                content = HomeContent.Ready(dashboard),
                gmailContent = HomeContent.Ready(dashboard),
                chartMonth = YearMonth.now().minusMonths(1)
            )
        )
        instrumentation.runOnMainSync {
            compose.activity.setShowWhenLocked(true)
            compose.activity.setTurnScreenOn(true)
            compose.activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        compose.setContent {
            PagoControlTheme(false) {
                HomeScreen(state, "Test", { intent ->
                    when (intent) {
                        HomeUiIntent.DismissGuide -> state = state.copy(guideStep = null)
                        HomeUiIntent.NextGuideStep -> state =
                            state.copy(guideStep = state.guideStep?.plus(1)?.takeIf { it < 4 })

                        else -> Unit
                    }
                }, 1, {}, notificationAccessGranted = true, monitoringConsent = true)
            }
        }
        compose.waitForIdle()
        val thread = HandlerThread("CoachmarkFrames").apply { start() }
        val samples = Collections.synchronizedList(mutableListOf<Pair<Long, Long>>())
        val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            samples += metrics.getMetric(FrameMetrics.TOTAL_DURATION) to metrics.getMetric(
                FrameMetrics.DEADLINE
            )
        }
        instrumentation.runOnMainSync {
            compose.activity.window.addOnFrameMetricsAvailableListener(
                listener,
                Handler(thread.looper)
            )
        }
        val lines =
            mutableListOf("phase,section,monthly,step,frames,over_deadline,total_work_ms,p95_ms,recomposition_commits")
        try {
            for (section in HomeSection.entries) for (monthly in listOf(false, true)) {
                for (step in 0..3) {
                    samples.clear()
                    val changes = Recomposer.runningRecomposers.value.sumOf { it.changeCount }
                    compose.runOnIdle {
                        state = state.copy(section = section, monthly = monthly, guideStep = step)
                    }
                    compose.onNodeWithTag("home-guide-overlay").assertIsDisplayed()
                    compose.waitForIdle()
                    SystemClock.sleep(400)
                    val frames = synchronized(samples) { samples.toList() }
                    assertTrue(
                        "No frames captured for $section/$monthly/$step",
                        frames.isNotEmpty()
                    )
                    val durations = frames.map { it.first }.sorted()
                    val p95 = durations[((durations.size - 1) * 0.95).toInt()] / 1_000_000.0
                    val over = frames.count { it.second > 0 && it.first > it.second }
                    val commits =
                        Recomposer.runningRecomposers.value.sumOf { it.changeCount } - changes
                    lines += "$phase,$section,$monthly,$step,${frames.size},$over,${durations.sum() / 1_000_000.0},$p95,$commits"
                }
            }
        } finally {
            instrumentation.runOnMainSync {
                compose.activity.window.removeOnFrameMetricsAvailableListener(
                    listener
                )
            }
            thread.quitSafely()
            instrumentation.targetContext.cacheDir.resolve("coachmark-perf-$phase.csv")
                .writeText(lines.joinToString("\n"))
        }
    }
}
