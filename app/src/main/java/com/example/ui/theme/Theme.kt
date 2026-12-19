package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = EarthyDarkPrimary,
    onPrimary = Color(0xFF3E1E00),
    primaryContainer = EarthyDarkPrimaryContainer,
    onPrimaryContainer = EarthyDarkOnPrimaryContainer,
    secondary = EarthyDarkSecondary,
    onSecondary = Color(0xFF1E2907),
    secondaryContainer = EarthyDarkSecondaryContainer,
    onSecondaryContainer = EarthyDarkOnSecondaryContainer,
    tertiary = EarthyDarkTertiary,
    onTertiary = Color(0xFF331D00),
    tertiaryContainer = EarthyDarkTertiaryContainer,
    onTertiaryContainer = EarthyDarkOnTertiaryContainer,
    background = EarthyDarkBgBase,
    onBackground = EarthyDarkTextMain,
    surface = EarthyDarkBgPanel,
    onSurface = EarthyDarkTextMain,
    surfaceVariant = EarthyDarkBgPanelHover,
    onSurfaceVariant = EarthyDarkTextMuted,
    surfaceContainerLowest = EarthyDarkSurfaceLowest,
    surfaceContainerLow = EarthyDarkSurfaceLow,
    surfaceContainer = EarthyDarkSurfaceContainer,
    surfaceContainerHigh = EarthyDarkSurfaceHigh,
    surfaceContainerHighest = EarthyDarkSurfaceHighest,
    outline = EarthyDarkBorder,
    outlineVariant = EarthyDarkBorderVariant,
    error = EarthyDarkDanger,
    onError = Color(0xFF690005),
    errorContainer = EarthyDarkDangerContainer,
    onErrorContainer = EarthyDarkOnDangerContainer
)

private val LightColorScheme = lightColorScheme(
    primary = EarthyPrimary,
    onPrimary = Color.White,
    primaryContainer = EarthyPrimaryContainer,
    onPrimaryContainer = EarthyOnPrimaryContainer,
    secondary = EarthySecondary,
    onSecondary = Color.White,
    secondaryContainer = EarthySecondaryContainer,
    onSecondaryContainer = EarthyOnSecondaryContainer,
    tertiary = EarthyTertiary,
    onTertiary = Color(0xFF2C1700),
    tertiaryContainer = EarthyTertiaryContainer,
    onTertiaryContainer = EarthyOnTertiaryContainer,
    background = EarthyBgBase,
    onBackground = EarthyTextMain,
    surface = EarthyBgPanel,
    onSurface = EarthyTextMain,
    surfaceVariant = EarthyBgPanelHover,
    onSurfaceVariant = EarthyTextMuted,
    surfaceContainerLowest = EarthySurfaceLowest,
    surfaceContainerLow = EarthySurfaceLow,
    surfaceContainer = EarthySurfaceContainer,
    surfaceContainerHigh = EarthySurfaceHigh,
    surfaceContainerHighest = EarthySurfaceHighest,
    outline = EarthyBorder,
    outlineVariant = EarthyBorderVariant,
    error = EarthyDanger,
    onError = Color.White,
    errorContainer = EarthyDangerContainer,
    onErrorContainer = EarthyOnDangerContainer
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
