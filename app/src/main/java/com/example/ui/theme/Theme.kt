package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ElectricAmber,
    onPrimary = Slate900,
    primaryContainer = ElectricAmberDark,
    onPrimaryContainer = Color.White,
    secondary = ElectricCyan,
    onSecondary = Slate900,
    secondaryContainer = ElectricBlueDark,
    onSecondaryContainer = Color.White,
    tertiary = SafetyOrange,
    onTertiary = Color.White,
    background = Slate900,
    onBackground = Slate50,
    surface = Slate800,
    onSurface = Slate50,
    surfaceVariant = Slate700,
    onSurfaceVariant = Slate100,
    surfaceContainerLow = Color(0xFF162032),
    surfaceContainer = Color(0xFF1B273B),
    surfaceContainerHigh = Color(0xFF233249),
    outline = Slate600,
    outlineVariant = Color(0xFF334155),
    error = DangerRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricAmberDark,
    onPrimary = Color.White,
    primaryContainer = ElectricAmberLight,
    onPrimaryContainer = Slate900,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Slate900,
    tertiary = SafetyOrange,
    onTertiary = Color.White,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Slate700,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private const val THEME_TRANSITION_DURATION_MS = 480

@Composable
private fun animateThemeColor(target: Color, spec: AnimationSpec<Color>, label: String): Color {
    val color by animateColorAsState(targetValue = target, animationSpec = spec, label = label)
    return color
}

/**
 * Smoothly interpolates Material 3 color roles when switching between Dark and Light modes
 * so surfaces, typography, and accents morph seamlessly instead of snapping.
 */
@Composable
private fun ColorScheme.animateColors(): ColorScheme {
    val spec: AnimationSpec<Color> = tween(
        durationMillis = THEME_TRANSITION_DURATION_MS,
        easing = FastOutSlowInEasing
    )
    return copy(
        primary = animateThemeColor(primary, spec, "theme_primary"),
        onPrimary = animateThemeColor(onPrimary, spec, "theme_onPrimary"),
        primaryContainer = animateThemeColor(primaryContainer, spec, "theme_primaryContainer"),
        onPrimaryContainer = animateThemeColor(onPrimaryContainer, spec, "theme_onPrimaryContainer"),
        secondary = animateThemeColor(secondary, spec, "theme_secondary"),
        onSecondary = animateThemeColor(onSecondary, spec, "theme_onSecondary"),
        secondaryContainer = animateThemeColor(secondaryContainer, spec, "theme_secondaryContainer"),
        onSecondaryContainer = animateThemeColor(onSecondaryContainer, spec, "theme_onSecondaryContainer"),
        tertiary = animateThemeColor(tertiary, spec, "theme_tertiary"),
        onTertiary = animateThemeColor(onTertiary, spec, "theme_onTertiary"),
        background = animateThemeColor(background, spec, "theme_background"),
        onBackground = animateThemeColor(onBackground, spec, "theme_onBackground"),
        surface = animateThemeColor(surface, spec, "theme_surface"),
        onSurface = animateThemeColor(onSurface, spec, "theme_onSurface"),
        surfaceVariant = animateThemeColor(surfaceVariant, spec, "theme_surfaceVariant"),
        onSurfaceVariant = animateThemeColor(onSurfaceVariant, spec, "theme_onSurfaceVariant"),
        surfaceContainerLow = animateThemeColor(surfaceContainerLow, spec, "theme_surfaceContainerLow"),
        surfaceContainer = animateThemeColor(surfaceContainer, spec, "theme_surfaceContainer"),
        surfaceContainerHigh = animateThemeColor(surfaceContainerHigh, spec, "theme_surfaceContainerHigh"),
        outline = animateThemeColor(outline, spec, "theme_outline"),
        outlineVariant = animateThemeColor(outlineVariant, spec, "theme_outlineVariant"),
        error = animateThemeColor(error, spec, "theme_error"),
        onError = animateThemeColor(onError, spec, "theme_onError")
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val targetScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = targetScheme.animateColors(),
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
