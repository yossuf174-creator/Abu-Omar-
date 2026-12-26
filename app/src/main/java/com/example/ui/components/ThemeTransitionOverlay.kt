package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import kotlin.math.hypot

/**
 * Lightweight GPU-accelerated radial atmospheric wave rendered above the app content
 * whenever the user toggles between Dark and Light modes. Expands smoothly without
 * blocking touches or flashing on initial launch.
 */
@Composable
fun ThemeTransitionWaveOverlay(
    transitionToken: Int,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }

    LaunchedEffect(transitionToken) {
        if (transitionToken > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        }
    }

    if (transitionToken > 0 && progress.value < 1f) {
        val current = progress.value
        val fade = (1f - current) * (1f - current * 0.25f)
        val innerColor = if (isDarkTheme) ElectricCyan else ElectricAmber
        val outerColor = if (isDarkTheme) ElectricBlue else ElectricAmber.copy(alpha = 0.65f)

        Canvas(modifier = modifier.fillMaxSize()) {
            val maxRadius = hypot(size.width, size.height) * 1.15f
            val radius = maxRadius * current
            val origin = Offset(size.width * 0.5f, size.height * 0.28f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        innerColor.copy(alpha = 0.18f * fade),
                        outerColor.copy(alpha = 0.10f * fade),
                        Color.Transparent
                    ),
                    center = origin,
                    radius = radius.coerceAtLeast(1f)
                ),
                radius = radius.coerceAtLeast(1f),
                center = origin
            )
        }
    }
}
