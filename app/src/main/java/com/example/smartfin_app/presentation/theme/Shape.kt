package com.example.smartfin_app.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val SmartFinShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),   // Text fields
    medium = RoundedCornerShape(16.dp),  // Cards
    large = RoundedCornerShape(28.dp),   // Illustration containers & dialogs
    extraLarge = RoundedCornerShape(100.dp) // Pill buttons & chips
)

object SmartFinShapeTokens {
    val Card = RoundedCornerShape(16.dp)
    val Input = RoundedCornerShape(12.dp)
    val Pill = RoundedCornerShape(100.dp)
    val Illustration = RoundedCornerShape(28.dp)
    val Dialog = RoundedCornerShape(28.dp)
    val LogoTileSplash = RoundedCornerShape(26.dp)
    val LogoTileAuth = RoundedCornerShape(16.dp)
    val LogoTileCompact = RoundedCornerShape(14.dp)
    val BalanceCard = RoundedCornerShape(20.dp)
    val QuickActionTile = RoundedCornerShape(14.dp)
    val CategoryTile = RoundedCornerShape(12.dp)
    val SmallBadge = RoundedCornerShape(8.dp)
}
