package com.example.ui.electrical

import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

enum class ResistorBandCount(val count: Int, val labelAr: String) {
    FOUR(4, "4 نطاقات"),
    FIVE(5, "5 نطاقات"),
    SIX(6, "6 نطاقات")
}

enum class ResistorUnit(val symbol: String, val multiplier: Double) {
    OHM("Ω", 1.0),
    KILO_OHM("kΩ", 1_000.0),
    MEGA_OHM("MΩ", 1_000_000.0)
}

data class ResistorColorSpec(
    val id: String,
    val nameAr: String,
    val color: Color,
    val textOnColor: Color,
    val digit: Int? = null,
    val multiplier: Double? = null,
    val multiplierLabel: String? = null,
    val tolerance: Double? = null,
    val tcrPpm: Int? = null,
    val isMetallic: Boolean = false
)

val resistorColorSpecs = listOf(
    ResistorColorSpec("black", "أسود", Color(0xFF1F242B), Color.White, 0, 1.0, "×1", null, 250),
    ResistorColorSpec("brown", "بني", Color(0xFF7B4425), Color.White, 1, 10.0, "×10", 1.0, 100),
    ResistorColorSpec("red", "أحمر", Color(0xFFD32F2F), Color.White, 2, 100.0, "×100", 2.0, 50),
    ResistorColorSpec("orange", "برتقالي", Color(0xFFEF6C00), Color.White, 3, 1_000.0, "×1k", null, 15),
    ResistorColorSpec("yellow", "أصفر", Color(0xFFFBC02D), Color(0xFF1A1A1A), 4, 10_000.0, "×10k", null, 25),
    ResistorColorSpec("green", "أخضر", Color(0xFF2E7D32), Color.White, 5, 100_000.0, "×100k", 0.5, 20),
    ResistorColorSpec("blue", "أزرق", Color(0xFF1565C0), Color.White, 6, 1_000_000.0, "×1M", 0.25, 10),
    ResistorColorSpec("violet", "بنفسجي", Color(0xFF6A1B9A), Color.White, 7, 10_000_000.0, "×10M", 0.1, 5),
    ResistorColorSpec("grey", "رمادي", Color(0xFF607D8B), Color.White, 8, 100_000_000.0, "×100M", 0.05, 1),
    ResistorColorSpec("white", "أبيض", Color(0xFFF4F6F8), Color(0xFF1A1A1A), 9, 1_000_000_000.0, "×1G", null, null),
    ResistorColorSpec("gold", "ذهبي", Color(0xFFD4AF37), Color(0xFF1A1A1A), null, 0.1, "×0.1", 5.0, null, isMetallic = true),
    ResistorColorSpec("silver", "فضي", Color(0xFFBDC3C7), Color(0xFF1A1A1A), null, 0.01, "×0.01", 10.0, null, isMetallic = true)
)

fun resistorColorById(id: String): ResistorColorSpec =
    resistorColorSpecs.firstOrNull { it.id == id } ?: resistorColorSpecs[0]

data class ResistorPreset(
    val label: String,
    val ohms: Double
)

val commonResistorPresets = listOf(
    ResistorPreset("220Ω", 220.0),
    ResistorPreset("330Ω", 330.0),
    ResistorPreset("470Ω", 470.0),
    ResistorPreset("1kΩ", 1_000.0),
    ResistorPreset("4.7kΩ", 4_700.0),
    ResistorPreset("10kΩ", 10_000.0),
    ResistorPreset("100kΩ", 100_000.0),
    ResistorPreset("1MΩ", 1_000_000.0)
)

data class ResistorCalculationResult(
    val ohms: Double,
    val tolerancePercent: Double,
    val tcrPpm: Int?,
    val minOhms: Double,
    val maxOhms: Double,
    val formattedValue: String,
    val shorthandCode: String,
    val equationBreakdown: String
)

fun formatResistanceOhms(ohms: Double): String {
    if (ohms.isNaN() || ohms.isInfinite() || ohms < 0.0) return "—"
    val absVal = abs(ohms)
    val (value, unit) = when {
        absVal >= 1_000_000_000.0 -> ohms / 1_000_000_000.0 to "GΩ"
        absVal >= 1_000_000.0 -> ohms / 1_000_000.0 to "MΩ"
        absVal >= 1_000.0 -> ohms / 1_000.0 to "kΩ"
        else -> ohms to "Ω"
    }
    val formatted = when {
        value == 0.0 -> "0"
        value >= 100 -> String.format(Locale.US, "%.1f", value)
        else -> String.format(Locale.US, "%.2f", value)
    }.trimEnd('0').trimEnd('.')
    return "$formatted $unit"
}

fun formatResistanceShorthand(ohms: Double): String {
    if (ohms <= 0.0 || ohms.isNaN() || ohms.isInfinite()) return "0R"
    val (num, suffix) = when {
        ohms >= 1_000_000.0 -> ohms / 1_000_000.0 to "M"
        ohms >= 1_000.0 -> ohms / 1_000.0 to "K"
        else -> ohms to "R"
    }
    val clean = String.format(Locale.US, "%.2f", num).trimEnd('0').trimEnd('.')
    return if (clean.contains('.')) {
        val parts = clean.split('.')
        "${parts[0]}$suffix${parts[1]}"
    } else {
        "$clean$suffix"
    }
}

fun calculateResistorFromBands(
    bandCount: ResistorBandCount,
    band1: ResistorColorSpec,
    band2: ResistorColorSpec,
    band3: ResistorColorSpec,
    multiplierBand: ResistorColorSpec,
    toleranceBand: ResistorColorSpec,
    tcrBand: ResistorColorSpec
): ResistorCalculationResult {
    val d1 = band1.digit ?: 0
    val d2 = band2.digit ?: 0
    val d3 = band3.digit ?: 0
    val mult = multiplierBand.multiplier ?: 1.0
    val tol = toleranceBand.tolerance ?: 5.0
    val tcr = if (bandCount == ResistorBandCount.SIX) tcrBand.tcrPpm else null

    val sigDigits = if (bandCount == ResistorBandCount.FOUR) (d1 * 10 + d2) else (d1 * 100 + d2 * 10 + d3)
    val ohms = sigDigits * mult
    val minOhms = ohms * (1.0 - tol / 100.0)
    val maxOhms = ohms * (1.0 + tol / 100.0)

    val equation = if (bandCount == ResistorBandCount.FOUR) {
        "($d1$d2) × ${formatMultiplierPlain(mult)} = ${formatResistanceOhms(ohms)}"
    } else {
        "($d1$d2$d3) × ${formatMultiplierPlain(mult)} = ${formatResistanceOhms(ohms)}"
    }

    return ResistorCalculationResult(
        ohms = ohms,
        tolerancePercent = tol,
        tcrPpm = tcr,
        minOhms = minOhms,
        maxOhms = maxOhms,
        formattedValue = formatResistanceOhms(ohms),
        shorthandCode = formatResistanceShorthand(ohms),
        equationBreakdown = equation
    )
}

private fun formatMultiplierPlain(m: Double): String = when {
    m >= 1_000_000_000.0 -> "1G"
    m >= 1_000_000.0 -> "${(m / 1_000_000.0).roundToInt()}M"
    m >= 1_000.0 -> "${(m / 1_000.0).roundToInt()}k"
    m >= 1.0 -> m.roundToInt().toString()
    else -> String.format(Locale.US, "%.2f", m).trimEnd('0').trimEnd('.')
}

data class SolvedResistorBands(
    val band1: ResistorColorSpec,
    val band2: ResistorColorSpec,
    val band3: ResistorColorSpec,
    val multiplier: ResistorColorSpec
)

/**
 * Reverse lookup: computes the nearest valid IEC color bands for a target resistance in Ohms.
 */
fun solveBandsFromOhms(
    targetOhms: Double,
    bandCount: ResistorBandCount
): SolvedResistorBands? {
    if (targetOhms <= 0.0 || targetOhms.isNaN() || targetOhms.isInfinite()) return null
    val digitCount = if (bandCount == ResistorBandCount.FOUR) 2 else 3
    val rawExp = floor(log10(targetOhms)).toInt() - (digitCount - 1)
    val clampedExp = rawExp.coerceIn(-2, 9)
    val multValue = 10.0.pow(clampedExp)
    val scaled = (targetOhms / multValue).roundToInt()

    val maxScaled = if (digitCount == 2) 99 else 999
    val minScaled = if (digitCount == 2) 10 else 100

    var finalScaled = scaled
    var finalExp = clampedExp
    if (finalScaled > maxScaled) {
        finalScaled = (finalScaled / 10.0).roundToInt()
        finalExp = (finalExp + 1).coerceAtMost(9)
    } else if (finalScaled < minScaled && finalExp > -2) {
        finalScaled = (targetOhms / 10.0.pow(finalExp - 1)).roundToInt().coerceIn(minScaled, maxScaled)
        finalExp -= 1
    }

    val digitStr = finalScaled.toString().padStart(digitCount, '0')
    val d1 = digitStr[0].digitToInt().coerceIn(0, 9)
    val d2 = digitStr[1].digitToInt().coerceIn(0, 9)
    val d3 = if (digitCount == 3) digitStr[2].digitToInt().coerceIn(0, 9) else 0

    val multSpec = resistorColorSpecs.firstOrNull { spec ->
        spec.multiplier != null && abs(spec.multiplier - 10.0.pow(finalExp)) < 1e-6 * 10.0.pow(finalExp).coerceAtLeast(1.0)
    } ?: resistorColorSpecs[0]

    return SolvedResistorBands(
        band1 = resistorColorSpecs[d1],
        band2 = resistorColorSpecs[d2],
        band3 = resistorColorSpecs[d3],
        multiplier = multSpec
    )
}
