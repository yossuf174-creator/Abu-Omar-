package com.example.ui.electrical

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
 * Draws extended industrial & renewable schematic diagrams (Star-Delta, Forward/Reverse,
 * ATS Grid/Generator, Hybrid Solar PV) with color-coded wiring. Returns true if handled.
 */
fun DrawScope.drawExtendedSchematic(
    diagramType: String,
    surfaceInk: Color
): Boolean {
    val w = size.width
    val h = size.height
    val sw = 2.6.dp.toPx()
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val live = SafetyOrange
    val neutral = ElectricBlue
    val earth = SafetyGreen
    val control = ElectricAmber
    val cyan = ElectricCyan

    when (diagramType) {
        "STAR_DELTA" -> {
            // Top 3-phase bus
            val yBus = h * 0.16f
            drawLine(live, Offset(w * 0.08f, yBus), Offset(w * 0.92f, yBus), sw * 1.15f, StrokeCap.Round)
            // Left: KM Main Contactor -> Overload -> Motor
            val xMain = w * 0.28f
            drawLine(live, Offset(xMain, yBus), Offset(xMain, h * 0.72f), sw, StrokeCap.Round)
            drawRoundRect(control, Offset(xMain - 18.dp.toPx(), h * 0.28f), Size(36.dp.toPx(), 20.dp.toPx()), CornerRadius(4f, 4f), style = stroke)
            drawRoundRect(live, Offset(xMain - 15.dp.toPx(), h * 0.50f), Size(30.dp.toPx(), 16.dp.toPx()), CornerRadius(4f, 4f), style = stroke)
            // Motor circle
            val mCx = w * 0.28f
            val mCy = h * 0.78f
            drawCircle(surfaceInk, 16.dp.toPx(), Offset(mCx, mCy), style = stroke)
            // Delta branch (middle)
            val xDelta = w * 0.56f
            drawLine(cyan, Offset(xDelta, yBus), Offset(xDelta, h * 0.78f), sw, StrokeCap.Round)
            drawRoundRect(cyan, Offset(xDelta - 18.dp.toPx(), h * 0.34f), Size(36.dp.toPx(), 20.dp.toPx()), CornerRadius(4f, 4f), style = stroke)
            drawLine(cyan, Offset(xDelta, h * 0.78f), Offset(mCx + 16.dp.toPx(), mCy), sw, StrokeCap.Round)
            // Star branch (right) shorted on top
            val xStar = w * 0.80f
            drawLine(earth, Offset(xStar - 16.dp.toPx(), h * 0.24f), Offset(xStar + 16.dp.toPx(), h * 0.24f), sw, StrokeCap.Round)
            drawLine(earth, Offset(xStar, h * 0.24f), Offset(xStar, h * 0.56f), sw, StrokeCap.Round)
            drawRoundRect(earth, Offset(xStar - 18.dp.toPx(), h * 0.34f), Size(36.dp.toPx(), 20.dp.toPx()), CornerRadius(4f, 4f), style = stroke)
            drawLine(earth, Offset(xStar, h * 0.56f), Offset(xDelta, h * 0.56f), sw * 0.9f, StrokeCap.Round)
            // Dashed electrical interlock between Delta & Star
            drawLine(
                surfaceInk.copy(alpha = 0.65f),
                Offset(xDelta + 18.dp.toPx(), h * 0.42f),
                Offset(xStar - 18.dp.toPx(), h * 0.42f),
                sw * 0.6f,
                StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
            )
            drawCircle(live, 3.5.dp.toPx(), Offset(xMain, yBus))
            drawCircle(cyan, 3.5.dp.toPx(), Offset(xDelta, yBus))
        }
        "FWD_REV" -> {
            val yBus = h * 0.16f
            drawLine(live, Offset(w * 0.08f, yBus), Offset(w * 0.92f, yBus), sw * 1.15f, StrokeCap.Round)
            val xF = w * 0.30f
            val xR = w * 0.70f
            // KF Forward Contactor
            drawLine(earth, Offset(xF, yBus), Offset(xF, h * 0.66f), sw, StrokeCap.Round)
            drawRoundRect(earth, Offset(xF - 20.dp.toPx(), h * 0.34f), Size(40.dp.toPx(), 22.dp.toPx()), CornerRadius(4f, 4f), style = stroke)
            // KR Reverse Contactor
            drawLine(control, Offset(xR, yBus), Offset(xR, h * 0.66f), sw, StrokeCap.Round)
            drawRoundRect(control, Offset(xR - 20.dp.toPx(), h * 0.34f), Size(40.dp.toPx(), 22.dp.toPx()), CornerRadius(4f, 4f), style = stroke)
            // Interlock dashed line between KF and KR
            drawLine(
                surfaceInk.copy(alpha = 0.7f),
                Offset(xF + 20.dp.toPx(), h * 0.45f),
                Offset(xR - 20.dp.toPx(), h * 0.45f),
                sw * 0.7f,
                StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
            )
            // Phase swap convergence to shared motor
            val mCx = w * 0.50f
            val mCy = h * 0.78f
            drawLine(earth, Offset(xF, h * 0.66f), Offset(mCx - 14.dp.toPx(), mCy - 10.dp.toPx()), sw, StrokeCap.Round)
            drawLine(control, Offset(xR, h * 0.66f), Offset(mCx + 14.dp.toPx(), mCy - 10.dp.toPx()), sw, StrokeCap.Round)
            drawCircle(surfaceInk, 17.dp.toPx(), Offset(mCx, mCy), style = stroke)
            // Crossed arrows showing reverse
            drawLine(live, Offset(mCx - 7.dp.toPx(), mCy), Offset(mCx + 7.dp.toPx(), mCy), sw * 0.8f, StrokeCap.Round)
        }
        "ATS_GEN" -> {
            // Left: Grid source, Right: Generator source
            val xG1 = w * 0.16f
            val xG2 = w * 0.84f
            val yTop = h * 0.24f
            drawCircle(neutral, 15.dp.toPx(), Offset(xG1, yTop), style = stroke)
            drawCircle(control, 15.dp.toPx(), Offset(xG2, yTop), style = stroke)
            // Breakers converging to ATS center bar
            drawLine(neutral, Offset(xG1 + 15.dp.toPx(), yTop), Offset(w * 0.42f, yTop), sw, StrokeCap.Round)
            drawLine(control, Offset(xG2 - 15.dp.toPx(), yTop), Offset(w * 0.58f, yTop), sw, StrokeCap.Round)
            // Center ATS controller box
            drawRoundRect(
                color = live,
                topLeft = Offset(w * 0.40f, h * 0.14f),
                size = Size(w * 0.20f, h * 0.30f),
                cornerRadius = CornerRadius(6f, 6f),
                style = stroke
            )
            // Switch blade inside ATS
            drawLine(neutral, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.42f, h * 0.24f), sw, StrokeCap.Round)
            // Output down to Critical Load DB Panel
            drawLine(earth, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.50f, h * 0.64f), sw * 1.15f, StrokeCap.Round)
            drawRoundRect(
                color = surfaceInk,
                topLeft = Offset(w * 0.30f, h * 0.64f),
                size = Size(w * 0.40f, h * 0.24f),
                cornerRadius = CornerRadius(6f, 6f),
                style = stroke
            )
            drawLine(earth, Offset(w * 0.34f, h * 0.76f), Offset(w * 0.66f, h * 0.76f), sw * 0.85f)
            // Control feedback dashed line to generator
            drawLine(
                cyan,
                Offset(w * 0.60f, h * 0.36f),
                Offset(xG2, h * 0.52f),
                sw * 0.65f,
                StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
            )
            drawLine(
                cyan,
                Offset(xG2, h * 0.52f),
                Offset(xG2, yTop + 15.dp.toPx()),
                sw * 0.65f,
                StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
            )
        }
        "SOLAR_PV" -> {
            // Left: Solar Array (grid rect)
            drawRoundRect(control, Offset(w * 0.06f, h * 0.16f), Size(w * 0.22f, h * 0.34f), CornerRadius(4f, 4f), style = stroke)
            drawLine(control, Offset(w * 0.06f, h * 0.33f), Offset(w * 0.28f, h * 0.33f), sw * 0.7f)
            drawLine(control, Offset(w * 0.17f, h * 0.16f), Offset(w * 0.17f, h * 0.50f), sw * 0.7f)
            // DC line -> Inverter
            drawLine(live, Offset(w * 0.28f, h * 0.33f), Offset(w * 0.42f, h * 0.33f), sw, StrokeCap.Round)
            // Battery bottom-left -> Inverter
            drawRoundRect(cyan, Offset(w * 0.10f, h * 0.64f), Size(w * 0.18f, h * 0.22f), CornerRadius(4f, 4f), style = stroke)
            drawLine(cyan, Offset(w * 0.28f, h * 0.75f), Offset(w * 0.48f, h * 0.75f), sw, StrokeCap.Round)
            drawLine(cyan, Offset(w * 0.48f, h * 0.75f), Offset(w * 0.48f, h * 0.56f), sw, StrokeCap.Round)
            // Center Hybrid Inverter
            drawRoundRect(surfaceInk, Offset(w * 0.42f, h * 0.20f), Size(w * 0.20f, h * 0.36f), CornerRadius(6f, 6f), style = stroke)
            drawLine(surfaceInk, Offset(w * 0.42f, h * 0.56f), Offset(w * 0.62f, h * 0.20f), sw * 0.8f)
            // AC output -> Home DB Panel
            drawLine(neutral, Offset(w * 0.62f, h * 0.38f), Offset(w * 0.76f, h * 0.38f), sw, StrokeCap.Round)
            drawRoundRect(neutral, Offset(w * 0.76f, h * 0.20f), Size(w * 0.18f, h * 0.38f), CornerRadius(5f, 5f), style = stroke)
            // Earth rail connecting PV & Inverter
            val peY = h * 0.88f
            drawLine(earth, Offset(w * 0.17f, h * 0.50f), Offset(w * 0.17f, peY), sw * 0.8f, StrokeCap.Round)
            drawLine(earth, Offset(w * 0.54f, h * 0.56f), Offset(w * 0.54f, peY), sw * 0.8f, StrokeCap.Round)
            drawLine(earth, Offset(w * 0.17f, peY), Offset(w * 0.90f, peY), sw, StrokeCap.Round)
            // Ground tail
            drawLine(earth, Offset(w * 0.84f, peY), Offset(w * 0.84f, h * 0.95f), sw * 0.8f)
        }
        else -> return false
    }
    return true
}
