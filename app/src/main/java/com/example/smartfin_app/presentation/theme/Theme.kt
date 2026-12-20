package com.example.smartfin_app.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = OnPrimaryWhite,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = OnLightPrimaryContainer,
    secondary = SecondaryBlue,
    onSecondary = OnPrimaryWhite,
    secondaryContainer = LightPrimarySoft,
    onSecondaryContainer = LightAccent,
    tertiary = WarningAmber,
    onTertiary = OnWarningAmber,
    tertiaryContainer = WarningSoftLight,
    onTertiaryContainer = WarningTextLight,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    outlineVariant = OutlineVariantLight,
    error = ExpenseRed,
    onError = OnExpenseRed,
    errorContainer = ExpenseSoftLight,
    onErrorContainer = ExpenseTextLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlue,
    onPrimary = OnPrimaryWhite,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = OnDarkPrimaryContainer,
    secondary = SecondaryBlue,
    onSecondary = OnPrimaryWhite,
    secondaryContainer = DarkPrimarySoft,
    onSecondaryContainer = DarkAccent,
    tertiary = WarningAmber,
    onTertiary = OnWarningAmber,
    tertiaryContainer = WarningSoftDark,
    onTertiaryContainer = WarningTextDark,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSurfaceAlt,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder,
    outlineVariant = OutlineVariantDark,
    error = ExpenseRed,
    onError = OnExpenseRed,
    errorContainer = ExpenseSoftDark,
    onErrorContainer = ExpenseTextDark
)

object SmartFinTheme {
    val extendedColors: SmartFinExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSmartFinExtendedColors.current

    val dimens: SmartFinDimens
        @Composable
        @ReadOnlyComposable
        get() = SmartFinDimens
}

@Composable
fun SmartFinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Disabled by default to preserve SmartFin Pen.dev branding.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    @Suppress("UNUSED_PARAMETER")
    val ignoredDynamicColor = dynamicColor

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors =
        if (darkTheme) DarkSmartFinExtendedColors else LightSmartFinExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalSmartFinExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SmartFinTypography,
            shapes = SmartFinShapes,
            content = content
        )
    }
}
