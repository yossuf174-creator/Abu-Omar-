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

/**
 * Draws extended IEC 60617 automation, industrial, logic, solar symbols and
 * ANSI/IEEE comparison variants. Returns true if the symbolType was handled.
 */
fun DrawScope.drawExtendedSymbol(
    symbolType: String,
    accentColor: Color,
    left: Float,
    top: Float,
    w: Float,
    h: Float,
    cx: Float,
    cy: Float,
    sw: Float,
    stroke: Stroke
): Boolean {
    when (symbolType) {
        "MCCB" -> {
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(left + w * 0.14f, top + h * 0.08f),
                size = Size(w * 0.72f, h * 0.84f),
                cornerRadius = CornerRadius(4f, 4f),
                style = stroke
            )
            drawLine(accentColor, Offset(left + w * 0.28f, cy), Offset(left + w * 0.68f, top + h * 0.26f), sw, StrokeCap.Round)
            drawCircle(accentColor, sw * 0.8f, Offset(left + w * 0.28f, cy))
            drawCircle(accentColor, sw * 0.8f, Offset(left + w * 0.68f, cy))
            // X mark + thermal box
            val d = w * 0.07f
            drawLine(accentColor, Offset(cx - d, cy - h * 0.14f - d), Offset(cx + d, cy - h * 0.14f + d), sw * 0.85f)
            drawLine(accentColor, Offset(cx + d, cy - h * 0.14f - d), Offset(cx - d, cy - h * 0.14f + d), sw * 0.85f)
            drawRect(accentColor, Offset(left + w * 0.36f, cy + h * 0.14f), Size(w * 0.28f, h * 0.16f), style = stroke)
        }
        "ATS_SWITCH" -> {
            // Left dual source contacts (S1 & S2)
            drawCircle(accentColor, sw * 0.8f, Offset(left + w * 0.2f, top + h * 0.26f))
            drawCircle(accentColor, sw * 0.8f, Offset(left + w * 0.2f, top + h * 0.74f))
            drawLine(accentColor, Offset(left, top + h * 0.26f), Offset(left + w * 0.2f, top + h * 0.26f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left, top + h * 0.74f), Offset(left + w * 0.2f, top + h * 0.74f), sw, StrokeCap.Round)
            // Common load output on right
            drawCircle(accentColor, sw * 0.85f, Offset(left + w * 0.78f, cy))
            drawLine(accentColor, Offset(left + w * 0.78f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
            // Transfer blade + interlock dash
            drawLine(accentColor, Offset(left + w * 0.78f, cy), Offset(left + w * 0.26f, top + h * 0.28f), sw, StrokeCap.Round)
            drawLine(
                accentColor,
                Offset(left + w * 0.45f, top + h * 0.2f),
                Offset(left + w * 0.45f, top + h * 0.8f),
                sw * 0.65f,
                StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
            )
        }
        "TIMER_ON", "TIMER_OFF" -> {
            // Relay coil rectangle + side box for timer characteristic
            drawRect(accentColor, Offset(left + w * 0.1f, top + h * 0.26f), Size(w * 0.26f, h * 0.48f), style = stroke)
            drawRect(accentColor, Offset(left + w * 0.36f, top + h * 0.26f), Size(w * 0.54f, h * 0.48f), style = stroke)
            if (symbolType == "TIMER_ON") {
                // X inside small box (ON-Delay IEC standard)
                drawLine(accentColor, Offset(left + w * 0.1f, top + h * 0.26f), Offset(left + w * 0.36f, top + h * 0.74f), sw * 0.8f)
                drawLine(accentColor, Offset(left + w * 0.36f, top + h * 0.26f), Offset(left + w * 0.1f, top + h * 0.74f), sw * 0.8f)
            } else {
                // Filled small box (OFF-Delay IEC standard)
                drawRect(accentColor, Offset(left + w * 0.1f, top + h * 0.26f), Size(w * 0.26f, h * 0.48f))
            }
            // Clock arc inside main coil box
            drawCircle(accentColor, w * 0.14f, Offset(left + w * 0.63f, cy), style = stroke)
            drawLine(accentColor, Offset(left + w * 0.63f, cy), Offset(left + w * 0.63f, cy - h * 0.11f), sw * 0.8f, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.63f, cy), Offset(left + w * 0.72f, cy + h * 0.04f), sw * 0.8f, StrokeCap.Round)
            drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.1f, cy), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.9f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
        }
        "PROXIMITY_SENSOR" -> {
            val diamond = Path().apply {
                moveTo(cx, top + h * 0.08f)
                lineTo(left + w * 0.92f, cy)
                lineTo(cx, top + h * 0.92f)
                lineTo(left + w * 0.08f, cy)
                close()
            }
            drawPath(diamond, accentColor, style = stroke)
            // Inductive coil arcs inside
            drawLine(accentColor, Offset(cx - w * 0.18f, cy), Offset(cx + w * 0.18f, cy), sw * 0.85f, StrokeCap.Round)
            drawArc(accentColor, 180f, 180f, false, Offset(cx - w * 0.18f, cy - h * 0.16f), Size(w * 0.18f, h * 0.18f), style = stroke)
            drawArc(accentColor, 180f, 180f, false, Offset(cx, cy - h * 0.16f), Size(w * 0.18f, h * 0.18f), style = stroke)
        }
        "PHOTO_SENSOR" -> {
            val diamond = Path().apply {
                moveTo(cx, top + h * 0.1f)
                lineTo(left + w * 0.9f, cy)
                lineTo(cx, top + h * 0.9f)
                lineTo(left + w * 0.1f, cy)
                close()
            }
            drawPath(diamond, accentColor, style = stroke)
            // Incoming light rays
            drawLine(accentColor, Offset(left + w * 0.28f, top + h * 0.42f), Offset(cx - w * 0.04f, cy + h * 0.04f), sw * 0.75f, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.36f, top + h * 0.32f), Offset(cx + w * 0.06f, cy - h * 0.06f), sw * 0.75f, StrokeCap.Round)
            // Target eye
            drawCircle(accentColor, w * 0.08f, Offset(cx + w * 0.1f, cy + h * 0.04f))
        }
        "CURRENT_TRANSFORMER" -> {
            // Primary straight busbar through ring
            drawLine(accentColor, Offset(left, cy), Offset(left + w, cy), sw * 1.15f, StrokeCap.Round)
            drawCircle(accentColor, w * 0.24f, Offset(cx, cy), style = stroke)
            // Secondary terminals dropping down
            drawLine(accentColor, Offset(cx - w * 0.1f, cy + w * 0.24f), Offset(cx - w * 0.1f, top + h * 0.94f), sw * 0.85f, StrokeCap.Round)
            drawLine(accentColor, Offset(cx + w * 0.1f, cy + w * 0.24f), Offset(cx + w * 0.1f, top + h * 0.94f), sw * 0.85f, StrokeCap.Round)
        }
        "PHASE_MONITOR" -> {
            drawRoundRect(accentColor, Offset(left + w * 0.14f, top + h * 0.12f), Size(w * 0.72f, h * 0.76f), CornerRadius(6f, 6f), style = stroke)
            // 3 phase sine dots / waves
            val r = w * 0.07f
            drawCircle(accentColor, r, Offset(cx - w * 0.18f, top + h * 0.34f), style = stroke)
            drawCircle(accentColor, r, Offset(cx, top + h * 0.34f), style = stroke)
            drawCircle(accentColor, r, Offset(cx + w * 0.18f, top + h * 0.34f), style = stroke)
            // Relay output bar
            drawLine(accentColor, Offset(left + w * 0.28f, top + h * 0.66f), Offset(left + w * 0.48f, top + h * 0.66f), sw * 0.85f, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.48f, top + h * 0.66f), Offset(left + w * 0.72f, top + h * 0.54f), sw * 0.85f, StrokeCap.Round)
        }
        "SOLENOID_VALVE" -> {
            // Top coil rectangle
            drawRect(accentColor, Offset(cx - w * 0.22f, top + h * 0.1f), Size(w * 0.44f, h * 0.3f), style = stroke)
            drawLine(accentColor, Offset(cx - w * 0.22f, top + h * 0.4f), Offset(cx + w * 0.22f, top + h * 0.1f), sw * 0.7f)
            // Dashed stem
            drawLine(accentColor, Offset(cx, top + h * 0.4f), Offset(cx, top + h * 0.58f), sw * 0.7f, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
            // Valve bowtie
            val bowtie = Path().apply {
                moveTo(left + w * 0.16f, top + h * 0.58f)
                lineTo(left + w * 0.16f, top + h * 0.9f)
                lineTo(left + w * 0.84f, top + h * 0.58f)
                lineTo(left + w * 0.84f, top + h * 0.9f)
                close()
            }
            drawPath(bowtie, accentColor, style = stroke)
        }
        "THERMISTOR" -> {
            drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.2f, cy), sw, StrokeCap.Round)
            drawRect(accentColor, Offset(left + w * 0.2f, cy - h * 0.18f), Size(w * 0.6f, h * 0.36f), style = stroke)
            drawLine(accentColor, Offset(left + w * 0.8f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
            // IEC diagonal thermal line with flat foot
            val diag = Path().apply {
                moveTo(left + w * 0.18f, top + h * 0.84f)
                lineTo(left + w * 0.34f, top + h * 0.84f)
                lineTo(left + w * 0.78f, top + h * 0.16f)
            }
            drawPath(diag, accentColor, style = stroke)
        }
        "MOSFET_N" -> {
            // Gate
            drawLine(accentColor, Offset(left, cy), Offset(cx - w * 0.16f, cy), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx - w * 0.16f, top + h * 0.2f), Offset(cx - w * 0.16f, top + h * 0.8f), sw, StrokeCap.Round)
            // Broken channel (enhancement mode)
            drawLine(accentColor, Offset(cx - w * 0.02f, top + h * 0.18f), Offset(cx - w * 0.02f, top + h * 0.36f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx - w * 0.02f, cy - h * 0.09f), Offset(cx - w * 0.02f, cy + h * 0.09f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx - w * 0.02f, top + h * 0.64f), Offset(cx - w * 0.02f, top + h * 0.82f), sw, StrokeCap.Round)
            // Drain & Source leads
            drawLine(accentColor, Offset(cx - w * 0.02f, top + h * 0.26f), Offset(left + w * 0.78f, top + h * 0.26f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.78f, top + h * 0.26f), Offset(left + w * 0.78f, top), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx - w * 0.02f, top + h * 0.74f), Offset(left + w * 0.78f, top + h * 0.74f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.78f, top + h * 0.74f), Offset(left + w * 0.78f, top + h), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx - w * 0.02f, cy), Offset(left + w * 0.78f, cy), sw * 0.8f, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.78f, cy), Offset(left + w * 0.78f, top + h * 0.74f), sw * 0.8f, StrokeCap.Round)
        }
        "OP_AMP" -> {
            val tri = Path().apply {
                moveTo(left + w * 0.22f, top + h * 0.14f)
                lineTo(left + w * 0.22f, top + h * 0.86f)
                lineTo(left + w * 0.82f, cy)
                close()
            }
            drawPath(tri, accentColor, style = stroke)
            drawLine(accentColor, Offset(left, top + h * 0.34f), Offset(left + w * 0.22f, top + h * 0.34f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left, top + h * 0.66f), Offset(left + w * 0.22f, top + h * 0.66f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.82f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
            // + and - signs
            drawLine(accentColor, Offset(left + w * 0.28f, top + h * 0.34f), Offset(left + w * 0.39f, top + h * 0.34f), sw * 0.8f)
            drawLine(accentColor, Offset(left + w * 0.335f, top + h * 0.285f), Offset(left + w * 0.335f, top + h * 0.395f), sw * 0.8f)
            drawLine(accentColor, Offset(left + w * 0.28f, top + h * 0.66f), Offset(left + w * 0.39f, top + h * 0.66f), sw * 0.8f)
        }
        "AND_GATE" -> {
            val gate = Path().apply {
                moveTo(left + w * 0.22f, top + h * 0.18f)
                lineTo(cx, top + h * 0.18f)
                cubicTo(left + w * 0.86f, top + h * 0.18f, left + w * 0.86f, top + h * 0.82f, cx, top + h * 0.82f)
                lineTo(left + w * 0.22f, top + h * 0.82f)
                close()
            }
            drawPath(gate, accentColor, style = stroke)
            drawLine(accentColor, Offset(left, top + h * 0.34f), Offset(left + w * 0.22f, top + h * 0.34f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left, top + h * 0.66f), Offset(left + w * 0.22f, top + h * 0.66f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.78f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
        }
        "OR_GATE" -> {
            val gate = Path().apply {
                moveTo(left + w * 0.2f, top + h * 0.18f)
                quadraticTo(left + w * 0.62f, top + h * 0.18f, left + w * 0.82f, cy)
                quadraticTo(left + w * 0.62f, top + h * 0.82f, left + w * 0.2f, top + h * 0.82f)
                quadraticTo(left + w * 0.34f, cy, left + w * 0.2f, top + h * 0.18f)
                close()
            }
            drawPath(gate, accentColor, style = stroke)
            drawLine(accentColor, Offset(left, top + h * 0.34f), Offset(left + w * 0.26f, top + h * 0.34f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left, top + h * 0.66f), Offset(left + w * 0.26f, top + h * 0.66f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.82f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
        }
        "SOLAR_PANEL" -> {
            drawRect(accentColor, Offset(left + w * 0.12f, top + h * 0.22f), Size(w * 0.76f, h * 0.66f), style = stroke)
            drawLine(accentColor, Offset(left + w * 0.12f, top + h * 0.55f), Offset(left + w * 0.88f, top + h * 0.55f), sw * 0.75f)
            drawLine(accentColor, Offset(cx, top + h * 0.22f), Offset(cx, top + h * 0.88f), sw * 0.75f)
            // Sun rays hitting panel
            drawLine(accentColor, Offset(left + w * 0.2f, top + h * 0.04f), Offset(left + w * 0.34f, top + h * 0.16f), sw * 0.75f, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.42f, top + h * 0.02f), Offset(left + w * 0.56f, top + h * 0.14f), sw * 0.75f, StrokeCap.Round)
        }
        "INVERTER_DC_AC" -> {
            drawRect(accentColor, Offset(left + w * 0.12f, top + h * 0.14f), Size(w * 0.76f, h * 0.72f), style = stroke)
            // Diagonal divider
            drawLine(accentColor, Offset(left + w * 0.12f, top + h * 0.86f), Offset(left + w * 0.88f, top + h * 0.14f), sw * 0.85f)
            // DC lines top-left
            drawLine(accentColor, Offset(left + w * 0.22f, top + h * 0.3f), Offset(left + w * 0.46f, top + h * 0.3f), sw * 0.8f, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.22f, top + h * 0.4f), Offset(left + w * 0.46f, top + h * 0.4f), sw * 0.65f, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
            // AC sine bottom-right
            val sine = Path().apply {
                moveTo(left + w * 0.54f, top + h * 0.66f)
                quadraticTo(left + w * 0.62f, top + h * 0.54f, left + w * 0.68f, top + h * 0.66f)
                quadraticTo(left + w * 0.74f, top + h * 0.78f, left + w * 0.8f, top + h * 0.66f)
            }
            drawPath(sine, accentColor, style = stroke)
        }
        // ---------------- ANSI / IEEE Comparison Variants ----------------
        "ANSI_RESISTOR" -> {
            val zig = Path().apply {
                moveTo(left, cy)
                lineTo(left + w * 0.18f, cy)
                lineTo(left + w * 0.26f, cy - h * 0.2f)
                lineTo(left + w * 0.38f, cy + h * 0.2f)
                lineTo(left + w * 0.5f, cy - h * 0.2f)
                lineTo(left + w * 0.62f, cy + h * 0.2f)
                lineTo(left + w * 0.74f, cy - h * 0.2f)
                lineTo(left + w * 0.82f, cy)
                lineTo(left + w, cy)
            }
            drawPath(zig, accentColor, style = stroke)
        }
        "ANSI_CAPACITOR" -> {
            drawLine(accentColor, Offset(left, cy), Offset(cx - w * 0.08f, cy), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx - w * 0.08f, top + h * 0.16f), Offset(cx - w * 0.08f, top + h * 0.84f), sw, StrokeCap.Round)
            // Curved right plate (ANSI)
            drawArc(
                color = accentColor,
                startAngle = 120f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(cx + w * 0.06f, top + h * 0.08f),
                size = Size(w * 0.28f, h * 0.84f),
                style = stroke
            )
            drawLine(accentColor, Offset(cx + w * 0.06f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
        }
        "ANSI_FUSE" -> {
            drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.2f, cy), sw, StrokeCap.Round)
            val sPath = Path().apply {
                moveTo(left + w * 0.2f, cy)
                cubicTo(left + w * 0.35f, cy - h * 0.3f, left + w * 0.48f, cy - h * 0.3f, cx, cy)
                cubicTo(left + w * 0.52f, cy + h * 0.3f, left + w * 0.65f, cy + h * 0.3f, left + w * 0.8f, cy)
            }
            drawPath(sPath, accentColor, style = stroke)
            drawLine(accentColor, Offset(left + w * 0.8f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
        }
        "ANSI_TRANSFORMER" -> {
            val arcH = h * 0.22f
            for (i in 0 until 3) {
                val y = top + h * 0.17f + i * arcH
                drawArc(accentColor, -90f, 180f, false, Offset(cx - w * 0.32f, y), Size(w * 0.22f, arcH), style = stroke)
                drawArc(accentColor, 90f, 180f, false, Offset(cx + w * 0.1f, y), Size(w * 0.22f, arcH), style = stroke)
            }
            drawLine(accentColor, Offset(cx - w * 0.04f, top + h * 0.15f), Offset(cx - w * 0.04f, top + h * 0.85f), sw * 0.85f)
            drawLine(accentColor, Offset(cx + w * 0.04f, top + h * 0.15f), Offset(cx + w * 0.04f, top + h * 0.85f), sw * 0.85f)
        }
        "ANSI_BREAKER" -> {
            drawLine(accentColor, Offset(left, cy + h * 0.14f), Offset(left + w * 0.22f, cy + h * 0.14f), sw, StrokeCap.Round)
            drawArc(accentColor, 180f, 180f, false, Offset(left + w * 0.22f, cy - h * 0.24f), Size(w * 0.56f, h * 0.76f), style = stroke)
            drawLine(accentColor, Offset(left + w * 0.78f, cy + h * 0.14f), Offset(left + w, cy + h * 0.14f), sw, StrokeCap.Round)
            drawCircle(accentColor, sw * 0.85f, Offset(left + w * 0.22f, cy + h * 0.14f))
            drawCircle(accentColor, sw * 0.85f, Offset(left + w * 0.78f, cy + h * 0.14f))
        }
        "ANSI_INDUCTOR" -> {
            drawLine(accentColor, Offset(left, cy), Offset(left + w * 0.1f, cy), sw, StrokeCap.Round)
            val loopW = (w * 0.8f) / 4f
            for (i in 0 until 4) {
                drawArc(accentColor, 180f, 180f, false, Offset(left + w * 0.1f + i * loopW, cy - h * 0.22f), Size(loopW, h * 0.44f), style = stroke)
            }
            drawLine(accentColor, Offset(left + w * 0.9f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
        }
        "ANSI_CONTACT_NO" -> {
            drawLine(accentColor, Offset(left, cy), Offset(cx - w * 0.14f, cy), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx - w * 0.14f, top + h * 0.18f), Offset(cx - w * 0.14f, top + h * 0.82f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx + w * 0.14f, top + h * 0.18f), Offset(cx + w * 0.14f, top + h * 0.82f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(cx + w * 0.14f, cy), Offset(left + w, cy), sw, StrokeCap.Round)
        }
        "ANSI_EARTH" -> {
            drawLine(accentColor, Offset(cx, top + h * 0.08f), Offset(cx, cy + h * 0.04f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.14f, cy + h * 0.04f), Offset(left + w * 0.86f, cy + h * 0.04f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.26f, cy + h * 0.22f), Offset(left + w * 0.74f, cy + h * 0.22f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(left + w * 0.38f, cy + h * 0.4f), Offset(left + w * 0.62f, cy + h * 0.4f), sw, StrokeCap.Round)
        }
        else -> return false
    }
    return true
}
