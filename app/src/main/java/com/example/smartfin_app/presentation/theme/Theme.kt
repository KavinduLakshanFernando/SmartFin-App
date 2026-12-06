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
    onPrimary = OnPrimaryBlue,
    primaryContainer = PrimaryBlueContainerLight,
    onPrimaryContainer = OnPrimaryBlueContainerLight,
    secondary = SecondaryBlue,
    onSecondary = OnSecondaryBlue,
    secondaryContainer = PrimaryBlueContainerLight,
    onSecondaryContainer = OnPrimaryBlueContainerLight,
    tertiary = WarningAmber,
    onTertiary = OnWarningAmber,
    tertiaryContainer = WarningAmberContainerLight,
    onTertiaryContainer = OnWarningAmber,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightBackground,
    onSurfaceVariant = SecondaryText,
    outline = BorderColor,
    outlineVariant = OutlineVariantLight,
    error = ExpenseRed,
    onError = OnExpenseRed,
    errorContainer = ExpenseRedContainerLight,
    onErrorContainer = ExpenseRed
)

private val DarkColorScheme = darkColorScheme(
    primary = SecondaryBlue,
    onPrimary = OnPrimaryBlue,
    primaryContainer = PrimaryBlueContainerDark,
    onPrimaryContainer = OnPrimaryBlueContainerDark,
    secondary = PrimaryBlue,
    onSecondary = OnSecondaryBlue,
    secondaryContainer = PrimaryBlueContainerDark,
    onSecondaryContainer = OnPrimaryBlueContainerDark,
    tertiary = WarningAmber,
    onTertiary = OnWarningAmber,
    tertiaryContainer = WarningAmberContainerDark,
    onTertiaryContainer = DarkPrimaryText,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = SecondaryText,
    outline = DarkBorder,
    outlineVariant = OutlineVariantDark,
    error = ExpenseRed,
    onError = OnExpenseRed,
    errorContainer = ExpenseRedContainerDark,
    onErrorContainer = DarkPrimaryText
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
    // Disabled by default to preserve SmartFin branding.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // dynamicColor is intentionally unused until brand-safe dynamic theming is approved.
    @Suppress("UNUSED_PARAMETER")
    val ignoredDynamicColor = dynamicColor

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors =
        if (darkTheme) DarkSmartFinExtendedColors else LightSmartFinExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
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
