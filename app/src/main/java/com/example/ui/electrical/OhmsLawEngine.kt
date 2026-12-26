package com.example.ui.electrical

import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

enum class OhmVariable(
    val symbol: String,
    val labelAr: String,
    val unitLabelAr: String,
    val units: List<OhmUnit>
) {
    VOLTAGE(
        symbol = "V",
        labelAr = "الجهد",
        unitLabelAr = "فولت",
        units = listOf(
            OhmUnit("mV", 0.001),
            OhmUnit("V", 1.0),
            OhmUnit("kV", 1000.0)
        )
    ),
    CURRENT(
        symbol = "I",
        labelAr = "التيار",
        unitLabelAr = "أمبير",
        units = listOf(
            OhmUnit("mA", 0.001),
            OhmUnit("A", 1.0),
            OhmUnit("kA", 1000.0)
        )
    ),
    RESISTANCE(
        symbol = "R",
        labelAr = "المقاومة",
        unitLabelAr = "أوم",
        units = listOf(
            OhmUnit("mΩ", 0.001),
            OhmUnit("Ω", 1.0),
            OhmUnit("kΩ", 1000.0),
            OhmUnit("MΩ", 1_000_000.0)
        )
    ),
    POWER(
        symbol = "P",
        labelAr = "القدرة",
        unitLabelAr = "واط",
        units = listOf(
            OhmUnit("mW", 0.001),
            OhmUnit("W", 1.0),
            OhmUnit("kW", 1000.0),
            OhmUnit("HP", 745.7)
        )
    );

    val defaultUnit: OhmUnit
        get() = units.firstOrNull { it.multiplier == 1.0 } ?: units.first()

    val referenceFormulas: List<String>
        get() = when (this) {
            VOLTAGE -> listOf("V = I × R", "V = P / I", "V = √(P × R)")
            CURRENT -> listOf("I = V / R", "I = P / V", "I = √(P / R)")
            RESISTANCE -> listOf("R = V / I", "R = V² / P", "R = P / I²")
            POWER -> listOf("P = V × I", "P = I² × R", "P = V² / R")
        }
}

data class OhmUnit(
    val symbol: String,
    val multiplier: Double
)

data class OhmFormulaStep(
    val target: OhmVariable,
    val equation: String,
    val substitution: String
)

enum class OhmSafetyLevel {
    SAFE,
    CAUTION,
    HIGH_HAZARD
}

data class OhmSafetyInfo(
    val level: OhmSafetyLevel,
    val messageAr: String
)

data class OhmsLawResult(
    val voltageV: Double? = null,
    val currentA: Double? = null,
    val resistanceOhm: Double? = null,
    val powerW: Double? = null,
    val solvedFrom: Pair<OhmVariable, OhmVariable>? = null,
    val formulaSteps: List<OhmFormulaStep> = emptyList(),
    val safetyInfo: OhmSafetyInfo? = null,
    val errorMessageAr: String? = null
) {
    val isValid: Boolean
        get() = errorMessageAr == null && voltageV != null && currentA != null &&
            resistanceOhm != null && powerW != null

    fun baseValue(variable: OhmVariable): Double? = when (variable) {
        OhmVariable.VOLTAGE -> voltageV
        OhmVariable.CURRENT -> currentA
        OhmVariable.RESISTANCE -> resistanceOhm
        OhmVariable.POWER -> powerW
    }
}

data class OhmPreset(
    val id: String,
    val labelAr: String,
    val firstVar: OhmVariable,
    val firstText: String,
    val firstUnitSymbol: String,
    val secondVar: OhmVariable,
    val secondText: String,
    val secondUnitSymbol: String
)

data class OhmHistoryEntry(
    val id: Long,
    val summaryLabel: String,
    val voltageV: Double,
    val currentA: Double,
    val resistanceOhm: Double,
    val powerW: Double,
    val firstVar: OhmVariable,
    val secondVar: OhmVariable
)

val defaultOhmPresets = listOf(
    OhmPreset("home_220", "منزلي 220V", OhmVariable.VOLTAGE, "220", "V", OhmVariable.CURRENT, "10", "A"),
    OhmPreset("led_5v", "دائرة LED", OhmVariable.VOLTAGE, "5", "V", OhmVariable.CURRENT, "20", "mA"),
    OhmPreset("car_12v", "سيارة 12V", OhmVariable.VOLTAGE, "12", "V", OhmVariable.POWER, "60", "W"),
    OhmPreset("heater", "سخان 2kW", OhmVariable.VOLTAGE, "220", "V", OhmVariable.POWER, "2", "kW"),
    OhmPreset("industrial", "صناعي 380V", OhmVariable.VOLTAGE, "380", "V", OhmVariable.CURRENT, "15", "A")
)

fun formatOhmNumber(value: Double?, maxDecimals: Int = 2): String {
    if (value == null || value.isNaN() || value.isInfinite()) return "—"
    val absVal = abs(value)
    return when {
        absVal == 0.0 -> "0"
        absVal >= 10000 -> String.format(Locale.US, "%,.0f", value)
        absVal >= 100 -> String.format(Locale.US, "%,.1f", value)
        absVal >= 1 -> String.format(Locale.US, "%.${maxDecimals}f", value)
        absVal >= 0.001 -> String.format(Locale.US, "%.4f", value)
        else -> String.format(Locale.US, "%.2e", value)
    }.trimEnd('0').trimEnd('.')
        .let { if (it.isEmpty() || it == "-") "0" else it }
}

fun formatAutoUnit(variable: OhmVariable, baseValue: Double?): String {
    if (baseValue == null || baseValue.isNaN() || baseValue.isInfinite()) return "—"
    val absVal = abs(baseValue)
    val selectedUnit = when (variable) {
        OhmVariable.VOLTAGE -> when {
            absVal in 0.00001..0.9999 -> variable.units[0] // mV
            absVal >= 1000 -> variable.units[2] // kV
            else -> variable.units[1] // V
        }
        OhmVariable.CURRENT -> when {
            absVal in 0.00001..0.9999 -> variable.units[0] // mA
            absVal >= 1000 -> variable.units[2] // kA
            else -> variable.units[1] // A
        }
        OhmVariable.RESISTANCE -> when {
            absVal >= 1_000_000 -> variable.units[3] // MΩ
            absVal >= 1_000 -> variable.units[2] // kΩ
            absVal in 0.00001..0.9999 -> variable.units[0] // mΩ
            else -> variable.units[1] // Ω
        }
        OhmVariable.POWER -> when {
            absVal >= 1_000 -> variable.units[2] // kW
            absVal in 0.00001..0.9999 -> variable.units[0] // mW
            else -> variable.units[1] // W
        }
    }
    val converted = baseValue / selectedUnit.multiplier
    return "${formatOhmNumber(converted)} ${selectedUnit.symbol}"
}

/**
 * Solves all 4 Ohm's Law quantities (Voltage, Current, Resistance, Power)
 * given two active variables converted to SI base units (V, A, Ω, W).
 */
fun solveOhmsLaw(
    activePair: List<OhmVariable>,
    valuesInBaseUnits: Map<OhmVariable, Double>
): OhmsLawResult {
    val validVars = activePair.filter { valuesInBaseUnits[it] != null }
    if (validVars.size < 2) {
        return OhmsLawResult(
            voltageV = valuesInBaseUnits[OhmVariable.VOLTAGE],
            currentA = valuesInBaseUnits[OhmVariable.CURRENT],
            resistanceOhm = valuesInBaseUnits[OhmVariable.RESISTANCE],
            powerW = valuesInBaseUnits[OhmVariable.POWER]
        )
    }

    val pairSet = setOf(validVars[0], validVars[1])
    val v = valuesInBaseUnits[OhmVariable.VOLTAGE]
    val i = valuesInBaseUnits[OhmVariable.CURRENT]
    val r = valuesInBaseUnits[OhmVariable.RESISTANCE]
    val p = valuesInBaseUnits[OhmVariable.POWER]

    // Negative value guards
    if (r != null && OhmVariable.RESISTANCE in pairSet && r <= 0.0) {
        return OhmsLawResult(errorMessageAr = "المقاومة يجب أن تكون أكبر من الصفر.")
    }
    if (p != null && OhmVariable.POWER in pairSet && p < 0.0) {
        return OhmsLawResult(errorMessageAr = "القدرة الكهربائية لا يمكن أن تكون سالبة.")
    }
    if (v != null && OhmVariable.VOLTAGE in pairSet && v < 0.0) {
        return OhmsLawResult(errorMessageAr = "يرجى إدخال قيمة موجبة للجهد.")
    }
    if (i != null && OhmVariable.CURRENT in pairSet && i < 0.0) {
        return OhmsLawResult(errorMessageAr = "يرجى إدخال قيمة موجبة للتيار.")
    }

    val solvedV: Double
    val solvedI: Double
    val solvedR: Double
    val solvedP: Double
    val steps = mutableListOf<OhmFormulaStep>()

    when (pairSet) {
        setOf(OhmVariable.VOLTAGE, OhmVariable.CURRENT) -> {
            solvedV = v!!
            solvedI = i!!
            if (solvedI == 0.0) {
                return OhmsLawResult(
                    voltageV = solvedV,
                    currentA = 0.0,
                    powerW = 0.0,
                    errorMessageAr = "لا يمكن حساب المقاومة عند تيار يساوي صفراً (دائرة مفتوحة)."
                )
            }
            solvedR = solvedV / solvedI
            solvedP = solvedV * solvedI
            steps += OhmFormulaStep(
                OhmVariable.RESISTANCE,
                "R = V / I",
                "${formatOhmNumber(solvedV)} ÷ ${formatOhmNumber(solvedI)} = ${formatOhmNumber(solvedR)} Ω"
            )
            steps += OhmFormulaStep(
                OhmVariable.POWER,
                "P = V × I",
                "${formatOhmNumber(solvedV)} × ${formatOhmNumber(solvedI)} = ${formatOhmNumber(solvedP)} W"
            )
        }

        setOf(OhmVariable.VOLTAGE, OhmVariable.RESISTANCE) -> {
            solvedV = v!!
            solvedR = r!!
            solvedI = solvedV / solvedR
            solvedP = (solvedV * solvedV) / solvedR
            steps += OhmFormulaStep(
                OhmVariable.CURRENT,
                "I = V / R",
                "${formatOhmNumber(solvedV)} ÷ ${formatOhmNumber(solvedR)} = ${formatOhmNumber(solvedI)} A"
            )
            steps += OhmFormulaStep(
                OhmVariable.POWER,
                "P = V² / R",
                "${formatOhmNumber(solvedV)}² ÷ ${formatOhmNumber(solvedR)} = ${formatOhmNumber(solvedP)} W"
            )
        }

        setOf(OhmVariable.VOLTAGE, OhmVariable.POWER) -> {
            solvedV = v!!
            solvedP = p!!
            if (solvedV == 0.0) {
                return OhmsLawResult(errorMessageAr = "لا يمكن القسمة على جهد يساوي صفراً.")
            }
            if (solvedP == 0.0) {
                return OhmsLawResult(
                    voltageV = solvedV,
                    currentA = 0.0,
                    powerW = 0.0,
                    errorMessageAr = "القدرة صفر تعني عدم مرور تيار (دائرة مفتوحة)."
                )
            }
            solvedI = solvedP / solvedV
            solvedR = (solvedV * solvedV) / solvedP
            steps += OhmFormulaStep(
                OhmVariable.CURRENT,
                "I = P / V",
                "${formatOhmNumber(solvedP)} ÷ ${formatOhmNumber(solvedV)} = ${formatOhmNumber(solvedI)} A"
            )
            steps += OhmFormulaStep(
                OhmVariable.RESISTANCE,
                "R = V² / P",
                "${formatOhmNumber(solvedV)}² ÷ ${formatOhmNumber(solvedP)} = ${formatOhmNumber(solvedR)} Ω"
            )
        }

        setOf(OhmVariable.CURRENT, OhmVariable.RESISTANCE) -> {
            solvedI = i!!
            solvedR = r!!
            solvedV = solvedI * solvedR
            solvedP = solvedI * solvedI * solvedR
            steps += OhmFormulaStep(
                OhmVariable.VOLTAGE,
                "V = I × R",
                "${formatOhmNumber(solvedI)} × ${formatOhmNumber(solvedR)} = ${formatOhmNumber(solvedV)} V"
            )
            steps += OhmFormulaStep(
                OhmVariable.POWER,
                "P = I² × R",
                "${formatOhmNumber(solvedI)}² × ${formatOhmNumber(solvedR)} = ${formatOhmNumber(solvedP)} W"
            )
        }

        setOf(OhmVariable.CURRENT, OhmVariable.POWER) -> {
            solvedI = i!!
            solvedP = p!!
            if (solvedI == 0.0) {
                return OhmsLawResult(errorMessageAr = "لا يمكن القسمة على تيار يساوي صفراً.")
            }
            solvedV = solvedP / solvedI
            solvedR = solvedP / (solvedI * solvedI)
            steps += OhmFormulaStep(
                OhmVariable.VOLTAGE,
                "V = P / I",
                "${formatOhmNumber(solvedP)} ÷ ${formatOhmNumber(solvedI)} = ${formatOhmNumber(solvedV)} V"
            )
            steps += OhmFormulaStep(
                OhmVariable.RESISTANCE,
                "R = P / I²",
                "${formatOhmNumber(solvedP)} ÷ ${formatOhmNumber(solvedI)}² = ${formatOhmNumber(solvedR)} Ω"
            )
        }

        setOf(OhmVariable.RESISTANCE, OhmVariable.POWER) -> {
            solvedR = r!!
            solvedP = p!!
            solvedV = sqrt(solvedP * solvedR)
            solvedI = sqrt(solvedP / solvedR)
            steps += OhmFormulaStep(
                OhmVariable.VOLTAGE,
                "V = √(P × R)",
                "√(${formatOhmNumber(solvedP)} × ${formatOhmNumber(solvedR)}) = ${formatOhmNumber(solvedV)} V"
            )
            steps += OhmFormulaStep(
                OhmVariable.CURRENT,
                "I = √(P / R)",
                "√(${formatOhmNumber(solvedP)} ÷ ${formatOhmNumber(solvedR)}) = ${formatOhmNumber(solvedI)} A"
            )
        }

        else -> return OhmsLawResult()
    }

    val safety = when {
        solvedV >= 120.0 || solvedI >= 20.0 || solvedP >= 3500.0 -> OhmSafetyInfo(
            level = OhmSafetyLevel.HIGH_HAZARD,
            messageAr = "تنبيه سلامة: الجهد أو التيار مرتفع؛ استخدم قاطع حماية ومقطع سلك مناسب والتزم بإجراءات العزل."
        )
        solvedV >= 50.0 || solvedI >= 10.0 || solvedP >= 1500.0 -> OhmSafetyInfo(
            level = OhmSafetyLevel.CAUTION,
            messageAr = "ملاحظة فنية: حمل متوسط إلى مرتفع؛ تأكد من شد التوصيلات وتحقق من هبوط الجهد."
        )
        else -> OhmSafetyInfo(
            level = OhmSafetyLevel.SAFE,
            messageAr = "نطاق تشغيل منخفض وآمن نسبياً للدوائر الإلكترونية أو الأحمال الخفيفة."
        )
    }

    return OhmsLawResult(
        voltageV = solvedV,
        currentA = solvedI,
        resistanceOhm = solvedR,
        powerW = solvedP,
        solvedFrom = validVars[0] to validVars[1],
        formulaSteps = steps,
        safetyInfo = safety
    )
}
