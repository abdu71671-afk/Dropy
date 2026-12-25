package com.droply.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class DroplyExtendedColors(
    val surface0: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val divider: Color,
    val textTertiary: Color,
    val success: Color,
    val warning: Color,
    val info: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color
)

private val LightExtendedColors = DroplyExtendedColors(
    surface0 = WarmSurface0Light,
    surface1 = WarmSurface1Light,
    surface2 = WarmSurface2Light,
    surface3 = WarmSurface3Light,
    border = WarmBorderLight,
    divider = WarmDividerLight,
    textTertiary = WarmTextTertiaryLight,
    success = WarmSuccessLight,
    warning = WarmWarningLight,
    info = WarmInfoLight,
    shimmerBase = WarmShimmerBaseLight,
    shimmerHighlight = WarmShimmerHighlightLight
)

private val DarkExtendedColors = DroplyExtendedColors(
    surface0 = WarmSurface0Dark,
    surface1 = WarmSurface1Dark,
    surface2 = WarmSurface2Dark,
    surface3 = WarmSurface3Dark,
    border = WarmBorderDark,
    divider = WarmDividerDark,
    textTertiary = WarmTextTertiaryDark,
    success = WarmSuccessDark,
    warning = WarmWarningDark,
    info = WarmInfoDark,
    shimmerBase = WarmShimmerBaseDark,
    shimmerHighlight = WarmShimmerHighlightDark
)

val LocalDroplyColors = staticCompositionLocalOf { LightExtendedColors }

private val DroplyLightColorScheme = lightColorScheme(
    primary = WarmPrimaryLight,
    onPrimary = WarmOnPrimaryLight,
    primaryContainer = WarmPrimaryContainerLight,
    onPrimaryContainer = WarmOnPrimaryContainerLight,
    secondary = WarmSecondaryLight,
    onSecondary = WarmOnSecondaryLight,
    secondaryContainer = WarmSecondaryContainerLight,
    onSecondaryContainer = WarmOnSecondaryContainerLight,
    tertiary = WarmTertiaryLight,
    onTertiary = WarmOnTertiaryLight,
    background = WarmBgLight,
    onBackground = WarmTextPrimaryLight,
    surface = WarmSurface1Light,
    onSurface = WarmTextPrimaryLight,
    surfaceVariant = WarmSurface2Light,
    onSurfaceVariant = WarmTextSecondaryLight,
    outline = WarmBorderLight,
    outlineVariant = WarmDividerLight,
    error = WarmErrorLight,
    onError = Color.White
)

private val DroplyDarkColorScheme = darkColorScheme(
    primary = WarmPrimaryDark,
    onPrimary = WarmOnPrimaryDark,
    primaryContainer = WarmPrimaryContainerDark,
    onPrimaryContainer = WarmOnPrimaryContainerDark,
    secondary = WarmSecondaryDark,
    onSecondary = WarmOnSecondaryDark,
    secondaryContainer = WarmSecondaryContainerDark,
    onSecondaryContainer = WarmOnSecondaryContainerDark,
    tertiary = WarmTertiaryDark,
    onTertiary = WarmOnTertiaryDark,
    background = WarmBgDark,
    onBackground = WarmTextPrimaryDark,
    surface = WarmSurface1Dark,
    onSurface = WarmTextPrimaryDark,
    surfaceVariant = WarmSurface2Dark,
    onSurfaceVariant = WarmTextSecondaryDark,
    outline = WarmBorderDark,
    outlineVariant = WarmDividerDark,
    error = WarmErrorDark,
    onError = Color(0xFF1F1A17)
)

@Composable
fun DroplyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DroplyDarkColorScheme else DroplyLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.background.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalDroplyColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DroplyTypography,
            shapes = DroplyShapes,
            content = content
        )
    }
}

object DroplyThemeDefaults {
    val colors: DroplyExtendedColors
        @Composable get() = LocalDroplyColors.current
}
