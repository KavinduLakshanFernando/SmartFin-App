package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.PrimaryBlue
import com.example.smartfin_app.presentation.theme.PrimaryBlueDark
import com.example.smartfin_app.presentation.theme.SecondaryBlue
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens

enum class SmartFinLogoStyle {
    Splash,
    Auth,
    Compact
}

@Composable
fun SmartFinLogo(
    style: SmartFinLogoStyle = SmartFinLogoStyle.Auth,
    modifier: Modifier = Modifier
) {
    val size: Dp
    val iconSize: Dp
    val shape: Shape
    val shadowElevation: Dp

    when (style) {
        SmartFinLogoStyle.Splash -> {
            size = SmartFinDimens.splashLogoSize
            iconSize = 48.dp
            shape = SmartFinShapeTokens.LogoTileSplash
            shadowElevation = 14.dp
        }
        SmartFinLogoStyle.Auth -> {
            size = SmartFinDimens.authLogoSize
            iconSize = 28.dp
            shape = SmartFinShapeTokens.LogoTileAuth
            shadowElevation = 8.dp
        }
        SmartFinLogoStyle.Compact -> {
            size = SmartFinDimens.compactLogoSize
            iconSize = 24.dp
            shape = SmartFinShapeTokens.LogoTileCompact
            shadowElevation = 6.dp
        }
    }

    val tileModifier = modifier
        .size(size)
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = if (style == SmartFinLogoStyle.Splash) Color(0x590F172A) else Color(0x402563EB),
            spotColor = if (style == SmartFinLogoStyle.Splash) Color(0x590F172A) else Color(0x402563EB)
        )
        .clip(shape)

    val backgroundModifier = if (style == SmartFinLogoStyle.Splash) {
        tileModifier.background(OnPrimaryWhite)
    } else {
        tileModifier.background(
            brush = Brush.linearGradient(
                colors = listOf(PrimaryBlueDark, SecondaryBlue)
            )
        )
    }

    Box(
        modifier = backgroundModifier,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
            contentDescription = "SmartFin logo",
            tint = if (style == SmartFinLogoStyle.Splash) PrimaryBlue else OnPrimaryWhite,
            modifier = Modifier.size(iconSize)
        )
    }
}
