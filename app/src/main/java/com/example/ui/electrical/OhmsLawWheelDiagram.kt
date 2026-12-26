package com.example.ui.electrical

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun ohmVariableAccent(variable: OhmVariable): Color = when (variable) {
    OhmVariable.VOLTAGE -> ElectricAmber
    OhmVariable.CURRENT -> ElectricCyan
    OhmVariable.RESISTANCE -> SafetyGreen
    OhmVariable.POWER -> SafetyOrange
}

/**
 * Interactive animated schematic visualizing Voltage (V), Current flow speed (I),
 * and Resistor thermal glow (P) in real time.
 */
@Composable
fun LiveCircuitVisualizer(
    result: OhmsLawResult,
    modifier: Modifier = Modifier
) {
    val hasValid = result.isValid
    val currentA = result.currentA ?: 0.0
    val powerW = result.powerW ?: 0.0
    val speedFactor = when {
        !hasValid || currentA <= 0.0 -> 0f
        currentA < 0.1 -> 0.4f
        currentA < 2.0 -> 0.75f
        currentA < 10.0 -> 1.15f
        else -> 1.65f
    }
    val glowAlpha = when {
        !hasValid || powerW <= 0.0 -> 0f
        powerW < 5.0 -> 0.18f
        powerW < 250.0 -> 0.34f
        powerW < 1500.0 -> 0.52f
        else -> 0.75f
    }

    val infiniteTransition = rememberInfiniteTransition(label = "circuit_flow")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (speedFactor > 0f) (1800f / speedFactor).toInt().coerceIn(700, 3200) else 2800,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "electron_phase"
    )

    val wireColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLow

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = surfaceBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ohm_circuit_visualizer")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ElectricBolt,
                        contentDescription = null,
                        tint = ElectricAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ohm_circuit_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (hasValid) formatAutoUnit(OhmVariable.POWER, powerW) else "—",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SafetyOrange
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val leftX = 38.dp.toPx()
                val rightX = size.width - 38.dp.toPx()
                val topY = 20.dp.toPx()
                val bottomY = size.height - 20.dp.toPx()
                val midX = size.width / 2f
                val midY = size.height / 2f

                // Outer circuit loop
                val loopPath = Path().apply {
                    moveTo(leftX, topY)
                    lineTo(rightX, topY)
                    lineTo(rightX, bottomY)
                    lineTo(leftX, bottomY)
                    close()
                }
                drawPath(
                    path = loopPath,
                    color = wireColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Animated current flow pulses along top and bottom wires
                if (speedFactor > 0f) {
                    val pulseCount = 4
                    for (k in 0 until pulseCount) {
                        val tTop = (phase + k / pulseCount.toFloat()) % 1f
                        val xTop = leftX + (rightX - leftX) * tTop
                        drawCircle(
                            color = ElectricCyan.copy(alpha = 0.85f),
                            radius = 4.dp.toPx(),
                            center = Offset(xTop, topY)
                        )
                        val xBot = rightX - (rightX - leftX) * tTop
                        drawCircle(
                            color = ElectricCyan.copy(alpha = 0.55f),
                            radius = 3.2.dp.toPx(),
                            center = Offset(xBot, bottomY)
                        )
                    }
                }

                // Voltage source node (Left)
                drawCircle(
                    color = surfaceBg,
                    radius = 18.dp.toPx(),
                    center = Offset(leftX, midY)
                )
                drawCircle(
                    color = ElectricAmber,
                    radius = 18.dp.toPx(),
                    center = Offset(leftX, midY),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                // Plus / Minus marks inside battery node
                drawLine(
                    color = ElectricAmber,
                    start = Offset(leftX - 5.dp.toPx(), midY - 4.dp.toPx()),
                    end = Offset(leftX + 5.dp.toPx(), midY - 4.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = ElectricAmber,
                    start = Offset(leftX, midY - 9.dp.toPx()),
                    end = Offset(leftX, midY + 1.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = ElectricAmber,
                    start = Offset(leftX - 4.dp.toPx(), midY + 7.dp.toPx()),
                    end = Offset(leftX + 4.dp.toPx(), midY + 7.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Power thermal glow behind Load Resistor (Right)
                if (glowAlpha > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SafetyOrange.copy(alpha = glowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(rightX, midY),
                            radius = 34.dp.toPx()
                        ),
                        radius = 34.dp.toPx(),
                        center = Offset(rightX, midY)
                    )
                }

                // Zig-zag resistor symbol (Right)
                drawLine(
                    color = surfaceBg,
                    start = Offset(rightX, midY - 22.dp.toPx()),
                    end = Offset(rightX, midY + 22.dp.toPx()),
                    strokeWidth = 8.dp.toPx()
                )
                val zigzag = Path().apply {
                    val stepY = 44.dp.toPx() / 6f
                    val amp = 8.dp.toPx()
                    moveTo(rightX, midY - 22.dp.toPx())
                    lineTo(rightX - amp, midY - 22.dp.toPx() + stepY * 1)
                    lineTo(rightX + amp, midY - 22.dp.toPx() + stepY * 2)
                    lineTo(rightX - amp, midY - 22.dp.toPx() + stepY * 3)
                    lineTo(rightX + amp, midY - 22.dp.toPx() + stepY * 4)
                    lineTo(rightX - amp, midY - 22.dp.toPx() + stepY * 5)
                    lineTo(rightX, midY + 22.dp.toPx())
                }
                drawPath(
                    path = zigzag,
                    color = SafetyGreen,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Center Current arrow badge
                val arrowSize = 6.dp.toPx()
                val arrowPath = Path().apply {
                    moveTo(midX + arrowSize, topY)
                    lineTo(midX - arrowSize, topY - arrowSize * 0.8f)
                    lineTo(midX - arrowSize, topY + arrowSize * 0.8f)
                    close()
                }
                drawPath(path = arrowPath, color = ElectricCyan)
            }

            // Compact live readouts beneath the schematic
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "V: ${formatAutoUnit(OhmVariable.VOLTAGE, result.voltageV)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ElectricAmber
                )
                Text(
                    text = "I: ${formatAutoUnit(OhmVariable.CURRENT, result.currentA)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan
                )
                Text(
                    text = "R: ${formatAutoUnit(OhmVariable.RESISTANCE, result.resistanceOhm)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SafetyGreen
                )
            }
        }
    }
}

/**
 * Interactive 4-quadrant Ohm's Law Power Wheel allowing users to tap V, I, R, or P
 * to inspect all three engineering equations for that quantity.
 */
@Composable
fun OhmsLawWheelCard(
    selectedVariable: OhmVariable,
    onSelectVariable: (OhmVariable) -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelOrder = listOf(
        OhmVariable.POWER,      // Top-Right (270° -> 360°)
        OhmVariable.CURRENT,    // Bottom-Right (0° -> 90°)
        OhmVariable.RESISTANCE, // Bottom-Left (90° -> 180°)
        OhmVariable.VOLTAGE     // Top-Left (180° -> 270°)
    )
    val surfaceColor = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ohm_law_wheel_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Functions,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ohm_wheel_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.ohm_wheel_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Interactive Canvas Wheel
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(144.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val angleDeg = Math.toDegrees(
                                        atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())
                                    )
                                    val normalized = (angleDeg + 360.0) % 360.0
                                    val tapped = when {
                                        normalized in 270.0..360.0 -> OhmVariable.POWER
                                        normalized in 0.0..90.0 -> OhmVariable.CURRENT
                                        normalized in 90.0..180.0 -> OhmVariable.RESISTANCE
                                        else -> OhmVariable.VOLTAGE
                                    }
                                    onSelectVariable(tapped)
                                }
                            }
                    ) {
                        val diameter = min(size.width, size.height)
                        val topLeft = Offset(
                            (size.width - diameter) / 2f,
                            (size.height - diameter) / 2f
                        )
                        val arcSize = Size(diameter, diameter)

                        wheelOrder.forEachIndexed { idx, variable ->
                            val startAngle = -90f + idx * 90f
                            val isSelected = variable == selectedVariable
                            val accent = ohmVariableAccent(variable)
                            drawArc(
                                color = if (isSelected) accent.copy(alpha = 0.88f) else accent.copy(alpha = 0.22f),
                                startAngle = startAngle,
                                sweepAngle = 90f,
                                useCenter = true,
                                topLeft = topLeft,
                                size = arcSize
                            )
                            drawArc(
                                color = surfaceColor,
                                startAngle = startAngle,
                                sweepAngle = 90f,
                                useCenter = true,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }

                        // Center hub cutout
                        val centerRadius = diameter * 0.21f
                        drawCircle(
                            color = surfaceColor,
                            radius = centerRadius,
                            center = center
                        )
                        drawCircle(
                            color = ohmVariableAccent(selectedVariable),
                            radius = centerRadius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // Quadrant Symbol Labels overlay
                    wheelOrder.forEachIndexed { idx, variable ->
                        val angleRad = Math.toRadians((-45.0 + idx * 90.0))
                        val isSelected = variable == selectedVariable
                        val dx = (cos(angleRad) * 44).dp
                        val dy = (sin(angleRad) * 44).dp
                        Text(
                            text = variable.symbol,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.offset(x = dx, y = dy)
                        )
                    }

                    // Active Center Symbol
                    Text(
                        text = selectedVariable.symbol,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = ohmVariableAccent(selectedVariable)
                    )
                }

                // Selected Variable 3 Formulas Panel
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedContent(
                        targetState = selectedVariable,
                        transitionSpec = {
                            fadeIn(tween(220, easing = FastOutSlowInEasing))
                                .togetherWith(fadeOut(tween(150)))
                        },
                        label = "wheel_formulas_transition"
                    ) { variable ->
                        val accent = ohmVariableAccent(variable)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${variable.labelAr} (${variable.symbol})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            variable.referenceFormulas.forEach { formula ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.12f),
                                    border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = formula,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Accessible selector pills (48.dp touch target) mirroring the wheel quadrants
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OhmVariable.entries.forEach { variable ->
                    val isSelected = variable == selectedVariable
                    val accent = ohmVariableAccent(variable)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) accent else accent.copy(alpha = 0.1f),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { onSelectVariable(variable) }
                            .testTag("wheel_select_${variable.symbol.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = variable.symbol,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color.White else accent
                            )
                        }
                    }
                }
            }
        }
    }
}
