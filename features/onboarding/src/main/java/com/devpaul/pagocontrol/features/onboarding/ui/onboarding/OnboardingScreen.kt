package com.devpaul.pagocontrol.features.onboarding.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devpaul.pagocontrol.designsystem.AccountLink
import com.devpaul.pagocontrol.designsystem.EntryColors
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.features.onboarding.R

@Composable
fun OnboardingScreen(state: OnboardingUiState, onIntent: (OnboardingUiIntent) -> Unit) {
    val scrollState = remember(state.page) { ScrollState(0) }
    BackHandler(enabled = state.page > 0 && !state.saving) { onIntent(OnboardingUiIntent.Back) }
    val titles = listOf(R.string.onboarding_title_1, R.string.onboarding_title_2, R.string.onboarding_title_3)
    val descriptions = listOf(R.string.onboarding_description_1, R.string.onboarding_description_2, R.string.onboarding_description_3)
    val illustrations = listOf(R.drawable.onboarding_cobros, R.drawable.onboarding_privacidad, R.drawable.onboarding_claridad)
    val foreground = if (EntryColors.isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF0F172A)
    val secondary = if (EntryColors.isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF475569)
    val gold = Color(0xFFF4C542)
    Scaffold(
        containerColor = EntryColors.introBackground,
        contentColor = foreground,
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            val availableHeight = maxHeight
            val illustrationSize = (availableHeight * 0.36f).coerceIn(180.dp, 224.dp)
            Column(
                modifier = Modifier.widthIn(max = 448.dp).fillMaxWidth()
                    .verticalScroll(scrollState).heightIn(min = availableHeight)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    val progress = stringResource(R.string.onboarding_progress, state.page + 1)
                    Row(
                        Modifier.weight(1f).semantics { stateDescription = progress },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repeat(3) { index ->
                            Box(Modifier.width(if (index == state.page) 32.dp else 12.dp)
                                .height(6.dp).background(
                                    if (index == state.page) gold else if (EntryColors.isDark) EntryColors.border else Color(0xFFE2E8F0),
                                    CircleShape,
                                ))
                        }
                    }
                    if (state.page < 2) {
                        TextButton(
                            onClick = { onIntent(OnboardingUiIntent.Finish(OnboardingDestination.Login)) },
                            enabled = !state.saving,
                        ) { Text(stringResource(R.string.onboarding_skip), color = secondary, textAlign = TextAlign.Center) }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = (availableHeight - 210.dp).coerceAtLeast(0.dp)).padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Image(
                        painter = painterResource(illustrations[state.page]),
                        contentDescription = null,
                        modifier = Modifier.size(illustrationSize).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit,
                    )
                    Text(
                        text = stringResource(titles[state.page]),
                        modifier = Modifier.padding(top = 24.dp).widthIn(max = 340.dp),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp, lineHeight = 35.sp, fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.7).sp,
                        ),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(descriptions[state.page]),
                        modifier = Modifier.padding(top = 8.dp).widthIn(max = 300.dp),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
                        color = secondary,
                        textAlign = TextAlign.Center,
                    )
                }
                if (state.failed) Text(
                    stringResource(R.string.onboarding_error),
                    modifier = Modifier.padding(bottom = 12.dp),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = { onIntent(OnboardingUiIntent.Next) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    enabled = !state.saving,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = Color.Black),
                ) {
                    if (state.saving) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else {
                        Text(
                            stringResource(if (state.page == 2) R.string.onboarding_start else R.string.onboarding_next),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                        )
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null,
                            modifier = Modifier.padding(start = 8.dp).size(20.dp))
                    }
                }
                AccountLink(
                    text = stringResource(R.string.onboarding_login),
                    action = stringResource(R.string.onboarding_login_action),
                    onClick = { onIntent(OnboardingUiIntent.Finish(OnboardingDestination.Login)) },
                    modifier = Modifier.padding(top = 8.dp),
                    enabled = !state.saving,
                    actionSpacing = 4.sp,
                )
            }
        }
    }
}

@Preview(name = "Cobros", showBackground = true, widthDp = 390, heightDp = 884)
@Composable
private fun CobrosPreview() {
    PagoControlTheme(false) { OnboardingScreen(OnboardingUiState(), {}) }
}

@Preview(name = "Privacidad", showBackground = true, widthDp = 390, heightDp = 884)
@Composable
private fun PrivacidadPreview() {
    PagoControlTheme(false) { OnboardingScreen(OnboardingUiState(page = 1), {}) }
}

@Preview(name = "Claridad", showBackground = true, widthDp = 390, heightDp = 884)
@Composable
private fun ClaridadPreview() {
    PagoControlTheme(false) { OnboardingScreen(OnboardingUiState(page = 2), {}) }
}

@Preview(name = "Privacidad oscuro", showBackground = true, widthDp = 390, heightDp = 884)
@Composable
private fun PrivacidadDarkPreview() {
    PagoControlTheme(true) { OnboardingScreen(OnboardingUiState(page = 1), {}) }
}
