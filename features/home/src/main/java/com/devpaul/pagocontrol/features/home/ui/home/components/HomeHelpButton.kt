package com.devpaul.pagocontrol.features.home.ui.home.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import com.devpaul.pagocontrol.features.home.R

@Composable
fun HomeHelpButton(mail: Boolean, pulsing: Boolean, onClick: () -> Unit) {
    val scale = if (pulsing) {
        rememberInfiniteTransition(label = "helpPulse").animateFloat(
            initialValue = 1f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                tween(800, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "helpScale",
        )
    } else rememberUpdatedState(1f)
    IconButton(onClick = onClick) {
        Icon(
            modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = stringResource(if (mail) R.string.home_guide_help_mail else R.string.home_guide_help_wallets),
        )
    }
}
