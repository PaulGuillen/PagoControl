package com.devpaul.pagocontrol

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.domain.*
import com.devpaul.pagocontrol.features.splash.ui.splash.*
import com.devpaul.pagocontrol.features.onboarding.ui.onboarding.*
import com.devpaul.pagocontrol.features.auth.ui.login.*
import com.devpaul.pagocontrol.features.auth.ui.register.*
import com.devpaul.pagocontrol.features.auth.ui.forgotpassword.*
import com.devpaul.pagocontrol.features.home.ui.home.*
import com.devpaul.pagocontrol.features.home.ui.home.model.*
import com.devpaul.pagocontrol.features.home.domain.entity.*
import com.devpaul.pagocontrol.features.movements.ui.movements.*
import com.devpaul.pagocontrol.features.reports.ui.reports.*
import com.devpaul.pagocontrol.features.profile.ui.profile.*
import com.devpaul.pagocontrol.features.profile.ui.support.ProfileSupportScreen
import java.io.File
import java.time.*
import org.junit.Rule
import org.junit.Test

/** Documentation captures using synthetic data; run only on a dedicated emulator. */
class ReadmeScreenshotsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun captureFlows() {
        val date = LocalDate.now()
        val postedAt = date.atTime(10, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val records = listOf(
            RecordedMovement("1", "Ana Torres", "Yape", "com.bcp.innovacxion.yapeapp", 8500, postedAt, "Confirmación de Pago", "Ana Torres te envió un pago por S/ 85.00"),
            RecordedMovement("2", "Luis Pérez", "Plin", "pe.com.interbank.mobilebanking", 12000, postedAt - 3600000, "Pago recibido", "Recibiste S/ 120.00"),
            RecordedMovement("3", "Compra de supermercado", "BCP", "com.google.android.gm", -6500, postedAt - 86400000, "Compra con tarjeta", "Compra por S/ 65.00"),
            RecordedMovement("4", "Transferencia recibida", "BCP", "com.google.android.gm", 25000, postedAt, "Transferencia recibida", "Recibiste S/ 250.00"),
        )
        val movements = records.map { Movement(it.id, it.title, "Hoy · 10:30", it.source, it.amountCents, packageName = it.packageName, postedAt = it.postedAt) }
        val dashboard = Dashboard(20500, 20500, 0, 2, 0, listOf(0, 8500, 0, 12000, 0, 0, 0), listOf(20500, 0, 0, 0, 0), movements.take(2))
        val gmail = Dashboard(18500, 25000, -6500, 1, 1, listOf(0, 0, 0, 0, 18500, 0, 0), listOf(18500, 0, 0, 0, 0), movements.drop(2))
        val history = records.map { HistoryMovement(it.id, it.title, "10:30", it.source, it.amountCents,
            if (it.packageName == "com.google.android.gm") MovementChannel.Gmail else MovementChannel.Wallet,
            date, LocalTime.of(10, 30), it.packageName, it.notificationTitle, it.notificationText) }
        val reportState = ReportsUiState(referenceDate = date, movements = records, loading = false,
            settings = ReportSettings(expenses = listOf(ManualExpense("netflix", "Netflix", 4490, date.toString(), "BCP", ExpenseCategory.Subscriptions))))
        var screen by mutableStateOf("splash")
        var dark by mutableStateOf(false)
        val screens = listOf("splash", "onboarding-1", "onboarding-2", "onboarding-3", "login", "registro", "recuperar",
            "inicio-billeteras", "inicio-correo", "guia", "movimientos", "historial", "editar-movimiento", "reportes",
            "perfil", "apariencia", "ayuda", "privacidad", "reportes-categorias", "reportes-canales", "suscripciones", "reporte-detalle", "reporte-mes", "recuperar-enviado", "excluidos")
        compose.setContent {
            key(screen, dark) {
                PagoControlTheme(dark) {
                    when (screen) {
                        "splash" -> SplashScreen(SplashUiState(), {})
                        "onboarding-1", "onboarding-2", "onboarding-3" -> OnboardingScreen(OnboardingUiState(page = screen.last().digitToInt() - 1), {})
                        "login" -> LoginScreen(LoginUiState(), {}, if (dark) 2 else 1, {})
                        "registro" -> RegisterScreen(RegisterUiState(), {}, {})
                        "recuperar", "recuperar-enviado" -> ForgotPasswordScreen(ForgotPasswordUiState(completed = screen == "recuperar-enviado", email = if (screen == "recuperar-enviado") "paul@example.com" else ""), {}, {})
                        "inicio-billeteras", "inicio-correo", "guia" -> HomeScreen(
                            HomeUiState(content = HomeContent.Ready(dashboard), gmailContent = HomeContent.Ready(gmail),
                                section = if (screen == "inicio-correo") HomeSection.Mail else HomeSection.Wallets,
                                gmailMonitoring = true, notificationSources = listOf("com.bcp.innovacxion.yapeapp"),
                                guideStep = if (screen == "guia") 0 else null),
                            "Paul", {}, if (dark) 2 else 1, {}, notificationAccessGranted = true)
                        "movimientos", "historial", "editar-movimiento", "excluidos" -> MovementsScreen(
                            MovementsUiState(showExcluded = screen == "excluidos", movements = if (screen == "excluidos") history.take(1).map { it.copy(excluded = true) } else history, month = YearMonth.from(date), referenceDate = date, loading = false,
                                showAll = screen == "historial", reviewing = if (screen == "editar-movimiento") history.first() else null), {}, {})
                        "reportes", "reportes-categorias", "reportes-canales", "suscripciones", "reporte-detalle", "reporte-mes" -> ReportsScreen(reportState.copy(customDialog = screen == "reporte-mes"), {}, {}, {}, {})
                        "perfil", "apariencia" -> ProfileScreen(ProfileUiState(name = "Paul Guillen", email = "paul@example.com", loading = false,
                            dialog = if (screen == "apariencia") ProfileDialog.Appearance else null),
                            if (dark) 2 else 1, "1.0", {}, {}, {}, {}, {}, {})
                        "ayuda", "privacidad" -> ProfileSupportScreen(screen == "privacidad", {})
                    }
                }
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.getExternalFilesDir(null), "readme-screenshots").apply { mkdirs() }
        for (night in listOf(false, true)) {
            for (name in screens) {
                compose.runOnIdle {
                    dark = night
                    screen = name
                    WindowCompat.getInsetsController(compose.activity.window, compose.activity.window.decorView).apply {
                        isAppearanceLightStatusBars = !night
                        isAppearanceLightNavigationBars = !night
                    }
                }
                compose.waitForIdle()
                when (name) {
                    "reportes-categorias" -> compose.onNodeWithText("Categorías").performScrollTo().performClick()
                    "reportes-canales" -> compose.onNodeWithText("Bancos y billeteras").performScrollTo().performClick()
                    "reporte-detalle" -> compose.onAllNodesWithText("Ver detalle")[0].performScrollTo().performClick()
                    "suscripciones" -> {
                        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Suscripciones"))
                        compose.onNodeWithText("Suscripciones").performClick()
                    }
                }
                compose.waitForIdle()
                save(directory, "$name-${if (night) "oscuro" else "claro"}")
            }
        }
    }

    private fun save(directory: File, name: String) {
        // Compose can be idle before SurfaceFlinger has committed a new window or dialog.
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        android.os.SystemClock.sleep(500)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        try {
            File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally { bitmap.recycle() }
    }
}
