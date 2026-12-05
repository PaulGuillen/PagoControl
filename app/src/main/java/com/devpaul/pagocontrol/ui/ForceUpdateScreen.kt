package com.devpaul.pagocontrol.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devpaul.pagocontrol.BuildConfig
import com.devpaul.pagocontrol.R
import com.devpaul.pagocontrol.designsystem.PagoControlTheme

@Composable
fun ForceUpdateScreen(
    currentVersion: String = BuildConfig.VERSION_NAME,
    requiredVersion: String? = null,
    onOpenStore: () -> Unit,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = ForceUpdateColors(
        background = if (dark) Color(0xFF111410) else Color(0xFFF9FAF0),
        surface = if (dark) Color(0xFF1A1E18) else Color.White,
        title = if (dark) Color(0xFFF1F5F0) else Color(0xFF0F172A),
        description = if (dark) Color(0xFFA8B3A5) else Color(0xFF475569),
        border = if (dark) Color(0xFF2E352B) else Color(0xFFE2E8F0),
        arrow = if (dark) Color(0xFFF4C542) else Color(0xFF0F172A),
    )
    val version = requiredVersion?.takeIf { it.isNotBlank() }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(colors.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val availableHeight = maxHeight
        Column(
            Modifier.widthIn(max = 448.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).heightIn(min = availableHeight)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = colors.accent) {
                        Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null,
                            tint = Color.Black, modifier = Modifier.padding(7.dp).size(18.dp))
                    }
                    Text(stringResource(R.string.app_name), color = colors.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold))
                }
                UpdatePill(colors) {
                    Box(Modifier.size(8.dp).background(colors.success, CircleShape))
                    Text(
                        if (version == null) stringResource(R.string.update_available)
                        else stringResource(R.string.update_version_ready, version),
                        color = colors.description, style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                UpdateIllustration(colors)
                Column(
                    Modifier.widthIn(max = 312.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.update_title),
                        color = colors.title, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp, lineHeight = 35.sp, fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.7).sp,
                        ))
                    Text(stringResource(R.string.update_description), color = colors.description,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UpdateFeature(Icons.Outlined.Bolt, stringResource(R.string.update_fast_payments), colors.success, colors)
                }
            }
            Button(
                onClick = onOpenStore,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.Black),
            ) {
                Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.update_action), Modifier.padding(start = 8.dp),
                    color = Color.Black,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold))
            }
            Text(
                if (version == null) stringResource(R.string.update_current_version, currentVersion)
                else stringResource(R.string.update_versions, currentVersion, version),
                modifier = Modifier.padding(top = 16.dp),
                color = colors.description, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun UpdatePill(colors: ForceUpdateColors, content: @Composable () -> Unit) {
    Surface(shape = CircleShape, color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            content()
        }
    }
}

@Composable
private fun UpdateFeature(icon: ImageVector, text: String, tint: Color, colors: ForceUpdateColors) {
    UpdatePill(colors) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(text, color = colors.title, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun UpdateIllustration(colors: ForceUpdateColors) {
    Canvas(Modifier.size(192.dp)) {
        val factor = size.minDimension / 220f
        withTransform({ scale(factor, factor, pivot = Offset.Zero) }) {
            drawCircle(colors.border, radius = 96f, center = Offset(110f, 110f),
                style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
            drawCircle(colors.accent.copy(alpha = 0.20f), radius = 76f, center = Offset(110f, 110f))
            drawRoundRect(colors.surface, topLeft = Offset(64f, 64f), size = Size(92f, 92f), cornerRadius = CornerRadius(26f))
            drawRoundRect(colors.border, topLeft = Offset(64f, 64f), size = Size(92f, 92f), cornerRadius = CornerRadius(26f), style = Stroke(2f))
            drawCircle(colors.accent.copy(alpha = 0.15f), radius = 30f, center = Offset(110f, 110f))
            val arrow = Path().apply {
                moveTo(110f, 128f); lineTo(110f, 92f)
                moveTo(96f, 106f); lineTo(110f, 92f); lineTo(124f, 106f)
            }
            drawPath(arrow, colors.arrow, style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(colors.success, radius = 18f, center = Offset(152f, 68f))
            val sparkle = Path().apply {
                moveTo(152f, 59f); lineTo(154.4f, 65.6f); lineTo(161f, 68f)
                lineTo(154.4f, 70.4f); lineTo(152f, 77f); lineTo(149.6f, 70.4f)
                lineTo(143f, 68f); lineTo(149.6f, 65.6f); close()
            }
            drawPath(sparkle, colors.background)
            drawCircle(colors.accent, radius = 10f, center = Offset(62f, 148f))
        }
    }
}

@Composable
fun ForceUpdateScreenDefault(requiredVersion: String? = null) {
    val context = LocalContext.current
    ForceUpdateScreen(requiredVersion = requiredVersion) { openPlayStore(context) }
}

@Preview(name = "Update light", showBackground = true, widthDp = 390, heightDp = 884, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Update dark", showBackground = true, widthDp = 390, heightDp = 884, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Update compact", showBackground = true, widthDp = 320, heightDp = 568, fontScale = 1.3f)
@Composable
fun ForceUpdatePreview() {
    PagoControlTheme(darkTheme = isSystemInDarkTheme()) {
        ForceUpdateScreen(currentVersion = "2.1.0", requiredVersion = "2.4.0", onOpenStore = {})
    }
}
