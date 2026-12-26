package com.example.ui.electrical

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange

/**
 * Renders crisp IEC 60617 engineering vector symbols on a normalized coordinate canvas.
 * Supports optional blueprint grid backdrop for the detail inspection sheet.
 */
@Composable
fun EngineeringSymbolCanvas(
    symbolType: String,
    modifier: Modifier = Modifier.size(48.dp),
    showBlueprintGrid: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val gridColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    Canvas(modifier = modifier) {
        if (showBlueprintGrid) {
            drawBlueprintGrid(gridColor)
        }
        val pad = size.minDimension * 0.1f
        val left = pad
        val top = pad
        val w = size.width - pad * 2f
        val h = size.height - pad * 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val sw = (size.minDimension * 0.065f).coerceIn(2.4f, 6f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (symbolType) {
            "BREAKER" -> {
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.28f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.28f, cy), Offset(left + w * 0.72f, top + h * 0.18f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.72f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
                // Cross mark (magnetic/thermal breaker)
                val x1 = left + w * 0.65f
                val y1 = cy - h * 0.1f
                val d = h * 0.09f
                drawLine(accentColor, Offset(x1 - d, y1 - d), Offset(x1 + d, y1 + d), sw * 0.9f, StrokeCap.Round)
                drawLine(accentColor, Offset(x1 + d, y1 - d), Offset(x1 - d, y1 + d), sw * 0.9f, StrokeCap.Round)
                drawCircle(accentColor, radius = sw * 0.85f, center = Offset(left + w * 0.28f, cy))
                drawCircle(accentColor, radius = sw * 0.85f, center = Offset(left + w * 0.72f, cy))
            }
            "RCD" -> {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(left + w * 0.14f, top + h * 0.12f),
                    size = Size(w * 0.72f, h * 0.76f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = stroke
                )
                drawCircle(accentColor, radius = w * 0.22f, center = Offset(cx, cy), style = stroke)
                drawLine(accentColor, Offset(cx, top), Offset(cx, top + h * 0.28f), sw * 0.9f, StrokeCap.Round)
                drawLine(accentColor, Offset(cx, top + h * 0.72f), Offset(cx, top + h), sw * 0.9f, StrokeCap.Round)
            }
            "CONTACTOR" -> {
                // Coil box
                drawRect(accentColor, Offset(left + w * 0.24f, top + h * 0.28f), Size(w * 0.52f, h * 0.44f), style = stroke)
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.24f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.76f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
                // Dashed mechanical link
                drawLine(
                    accentColor,
                    Offset(cx, top + h * 0.08f),
                    Offset(cx, top + h * 0.28f),
                    sw * 0.7f,
                    StrokeCap.Round,
                    PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                )
                drawLine(accentColor, Offset(cx - w * 0.18f, top + h * 0.08f), Offset(cx + w * 0.18f, top + h * 0.08f), sw * 0.8f, StrokeCap.Round)
            }
            "SWITCH_1P" -> {
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.28f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.28f, cy), Offset(left + w * 0.72f, top + h * 0.2f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.72f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
                drawCircle(accentColor, radius = sw * 0.9f, center = Offset(left + w * 0.28f, cy), style = stroke)
                drawCircle(accentColor, radius = sw * 0.9f, center = Offset(left + w * 0.72f, cy), style = stroke)
            }
            "SWITCH_2WAY" -> {
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.28f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.28f, cy), Offset(left + w * 0.7f, top + h * 0.24f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.7f, top + h * 0.24f), Offset(left + w, top + h * 0.24f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.7f, top + h * 0.76f), Offset(left + w, top + h * 0.76f), sw, StrokeCap.Round)
                drawCircle(accentColor, radius = sw * 0.85f, center = Offset(left + w * 0.28f, cy))
                drawCircle(accentColor, radius = sw * 0.85f, center = Offset(left + w * 0.7f, top + h * 0.24f))
                drawCircle(accentColor, radius = sw * 0.85f, center = Offset(left + w * 0.7f, top + h * 0.76f))
            }
            "PUSH_NO" -> {
                drawLine(accentColor, Offset(left, cy + h * 0.14f), Offset(left + w * 0.28f, cy + h * 0.14f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.72f, cy + h * 0.14f), Offset(left + w, cy + h * 0.14f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.28f, cy - h * 0.04f), Offset(left + w * 0.72f, cy - h * 0.04f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx, top + h * 0.14f), Offset(cx, cy - h * 0.04f), sw, StrokeCap.Round)
                drawCircle(accentColor, radius = sw * 0.8f, center = Offset(left + w * 0.28f, cy + h * 0.14f))
                drawCircle(accentColor, radius = sw * 0.8f, center = Offset(left + w * 0.72f, cy + h * 0.14f))
            }
            "ESTOP_NC" -> {
                // Mushroom top arc
                drawArc(accentColor, 180f, 180f, false, Offset(cx - w * 0.22f, top + h * 0.04f), Size(w * 0.44f, h * 0.3f), style = stroke)
                drawLine(accentColor, Offset(cx - w * 0.22f, top + h * 0.19f), Offset(cx + w * 0.22f, top + h * 0.19f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx, top + h * 0.19f), Offset(cx, cy + h * 0.04f), sw, StrokeCap.Round)
                // NC bridged contact bar
                drawLine(accentColor, Offset(left, cy + h * 0.18f), Offset(left + w * 0.3f, cy + h * 0.18f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.7f, cy + h * 0.18f), Offset(left + w, cy + h * 0.18f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.26f, cy + h * 0.04f), Offset(left + w * 0.74f, cy + h * 0.04f), sw, StrokeCap.Round)
            }
            "LIMIT_SWITCH" -> {
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.3f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.3f, cy), Offset(left + w * 0.7f, top + h * 0.25f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.7f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
                // Roller wheel tip
                drawCircle(accentColor, radius = w * 0.1f, center = Offset(left + w * 0.7f, top + h * 0.2f), style = stroke)
            }
            "EARTH" -> {
                drawLine(accentColor, Offset(cx, top), Offset(cx, cy + h * 0.04f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.12f, cy + h * 0.04f), Offset(left + w * 0.88f, cy + h * 0.04f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.24f, cy + h * 0.22f), Offset(left + w * 0.76f, cy + h * 0.22f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.38f, cy + h * 0.4f), Offset(left + w * 0.62f, cy + h * 0.4f), sw, StrokeCap.Round)
            }
            "FUSE" -> {
                drawLine(accentColor, Offset(left, cy), Offset(left + w, cy), sw, StrokeCap.Round)
                drawRect(accentColor, Offset(left + w * 0.22f, cy - h * 0.18f), Size(w * 0.56f, h * 0.36f), style = stroke)
            }
            "OVERLOAD" -> {
                // Step thermal heater symbol
                val path = Path().apply {
                    moveTo(left, cy)
                    lineTo(left + w * 0.28f, cy)
                    lineTo(left + w * 0.28f, cy - h * 0.22f)
                    lineTo(left + w * 0.72f, cy - h * 0.22f)
                    lineTo(left + w * 0.72f, cy + h * 0.22f)
                    lineTo(left + w, cy + h * 0.22f)
                }
                drawPath(path, accentColor, style = stroke)
            }
            "SPD" -> {
                drawRect(accentColor, Offset(left + w * 0.22f, top + h * 0.12f), Size(w * 0.56f, h * 0.72f), style = stroke)
                val bolt = Path().apply {
                    moveTo(cx + w * 0.06f, top + h * 0.24f)
                    lineTo(cx - w * 0.1f, cy)
                    lineTo(cx + w * 0.05f, cy)
                    lineTo(cx - w * 0.06f, top + h * 0.72f)
                }
                drawPath(bolt, accentColor, style = stroke)
                drawLine(accentColor, Offset(cx, top), Offset(cx, top + h * 0.12f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx, top + h * 0.84f), Offset(cx, top + h), sw, StrokeCap.Round)
            }
            "LIGHTING" -> {
                val r = w * 0.36f
                drawCircle(accentColor, r, Offset(cx, cy), style = stroke)
                val d = r * 0.7f
                drawLine(accentColor, Offset(cx - d, cy - d), Offset(cx + d, cy + d), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx + d, cy - d), Offset(cx - d, cy + d), sw, StrokeCap.Round)
            }
            "SOCKET_EARTH" -> {
                drawArc(accentColor, 180f, 180f, false, Offset(left + w * 0.14f, cy - h * 0.26f), Size(w * 0.72f, h * 0.58f), style = stroke)
                drawLine(accentColor, Offset(left + w * 0.14f, cy + h * 0.03f), Offset(left + w * 0.86f, cy + h * 0.03f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx, top), Offset(cx, cy - h * 0.26f), sw, StrokeCap.Round)
            }
            "MOTOR" -> {
                val r = w * 0.38f
                drawCircle(accentColor, r, Offset(cx, cy), style = stroke)
                // Clean letter M
                val mh = r * 0.62f
                val mw = r * 0.65f
                val path = Path().apply {
                    moveTo(cx - mw, cy + mh)
                    lineTo(cx - mw, cy - mh)
                    lineTo(cx, cy + mh * 0.25f)
                    lineTo(cx + mw, cy - mh)
                    lineTo(cx + mw, cy + mh)
                }
                drawPath(path, accentColor, style = stroke)
            }
            "BELL" -> {
                drawArc(accentColor, 180f, 180f, false, Offset(left + w * 0.16f, top + h * 0.2f), Size(w * 0.68f, h * 0.55f), style = stroke)
                drawLine(accentColor, Offset(left + w * 0.16f, top + h * 0.47f), Offset(left + w * 0.84f, top + h * 0.47f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx - w * 0.16f, top + h * 0.47f), Offset(cx - w * 0.16f, top + h * 0.82f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx + w * 0.16f, top + h * 0.47f), Offset(cx + w * 0.16f, top + h * 0.82f), sw, StrokeCap.Round)
            }
            "HEATER" -> {
                drawRect(accentColor, Offset(left + w * 0.14f, cy - h * 0.22f), Size(w * 0.72f, h * 0.44f), style = stroke)
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.14f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.86f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
                // Internal vertical heating ribs
                for (i in 1..3) {
                    val x = left + w * 0.14f + (w * 0.72f) * (i / 4f)
                    drawLine(accentColor, Offset(x, cy - h * 0.22f), Offset(x, cy + h * 0.22f), sw * 0.85f)
                }
            }
            "TRANSFORMER" -> {
                drawCircle(accentColor, w * 0.25f, Offset(cx - w * 0.15f, cy), style = stroke)
                drawCircle(accentColor, w * 0.25f, Offset(cx + w * 0.15f, cy), style = stroke)
                drawLine(accentColor, Offset(left, cy), Offset(cx - w * 0.4f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx + w * 0.4f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
            }
            "RESISTOR" -> {
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.2f, cy), sw, StrokeCap.Round)
                drawRect(accentColor, Offset(left + w * 0.2f, cy - h * 0.18f), Size(w * 0.6f, h * 0.36f), style = stroke)
                drawLine(accentColor, Offset(left + w * 0.8f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
            }
            "POTENTIOMETER" -> {
                drawLine(accentColor, Offset(left, cy + h * 0.08f), Offset(left + w * 0.2f, cy + h * 0.08f), sw, StrokeCap.Round)
                drawRect(accentColor, Offset(left + w * 0.2f, cy - h * 0.1f), Size(w * 0.6f, h * 0.36f), style = stroke)
                drawLine(accentColor, Offset(left + w * 0.8f, cy + h * 0.08f), Offset(left + w, cy + h * 0.08f), sw, StrokeCap.Round)
                // Wiper arrow pointing down
                drawLine(accentColor, Offset(cx, top + h * 0.04f), Offset(cx, cy - h * 0.12f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx - w * 0.1f, cy - h * 0.22f), Offset(cx, cy - h * 0.12f), sw * 0.9f, StrokeCap.Round)
                drawLine(accentColor, Offset(cx + w * 0.1f, cy - h * 0.22f), Offset(cx, cy - h * 0.12f), sw * 0.9f, StrokeCap.Round)
            }
            "CAPACITOR" -> {
                drawLine(accentColor, Offset(left, cy), Offset(cx - w * 0.09f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx - w * 0.09f, top + h * 0.16f), Offset(cx - w * 0.09f, top + h * 0.84f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx + w * 0.09f, top + h * 0.16f), Offset(cx + w * 0.09f, top + h * 0.84f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx + w * 0.09f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
            }
            "INDUCTOR" -> {
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.14f, cy), sw, StrokeCap.Round)
                val arcW = (w * 0.72f) / 3f
                for (i in 0 until 3) {
                    drawArc(
                        color = accentColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(left + w * 0.14f + i * arcW, cy - h * 0.22f),
                        size = Size(arcW, h * 0.44f),
                        style = stroke
                    )
                }
                drawLine(accentColor, Offset(left + w * 0.86f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
            }
            "DIODE", "LED", "ZENER" -> {
                drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.3f, cy), sw, StrokeCap.Round)
                val tri = Path().apply {
                    moveTo(left + w * 0.3f, cy - h * 0.22f)
                    lineTo(left + w * 0.3f, cy + h * 0.22f)
                    lineTo(left + w * 0.68f, cy)
                    close()
                }
                drawPath(tri, accentColor, style = stroke)
                drawLine(accentColor, Offset(left + w * 0.68f, cy - h * 0.24f), Offset(left + w * 0.68f, cy + h * 0.24f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(left + w * 0.68f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
                if (symbolType == "ZENER") {
                    drawLine(accentColor, Offset(left + w * 0.58f, cy - h * 0.24f), Offset(left + w * 0.68f, cy - h * 0.24f), sw, StrokeCap.Round)
                    drawLine(accentColor, Offset(left + w * 0.68f, cy + h * 0.24f), Offset(left + w * 0.78f, cy + h * 0.24f), sw, StrokeCap.Round)
                } else if (symbolType == "LED") {
                    drawLine(accentColor, Offset(cx + w * 0.04f, top + h * 0.22f), Offset(cx + w * 0.2f, top + h * 0.06f), sw * 0.8f, StrokeCap.Round)
                    drawLine(accentColor, Offset(cx + w * 0.2f, top + h * 0.28f), Offset(cx + w * 0.36f, top + h * 0.12f), sw * 0.8f, StrokeCap.Round)
                }
            }
            "TRANSISTOR_NPN" -> {
                drawCircle(accentColor, w * 0.38f, Offset(cx, cy), style = stroke)
                drawLine(accentColor, Offset(left, cy), Offset(cx - w * 0.12f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx - w * 0.12f, cy - h * 0.24f), Offset(cx - w * 0.12f, cy + h * 0.24f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx - w * 0.12f, cy - h * 0.12f), Offset(cx + w * 0.18f, top + h * 0.18f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx - w * 0.12f, cy + h * 0.12f), Offset(cx + w * 0.18f, top + h * 0.82f), sw, StrokeCap.Round)
            }
            "BRIDGE" -> {
                val diamond = Path().apply {
                    moveTo(cx, top + h * 0.08f)
                    lineTo(left + w * 0.92f, cy)
                    lineTo(cx, top + h * 0.92f)
                    lineTo(left + w * 0.08f, cy)
                    close()
                }
                drawPath(diamond, accentColor, style = stroke)
                drawLine(accentColor, Offset(cx - w * 0.12f, cy), Offset(cx + w * 0.12f, cy), sw * 0.85f, StrokeCap.Round)
                drawLine(accentColor, Offset(cx, cy - h * 0.12f), Offset(cx, cy + h * 0.12f), sw * 0.85f, StrokeCap.Round)
            }
            "AC_SOURCE" -> {
                drawCircle(accentColor, w * 0.38f, Offset(cx, cy), style = stroke)
                val sine = Path().apply {
                    moveTo(cx - w * 0.22f, cy)
                    cubicTo(cx - w * 0.1f, cy - h * 0.24f, cx, cy - h * 0.24f, cx, cy)
                    cubicTo(cx, cy + h * 0.24f, cx + w * 0.1f, cy + h * 0.24f, cx + w * 0.22f, cy)
                }
                drawPath(sine, accentColor, style = stroke)
            }
            "DC_SOURCE" -> {
                drawLine(accentColor, Offset(left, cy), Offset(cx - w * 0.1f, cy), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx - w * 0.1f, top + h * 0.14f), Offset(cx - w * 0.1f, top + h * 0.86f), sw, StrokeCap.Round)
                drawLine(accentColor, Offset(cx + w * 0.1f, top + h * 0.3f), Offset(cx + w * 0.1f, top + h * 0.7f), sw * 1.4f, StrokeCap.Round)
                drawLine(accentColor, Offset(cx + w * 0.1f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
            }
            "VOLTMETER" -> {
                drawCircle(accentColor, w * 0.38f, Offset(cx, cy), style = stroke)
                val vPath = Path().apply {
                    moveTo(cx - w * 0.16f, cy - h * 0.16f)
                    lineTo(cx, cy + h * 0.18f)
                    lineTo(cx + w * 0.16f, cy - h * 0.16f)
                }
                drawPath(vPath, accentColor, style = stroke)
            }
            "AMMETER" -> {
                drawCircle(accentColor, w * 0.38f, Offset(cx, cy), style = stroke)
                val aPath = Path().apply {
                    moveTo(cx - w * 0.16f, cy + h * 0.18f)
                    lineTo(cx, cy - h * 0.18f)
                    lineTo(cx + w * 0.16f, cy + h * 0.18f)
                }
                drawPath(aPath, accentColor, style = stroke)
                drawLine(accentColor, Offset(cx - w * 0.09f, cy + h * 0.05f), Offset(cx + w * 0.09f, cy + h * 0.05f), sw * 0.85f, StrokeCap.Round)
            }
            "ENERGY_METER" -> {
                drawRect(accentColor, Offset(left + w * 0.12f, top + h * 0.1f), Size(w * 0.76f, h * 0.8f), style = stroke)
                drawLine(accentColor, Offset(left + w * 0.12f, top + h * 0.34f), Offset(left + w * 0.88f, top + h * 0.34f), sw * 0.85f)
                drawCircle(accentColor, w * 0.14f, Offset(cx, cy + h * 0.1f), style = stroke)
            }
            "DB_PANEL" -> {
                drawRect(accentColor, Offset(left + w * 0.08f, top + h * 0.24f), Size(w * 0.84f, h * 0.52f), style = stroke)
                val diag = Path().apply {
                    moveTo(left + w * 0.08f, top + h * 0.76f)
                    lineTo(left + w * 0.92f, top + h * 0.24f)
                    lineTo(left + w * 0.92f, top + h * 0.76f)
                    close()
                }
                drawPath(diag, accentColor.copy(alpha = 0.75f))
            }
            "JUNCTION_BOX" -> {
                drawCircle(accentColor, w * 0.34f, Offset(cx, cy), style = stroke)
                drawLine(accentColor, Offset(left, cy), Offset(left + w, cy), sw * 0.8f)
                drawLine(accentColor, Offset(cx, top), Offset(cx, top + h), sw * 0.8f)
            }
            else -> {
                if (!drawExtendedSymbol(symbolType, accentColor, left, top, w, h, cx, cy, sw, stroke)) {
                    drawCircle(accentColor, w * 0.32f, Offset(cx, cy), style = stroke)
                }
            }
        }
    }
}

private fun DrawScope.drawBlueprintGrid(gridColor: Color) {
    val step = size.minDimension / 6f
    var x = step
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

/**
 * Renders color-coded engineering schematic mini-diagrams (Live, Neutral, Earth, Control).
 */
@Composable
fun SchematicDiagramCanvas(
    diagramType: String,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
) {
    val gridColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
    val surfaceInk = MaterialTheme.colorScheme.onSurface
    val liveColor = SafetyOrange
    val neutralColor = ElectricBlue
    val earthColor = SafetyGreen
    val controlColor = ElectricAmber

    Canvas(modifier = modifier) {
        drawBlueprintGrid(gridColor)
        val w = size.width
        val h = size.height
        val sw = 3.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (diagramType) {
            "SINGLE_LIGHT" -> {
                val yLive = h * 0.28f
                val yNeu = h * 0.78f
                // Live rail -> MCB -> Switch -> Lamp
                drawLine(liveColor, Offset(w * 0.06f, yLive), Offset(w * 0.24f, yLive), sw, StrokeCap.Round)
                drawRect(liveColor, Offset(w * 0.24f, yLive - 10.dp.toPx()), Size(22.dp.toPx(), 20.dp.toPx()), style = stroke)
                drawLine(liveColor, Offset(w * 0.24f + 22.dp.toPx(), yLive), Offset(w * 0.52f, yLive), sw, StrokeCap.Round)
                // Switch
                drawLine(controlColor, Offset(w * 0.52f, yLive), Offset(w * 0.61f, yLive - 14.dp.toPx()), sw, StrokeCap.Round)
                drawCircle(controlColor, 4.dp.toPx(), Offset(w * 0.52f, yLive))
                drawCircle(controlColor, 4.dp.toPx(), Offset(w * 0.62f, yLive))
                drawLine(controlColor, Offset(w * 0.62f, yLive), Offset(w * 0.82f, yLive), sw, StrokeCap.Round)
                // Vertical drop to lamp
                drawLine(controlColor, Offset(w * 0.82f, yLive), Offset(w * 0.82f, h * 0.53f - 16.dp.toPx()), sw, StrokeCap.Round)
                drawCircle(surfaceInk, 16.dp.toPx(), Offset(w * 0.82f, h * 0.53f), style = stroke)
                drawLine(surfaceInk, Offset(w * 0.82f - 11.dp.toPx(), h * 0.53f - 11.dp.toPx()), Offset(w * 0.82f + 11.dp.toPx(), h * 0.53f + 11.dp.toPx()), sw * 0.8f)
                drawLine(surfaceInk, Offset(w * 0.82f + 11.dp.toPx(), h * 0.53f - 11.dp.toPx()), Offset(w * 0.82f - 11.dp.toPx(), h * 0.53f + 11.dp.toPx()), sw * 0.8f)
                // Neutral return
                drawLine(neutralColor, Offset(w * 0.82f, h * 0.53f + 16.dp.toPx()), Offset(w * 0.82f, yNeu), sw, StrokeCap.Round)
                drawLine(neutralColor, Offset(w * 0.82f, yNeu), Offset(w * 0.06f, yNeu), sw, StrokeCap.Round)
            }
            "TWO_WAY" -> {
                val yTop = h * 0.28f
                val yBot = h * 0.58f
                val yNeu = h * 0.82f
                // Feed into switch 1 COM
                drawLine(liveColor, Offset(w * 0.06f, h * 0.43f), Offset(w * 0.24f, h * 0.43f), sw, StrokeCap.Round)
                drawCircle(liveColor, 4.dp.toPx(), Offset(w * 0.24f, h * 0.43f))
                drawLine(controlColor, Offset(w * 0.24f, h * 0.43f), Offset(w * 0.36f, yTop), sw, StrokeCap.Round)
                // Traveler wires
                drawLine(controlColor, Offset(w * 0.36f, yTop), Offset(w * 0.58f, yTop), sw, StrokeCap.Round)
                drawLine(ElectricCyan, Offset(w * 0.36f, yBot), Offset(w * 0.58f, yBot), sw, StrokeCap.Round)
                // Switch 2
                drawCircle(controlColor, 4.dp.toPx(), Offset(w * 0.58f, yTop))
                drawCircle(ElectricCyan, 4.dp.toPx(), Offset(w * 0.58f, yBot))
                drawLine(controlColor, Offset(w * 0.58f, yTop), Offset(w * 0.7f, h * 0.43f), sw, StrokeCap.Round)
                drawCircle(liveColor, 4.dp.toPx(), Offset(w * 0.7f, h * 0.43f))
                // To lamp
                drawLine(liveColor, Offset(w * 0.7f, h * 0.43f), Offset(w * 0.84f - 15.dp.toPx(), h * 0.43f), sw, StrokeCap.Round)
                drawCircle(surfaceInk, 15.dp.toPx(), Offset(w * 0.84f, h * 0.43f), style = stroke)
                drawLine(neutralColor, Offset(w * 0.84f, h * 0.43f + 15.dp.toPx()), Offset(w * 0.84f, yNeu), sw, StrokeCap.Round)
                drawLine(neutralColor, Offset(w * 0.84f, yNeu), Offset(w * 0.06f, yNeu), sw, StrokeCap.Round)
            }
            "DOL_CONTROL" -> {
                val yMid = h * 0.36f
                val yHold = h * 0.68f
                // Fuse -> E-Stop -> Overload -> START -> Coil
                drawLine(liveColor, Offset(w * 0.05f, yMid), Offset(w * 0.16f, yMid), sw, StrokeCap.Round)
                drawRect(liveColor, Offset(w * 0.16f, yMid - 8.dp.toPx()), Size(22.dp.toPx(), 16.dp.toPx()), style = stroke)
                drawLine(liveColor, Offset(w * 0.16f + 22.dp.toPx(), yMid), Offset(w * 0.34f, yMid), sw, StrokeCap.Round)
                // Stop NC
                drawLine(SafetyOrange, Offset(w * 0.34f, yMid - 7.dp.toPx()), Offset(w * 0.44f, yMid - 7.dp.toPx()), sw, StrokeCap.Round)
                drawLine(liveColor, Offset(w * 0.44f, yMid), Offset(w * 0.56f, yMid), sw, StrokeCap.Round)
                // Start NO
                drawLine(earthColor, Offset(w * 0.56f, yMid - 12.dp.toPx()), Offset(w * 0.66f, yMid - 12.dp.toPx()), sw, StrokeCap.Round)
                // Holding contact parallel branch
                drawLine(controlColor, Offset(w * 0.54f, yMid), Offset(w * 0.54f, yHold), sw, StrokeCap.Round)
                drawLine(controlColor, Offset(w * 0.54f, yHold), Offset(w * 0.68f, yHold), sw, StrokeCap.Round)
                drawLine(controlColor, Offset(w * 0.68f, yHold), Offset(w * 0.68f, yMid), sw, StrokeCap.Round)
                // Coil A1/A2
                drawLine(liveColor, Offset(w * 0.66f, yMid), Offset(w * 0.78f, yMid), sw, StrokeCap.Round)
                drawRect(surfaceInk, Offset(w * 0.78f, yMid - 14.dp.toPx()), Size(28.dp.toPx(), 28.dp.toPx()), style = stroke)
                drawLine(neutralColor, Offset(w * 0.78f + 28.dp.toPx(), yMid), Offset(w * 0.96f, yMid), sw, StrokeCap.Round)
            }
            else -> {
                if (!drawExtendedSchematic(diagramType, surfaceInk)) {
                    // HOME_DB fallback
                    val busY = h * 0.42f
                    drawRect(surfaceInk, Offset(w * 0.05f, busY - 16.dp.toPx()), Size(28.dp.toPx(), 32.dp.toPx()), style = stroke)
                    drawLine(liveColor, Offset(w * 0.05f + 28.dp.toPx(), busY), Offset(w * 0.25f, busY), sw, StrokeCap.Round)
                    drawLine(liveColor, Offset(w * 0.25f, busY), Offset(w * 0.88f, busY), sw * 1.4f, StrokeCap.Round)
                    val xs = listOf(w * 0.36f, w * 0.52f, w * 0.68f, w * 0.82f)
                    val colors = listOf(controlColor, ElectricCyan, liveColor, earthColor)
                    xs.forEachIndexed { idx, x ->
                        drawLine(colors[idx], Offset(x, busY), Offset(x, h * 0.72f), sw, StrokeCap.Round)
                        drawRect(colors[idx], Offset(x - 10.dp.toPx(), h * 0.54f), Size(20.dp.toPx(), 18.dp.toPx()), style = stroke)
                    }
                    drawLine(earthColor, Offset(w * 0.25f, h * 0.86f), Offset(w * 0.9f, h * 0.86f), sw, StrokeCap.Round)
                }
            }
        }
    }
}
