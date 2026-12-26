package com.example.ui.electrical

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

const val CIRCUIT_GRID_COLS = 10
const val CIRCUIT_GRID_ROWS = 6

/**
 * Returns the screen coordinate of the component's center inside the drafting canvas.
 */
fun nodeCenterOffset(node: CircuitNode, canvasSize: Size): Offset {
    val cellW = canvasSize.width / CIRCUIT_GRID_COLS.toFloat()
    val cellH = canvasSize.height / CIRCUIT_GRID_ROWS.toFloat()
    return Offset(
        x = node.gridX * cellW,
        y = node.gridY * cellH
    )
}

/**
 * Half-span from component center to each of its two connection terminals.
 */
fun componentHalfSpan(canvasSize: Size): Float {
    val cellW = canvasSize.width / CIRCUIT_GRID_COLS.toFloat()
    val cellH = canvasSize.height / CIRCUIT_GRID_ROWS.toFloat()
    return minOf(cellW, cellH) * 0.56f
}

/**
 * Exact screen position for terminal 0 (left/+) or terminal 1 (right/-) respecting rotation.
 */
fun terminalOffset(node: CircuitNode, terminalIndex: Int, canvasSize: Size): Offset {
    val center = nodeCenterOffset(node, canvasSize)
    val span = componentHalfSpan(canvasSize)
    val angleRad = Math.toRadians((node.rotationSteps % 4) * 90.0)
    val localX = if (terminalIndex == 0) -span else span
    val dx = (localX * cos(angleRad)).toFloat()
    val dy = (localX * sin(angleRad)).toFloat()
    return Offset(center.x + dx, center.y + dy)
}

/**
 * Computes distance from point [p] to line segment [a]..[b] for accurate wire tap/delete hit-testing.
 */
fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * dx
    val projY = a.y + t * dy
    return hypot(p.x - projX, p.y - projY)
}

/**
 * Draws an orthogonal-feeling smooth Manhattan wire with optional animated charge dots.
 */
fun DrawScope.drawCircuitWire(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float,
    isEnergized: Boolean,
    isShorted: Boolean,
    isTracedByProbe: Boolean,
    flowPhase: Float
) {
    val midX = (start.x + end.x) * 0.5f
    val path = Path().apply {
        moveTo(start.x, start.y)
        if (abs(start.y - end.y) < 12f || abs(start.x - end.x) < 12f) {
            lineTo(end.x, end.y)
        } else {
            lineTo(midX, start.y)
            lineTo(midX, end.y)
            lineTo(end.x, end.y)
        }
    }

    // Soft outer glow when live / shorted / traced
    if (isShorted || isEnergized || isTracedByProbe) {
        drawPath(
            path = path,
            color = color.copy(alpha = if (isShorted) 0.35f else 0.25f),
            style = Stroke(width = strokeWidth * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Main wire insulation line
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Animated current charge pulses along energized or shorted wires
    if (isEnergized || isShorted) {
        val pulseColor = if (isShorted) Color(0xFFFFEA00) else Color(0xFFFFF59D)
        val dash = 14f
        val gap = 22f
        val total = dash + gap
        drawPath(
            path = path,
            color = pulseColor,
            style = Stroke(
                width = strokeWidth * 0.55f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(dash, gap),
                    phase = -flowPhase * total
                )
            )
        )
    }
}

/**
 * Renders any circuit component centered at [nodeCenterOffset] with realistic engineering symbols.
 */
fun DrawScope.drawCircuitNode(
    node: CircuitNode,
    isSelected: Boolean,
    isEnergized: Boolean,
    isShorted: Boolean,
    isTracedByProbe: Boolean,
    surfaceColor: Color,
    inkColor: Color,
    primaryColor: Color,
    flowPhase: Float
) {
    val center = nodeCenterOffset(node, size)
    val span = componentHalfSpan(size)
    val angle = (node.rotationSteps % 4) * 90f

    // Selection halo
    if (isSelected) {
        drawCircle(
            color = primaryColor.copy(alpha = 0.2f),
            radius = span * 0.92f,
            center = center
        )
        drawCircle(
            color = primaryColor,
            radius = span * 0.92f,
            center = center,
            style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
        )
    }

    // Traced continuity glow
    if (isTracedByProbe) {
        drawCircle(
            color = Color(0xFF00E676).copy(alpha = 0.22f),
            radius = span * 0.85f,
            center = center
        )
    }

    // Short circuit danger glow
    if (isShorted) {
        drawCircle(
            color = Color(0xFFFF1744).copy(alpha = 0.28f),
            radius = span * 0.88f,
            center = center
        )
    }

    rotate(degrees = angle, pivot = center) {
        // Horizontal leads connecting terminals to component body
        val leadColor = when {
            isShorted -> Color(0xFFFF1744)
            isEnergized -> Color(0xFFFFB300)
            isTracedByProbe -> Color(0xFF00C853)
            else -> inkColor.copy(alpha = 0.78f)
        }
        val bodyHalf = span * 0.52f
        drawLine(
            color = leadColor,
            start = Offset(center.x - span, center.y),
            end = Offset(center.x - bodyHalf, center.y),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = leadColor,
            start = Offset(center.x + bodyHalf, center.y),
            end = Offset(center.x + span, center.y),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )

        when (node.type) {
            CircuitComponentType.BATTERY -> drawBattery(center, bodyHalf, surfaceColor, inkColor, isShorted)
            CircuitComponentType.SWITCH -> drawSwitch(center, bodyHalf, node.isClosed, isEnergized, inkColor)
            CircuitComponentType.BULB -> drawBulb(center, bodyHalf, isEnergized, surfaceColor, inkColor, flowPhase)
            CircuitComponentType.RESISTOR -> drawResistor(center, bodyHalf, isEnergized, surfaceColor, inkColor)
            CircuitComponentType.BUZZER -> drawBuzzer(center, bodyHalf, isEnergized, surfaceColor, inkColor, flowPhase)
            CircuitComponentType.FUSE -> drawFuse(center, bodyHalf, node.isBlown, isEnergized, isShorted, surfaceColor, inkColor)
        }
    }
}

private fun DrawScope.drawBattery(
    center: Offset,
    half: Float,
    surfaceColor: Color,
    inkColor: Color,
    isShorted: Boolean
) {
    val boxW = half * 1.9f
    val boxH = half * 1.45f
    drawRoundRect(
        color = surfaceColor,
        topLeft = Offset(center.x - boxW / 2f, center.y - boxH / 2f),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = if (isShorted) Color(0xFFFF1744) else Color(0xFFEF6C00),
        topLeft = Offset(center.x - boxW / 2f, center.y - boxH / 2f),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 3.5f)
    )
    // Long plate (+) on left
    drawLine(
        color = Color(0xFFE53935),
        start = Offset(center.x - half * 0.25f, center.y - half * 0.55f),
        end = Offset(center.x - half * 0.25f, center.y + half * 0.55f),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
    // Short thick plate (-) on right
    drawLine(
        color = inkColor,
        start = Offset(center.x + half * 0.28f, center.y - half * 0.3f),
        end = Offset(center.x + half * 0.28f, center.y + half * 0.3f),
        strokeWidth = 9f,
        cap = StrokeCap.Round
    )
    // Plus mark (+) near left terminal
    val px = center.x - half * 0.65f
    drawLine(Color(0xFFE53935), Offset(px - 5f, center.y), Offset(px + 5f, center.y), strokeWidth = 3f)
    drawLine(Color(0xFFE53935), Offset(px, center.y - 5f), Offset(px, center.y + 5f), strokeWidth = 3f)
    // Minus mark (-) near right terminal
    val mx = center.x + half * 0.65f
    drawLine(inkColor, Offset(mx - 5f, center.y), Offset(mx + 5f, center.y), strokeWidth = 3f)
}

private fun DrawScope.drawSwitch(
    center: Offset,
    half: Float,
    isClosed: Boolean,
    isEnergized: Boolean,
    inkColor: Color
) {
    val leftContact = Offset(center.x - half * 0.85f, center.y)
    val rightContact = Offset(center.x + half * 0.85f, center.y)
    val bladeColor = when {
        isClosed && isEnergized -> Color(0xFF00C853)
        isClosed -> Color(0xFF2E7D32)
        else -> Color(0xFFFF6F00)
    }

    // Lever arm pivoting from left contact
    val bladeEnd = if (isClosed) {
        rightContact
    } else {
        Offset(center.x + half * 0.55f, center.y - half * 0.95f)
    }
    drawLine(
        color = bladeColor,
        start = leftContact,
        end = bladeEnd,
        strokeWidth = 7f,
        cap = StrokeCap.Round
    )
    // Contact pads
    drawCircle(color = inkColor, radius = 7f, center = leftContact)
    drawCircle(color = bladeColor, radius = 4f, center = leftContact)
    drawCircle(color = inkColor, radius = 7f, center = rightContact)
    drawCircle(color = bladeColor, radius = 4f, center = rightContact)
}

private fun DrawScope.drawBulb(
    center: Offset,
    half: Float,
    isEnergized: Boolean,
    surfaceColor: Color,
    inkColor: Color,
    flowPhase: Float
) {
    val radius = half * 0.95f
    if (isEnergized) {
        val pulse = 1.0f + 0.14f * sin(flowPhase * Math.PI * 2.0).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF176).copy(alpha = 0.85f),
                    Color(0xFFFFC107).copy(alpha = 0.35f),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 2.4f * pulse
            ),
            radius = radius * 2.4f * pulse,
            center = center
        )
    }
    drawCircle(
        color = if (isEnergized) Color(0xFFFFF59D) else surfaceColor,
        radius = radius,
        center = center
    )
    drawCircle(
        color = if (isEnergized) Color(0xFFFFA000) else inkColor,
        radius = radius,
        center = center,
        style = Stroke(width = 3.5f)
    )
    // Crossed filament / IEC bulb symbol inside
    val d = radius * 0.56f
    val filColor = if (isEnergized) Color(0xFFFF6F00) else inkColor.copy(alpha = 0.7f)
    drawLine(filColor, Offset(center.x - d, center.y - d), Offset(center.x + d, center.y + d), strokeWidth = 3.5f)
    drawLine(filColor, Offset(center.x + d, center.y - d), Offset(center.x - d, center.y + d), strokeWidth = 3.5f)
}

private fun DrawScope.drawResistor(
    center: Offset,
    half: Float,
    isEnergized: Boolean,
    surfaceColor: Color,
    inkColor: Color
) {
    val w = half * 1.85f
    val h = half * 0.85f
    drawRoundRect(
        color = surfaceColor,
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Zigzag IEC/ANSI hybrid trace inside
    val path = Path().apply {
        moveTo(center.x - w / 2f, center.y)
        val steps = 6
        val dx = w / steps.toFloat()
        for (i in 1 until steps) {
            val y = if (i % 2 == 1) center.y - h * 0.36f else center.y + h * 0.36f
            lineTo(center.x - w / 2f + i * dx, y)
        }
        lineTo(center.x + w / 2f, center.y)
    }
    drawPath(
        path = path,
        color = if (isEnergized) Color(0xFFFB8C00) else Color(0xFF0288D1),
        style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawRoundRect(
        color = inkColor.copy(alpha = 0.35f),
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 1.5f)
    )
}

private fun DrawScope.drawBuzzer(
    center: Offset,
    half: Float,
    isEnergized: Boolean,
    surfaceColor: Color,
    inkColor: Color,
    flowPhase: Float
) {
    val r = half * 0.85f
    if (isEnergized) {
        val waveR = r * (1.25f + flowPhase * 0.85f)
        drawCircle(
            color = Color(0xFF00C853).copy(alpha = (1f - flowPhase).coerceIn(0f, 0.7f)),
            radius = waveR,
            center = center,
            style = Stroke(width = 3f)
        )
    }
    drawCircle(
        color = if (isEnergized) Color(0xFFA5D6A7) else surfaceColor,
        radius = r,
        center = center
    )
    drawCircle(
        color = if (isEnergized) Color(0xFF2E7D32) else inkColor,
        radius = r,
        center = center,
        style = Stroke(width = 3.5f)
    )
    // Speaker cone glyph
    val cone = Path().apply {
        moveTo(center.x - r * 0.32f, center.y - r * 0.25f)
        lineTo(center.x + r * 0.1f, center.y - r * 0.25f)
        lineTo(center.x + r * 0.42f, center.y - r * 0.5f)
        lineTo(center.x + r * 0.42f, center.y + r * 0.5f)
        lineTo(center.x + r * 0.1f, center.y + r * 0.25f)
        lineTo(center.x - r * 0.32f, center.y + r * 0.25f)
        close()
    }
    drawPath(cone, color = if (isEnergized) Color(0xFF1B5E20) else inkColor)
}

private fun DrawScope.drawFuse(
    center: Offset,
    half: Float,
    isBlown: Boolean,
    isEnergized: Boolean,
    isShorted: Boolean,
    surfaceColor: Color,
    inkColor: Color
) {
    val w = half * 1.9f
    val h = half * 0.82f
    // End metal caps
    drawRoundRect(
        color = surfaceColor,
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(8f, 8f)
    )
    val borderColor = when {
        isBlown || isShorted -> Color(0xFFFF1744)
        isEnergized -> Color(0xFFFFB300)
        else -> inkColor
    }
    drawRoundRect(
        color = borderColor,
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 3f)
    )
    if (isBlown) {
        // Broken melted filament gap
        drawLine(Color(0xFFFF1744), Offset(center.x - w * 0.45f, center.y), Offset(center.x - w * 0.12f, center.y - 6f), strokeWidth = 4f)
        drawLine(Color(0xFFFF1744), Offset(center.x + w * 0.12f, center.y + 6f), Offset(center.x + w * 0.45f, center.y), strokeWidth = 4f)
    } else {
        // Intact S-filament wire inside glass tube
        val sPath = Path().apply {
            moveTo(center.x - w * 0.46f, center.y)
            cubicTo(
                center.x - w * 0.2f, center.y - h * 0.48f,
                center.x + w * 0.2f, center.y + h * 0.48f,
                center.x + w * 0.46f, center.y
            )
        }
        drawPath(
            path = sPath,
            color = if (isEnergized) Color(0xFFFF8F00) else inkColor,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Draws a terminal pin dot (highlighted when in Wire or Probe mode).
 */
fun DrawScope.drawTerminalPin(
    pos: Offset,
    isPendingWireStart: Boolean,
    isProbeRed: Boolean,
    isProbeBlack: Boolean,
    interactiveHighlight: Boolean,
    surfaceColor: Color,
    inkColor: Color
) {
    val baseRadius = if (interactiveHighlight || isPendingWireStart) 11f else 7.5f
    val fill = when {
        isProbeRed -> Color(0xFFE53935)
        isProbeBlack -> Color(0xFF212121)
        isPendingWireStart -> Color(0xFF00B0FF)
        interactiveHighlight -> Color(0xFFFFB300)
        else -> surfaceColor
    }
    drawCircle(color = inkColor, radius = baseRadius + 2f, center = pos)
    drawCircle(color = fill, radius = baseRadius, center = pos)

    // Probe needle pointer
    if (isProbeRed || isProbeBlack) {
        val needleColor = if (isProbeRed) Color(0xFFE53935) else Color(0xFF37474F)
        drawLine(
            color = needleColor,
            start = Offset(pos.x, pos.y - 36f),
            end = Offset(pos.x, pos.y - 8f),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White,
            radius = 5f,
            center = Offset(pos.x, pos.y - 36f)
        )
    }
}
