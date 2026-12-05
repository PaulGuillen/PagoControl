package com.devpaul.pagocontrol.features.auth.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devpaul.pagocontrol.designsystem.EntryColors
import com.devpaul.pagocontrol.features.auth.R

@Composable
internal fun AuthBackButton(onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (EntryColors.isDark) Color(0xFF171C25) else Color(0xFFEDEFE8),
        border = if (EntryColors.isDark) BorderStroke(1.dp, EntryColors.border) else null,
    ) {
        IconButton(onClick = onClick) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.flow_back))
        }
    }
}
