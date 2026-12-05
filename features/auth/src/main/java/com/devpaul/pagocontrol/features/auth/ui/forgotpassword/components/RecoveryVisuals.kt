package com.devpaul.pagocontrol.features.auth.ui.forgotpassword.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.devpaul.pagocontrol.designsystem.EntryColors
import com.devpaul.pagocontrol.features.auth.ui.components.AuthBackButton

@Composable
internal fun RecoverySecurityBar(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        AuthBackButton(onClick = onBack)
    }
}

@Composable
internal fun RecoveryEmblem() {
    Box(
        modifier = Modifier.size(144.dp).drawWithCache {
            val glow = Brush.radialGradient(
                colors = listOf(EntryColors.Gold.copy(alpha = 0.2f), Color.Transparent),
                radius = size.width * 0.8f,
            )
            onDrawBehind { drawCircle(brush = glow, radius = size.width * 0.8f) }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(120.dp).background(EntryColors.Gold, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = if (EntryColors.isDark) Color(0xFF171600) else Color(0xFFFFF7DA),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LockReset,
                    contentDescription = null,
                    modifier = Modifier.padding(22.dp),
                    tint = if (EntryColors.isDark) EntryColors.Gold else Color(0xFF765B00),
                )
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(34.dp),
            shape = CircleShape,
            color = EntryColors.Green,
            border = BorderStroke(1.dp, if (EntryColors.isDark) Color(0xFF0D1011) else Color.White),
        ) {
            Icon(
                imageVector = Icons.Outlined.VpnKey,
                contentDescription = null,
                modifier = Modifier.padding(8.dp),
                tint = Color.White,
            )
        }
    }
}
