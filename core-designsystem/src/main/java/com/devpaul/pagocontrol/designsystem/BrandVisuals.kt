package com.devpaul.pagocontrol.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

@Composable
fun BrandMark(modifier: Modifier = Modifier, large: Boolean = false) {
    Surface(
        modifier = modifier, color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(if (large) 32.dp else 24.dp),
    ) {
        Box(
            modifier = Modifier.padding(if (large) 28.dp else 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                modifier = Modifier.size(if (large) 64.dp else 36.dp)
            )
        }
    }
}

@Composable
fun AmbientSurface(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.background(
            Brush.radialGradient(
                colors = listOf(
                    colors.primary.copy(alpha = 0.14f),
                    colors.background,
                    colors.secondary.copy(alpha = 0.07f)
                ),
                radius = 1200f,
            )
        ),
        content = content,
    )
}

@Composable
fun SplashSurface(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val background = EntryColors.introBackground
    Box(
        modifier = modifier.background(background),
        content = content,
    )
}
