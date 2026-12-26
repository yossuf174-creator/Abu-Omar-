package com.example.ui.electrical

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class ConductorMaterial(val labelAr: String, val symbol: String, val resistivity20C: Double) {
    COPPER("نحاس (Cu)", "Cu", 0.01724),
    ALUMINUM("ألمنيوم (Al)", "Al", 0.02826)
}

enum class InsulationType(
    val labelAr: String,
    val maxTempC: Int,
    val ampacityMultiplier: Double
) {
    PVC("عزل PVC (70°C)", 70, 1.0),
    XLPE("عزل XLPE (90°C)", 90, 1.22)
}

enum class InstallationMethod(val labelAr: String, val ampacityFactor: Double) {
    CONDUIT("داخل مواسير / جدار", 0.85),
    OPEN_TRAY("ظاهر / مجرى هوائي", 1.00),
    BURIED("مدفون في الأرض", 1.05)
}

enum class AmbientTempOption(val tempC: Int, val labelAr: String) {
    T30(30, "30°C"),
    T40(40, "40°C"),
    T45(45, "45°C"),
    T50(50, "50°C")
}

data class WirePreset(
    val labelAr: String,
    val isThreePhase: Boolean,
    val voltage: Double,
    val currentAmps: Double,
    val lengthMeters: Double,
    val maxDropPct: Double,
    val powerFactor: Double
)

val WIRE_PRESETS: List<WirePreset> = listOf(
    WirePreset("إنارة 10A", false, 220.0, 10.0, 25.0, 3.0, 0.95),
    WirePreset("مقابس 16A", false, 220.0, 16.0, 30.0, 3.0, 0.90),
    WirePreset("مكيف 25A", false, 220.0, 25.0, 35.0, 3.0, 0.85),
    WirePreset("سخان 32A", false, 220.0, 32.0, 20.0, 3.0, 1.00),
    WirePreset("محرك 3~ 40A", true, 380.0, 40.0, 45.0, 3.0, 0.82),
    WirePreset("تغذية لوحة 80A", true, 380.0, 80.0, 60.0, 2.5, 0.88)
)

data class StandardCableSpec(
    val areaMm2: Double,
    val awgApprox: String,
    /** Reference copper PVC 70°C free-air/tray ampacity (A) at 30°C */
    val copperBaseAmpacity: Double
)

val STANDARD_CABLE_SPECS: List<StandardCableSpec> = listOf(
    StandardCableSpec(1.0, "17 AWG", 13.5),
    StandardCableSpec(1.5, "15 AWG", 17.5),
    StandardCableSpec(2.5, "13 AWG", 24.0),
    StandardCableSpec(4.0, "11 AWG", 32.0),
    StandardCableSpec(6.0, "9 AWG", 41.0),
    StandardCableSpec(10.0, "7 AWG", 57.0),
    StandardCableSpec(16.0, "5 AWG", 76.0),
    StandardCableSpec(25.0, "3 AWG", 101.0),
    StandardCableSpec(35.0, "2 AWG", 125.0),
    StandardCableSpec(50.0, "1 AWG", 151.0),
    StandardCableSpec(70.0, "2/0 AWG", 192.0),
    StandardCableSpec(95.0, "3/0 AWG", 232.0),
    StandardCableSpec(120.0, "4/0 AWG", 269.0),
    StandardCableSpec(150.0, "300 kcmil", 309.0),
    StandardCableSpec(185.0, "350 kcmil", 353.0),
    StandardCableSpec(240.0, "500 kcmil", 415.0)
)

private val STANDARD_BREAKERS_A = listOf(
    6, 10, 16, 20, 25, 32, 40, 50, 63, 80, 100, 125, 160, 200, 250, 315, 400
)

enum class GoverningCriterion(val labelAr: String) {
    VOLTAGE_DROP("محكوم بهبوط الجهد"),
    AMPACITY("محكوم بالتحمل الحراري"),
    BOTH("متوازن (هبوط + حرارة)"),
    EXCEEDS_MAX("يتجاوز أكبر مقطع قياسي")
}

data class CableCandidateResult(
    val spec: StandardCableSpec,
    val deratedAmpacityA: Double,
    val voltageDropV: Double,
    val voltageDropPct: Double,
    val endVoltageV: Double,
    val powerLossW: Double,
    val meetsDrop: Boolean,
    val meetsAmpacity: Boolean,
    val isRecommended: Boolean
)

data class WireSizingCalculation(
    val hasValidInput: Boolean,
    val isThreePhase: Boolean,
    val material: ConductorMaterial,
    val insulation: InsulationType,
    val installation: InstallationMethod,
    val ambientTempC: Int,
    val currentAmps: Double,
    val lengthMeters: Double,
    val nominalVoltageV: Double,
    val maxDropPct: Double,
    val powerFactor: Double,
    val resistivityOperating: Double,
    val maxAllowableDropV: Double,
    val minAreaByVoltageDropMm2: Double,
    val recommended: CableCandidateResult,
    val minAmpacityOnlySpec: StandardCableSpec?,
    val minDropOnlySpec: StandardCableSpec?,
    val governingCriterion: GoverningCriterion,
    val suggestedBreakerA: Int?,
    val nearbyCandidates: List<CableCandidateResult>,
    val parallelRunsNeeded: Int
)

object WireSizingEngine {

    private fun tempDeratingFactor(ambientC: Int, insulation: InsulationType): Double {
        return when (insulation) {
            InsulationType.PVC -> when {
                ambientC <= 30 -> 1.00
                ambientC <= 40 -> 0.87
                ambientC <= 45 -> 0.79
                else -> 0.71
            }
            InsulationType.XLPE -> when {
                ambientC <= 30 -> 1.00
                ambientC <= 40 -> 0.91
                ambientC <= 45 -> 0.87
                else -> 0.82
            }
        }
    }

    /**
     * Adjusts conductor DC resistivity from 20°C to operating insulation temperature
     * (α_Cu = 0.00393 /°C, α_Al = 0.00403 /°C).
     */
    private fun operatingResistivity(material: ConductorMaterial, insulation: InsulationType): Double {
        val alpha = if (material == ConductorMaterial.COPPER) 0.00393 else 0.00403
        val opTemp = insulation.maxTempC.toDouble()
        return material.resistivity20C * (1.0 + alpha * (opTemp - 20.0))
    }

    private fun deratedAmpacity(
        spec: StandardCableSpec,
        material: ConductorMaterial,
        insulation: InsulationType,
        installation: InstallationMethod,
        ambientTempC: Int
    ): Double {
        val materialFactor = if (material == ConductorMaterial.COPPER) 1.0 else 0.78
        val tempFactor = tempDeratingFactor(ambientTempC, insulation)
        val phaseFactor = 1.0 // Reference baseline kept consistent for clear IEC comparison
        return spec.copperBaseAmpacity *
            materialFactor *
            insulation.ampacityMultiplier *
            installation.ampacityFactor *
            tempFactor *
            phaseFactor
    }

    fun calculate(
        isThreePhase: Boolean,
        material: ConductorMaterial,
        insulation: InsulationType,
        installation: InstallationMethod,
        ambientTempC: Int,
        currentAmps: Double,
        lengthMeters: Double,
        nominalVoltageV: Double,
        maxDropPct: Double,
        powerFactor: Double
    ): WireSizingCalculation {
        val safeVoltage = nominalVoltageV.coerceAtLeast(1.0)
        val safeDropPct = maxDropPct.coerceIn(0.5, 15.0)
        val safePf = powerFactor.coerceIn(0.5, 1.0)
        val safeCurrent = currentAmps.coerceAtLeast(0.0)
        val safeLength = lengthMeters.coerceAtLeast(0.0)
        val hasValidInput = safeCurrent > 0.0 && safeLength > 0.0 && safeVoltage >= 12.0

        val rhoOp = operatingResistivity(material, insulation)
        val phaseMultiplier = if (isThreePhase) sqrt(3.0) else 2.0
        val maxDropV = safeVoltage * (safeDropPct / 100.0)
        val sinPhi = sin(acos(safePf))
        val effectiveCos = cos(acos(safePf))

        val minAreaDrop = if (hasValidInput && maxDropV > 0.0) {
            (phaseMultiplier * safeLength * safeCurrent * rhoOp * effectiveCos) / maxDropV
        } else 0.0

        fun buildCandidate(spec: StandardCableSpec, isRec: Boolean): CableCandidateResult {
            val rPerMeter = rhoOp / spec.areaMm2
            // Small typical AC inductive reactance (~0.00008 Ω/m) for larger multi-core feeders
            val xPerMeter = if (spec.areaMm2 >= 16.0) 0.00008 else 0.0
            val dropV = if (hasValidInput) {
                phaseMultiplier * safeLength * safeCurrent * (rPerMeter * effectiveCos + xPerMeter * sinPhi)
            } else 0.0
            val dropPct = (dropV / safeVoltage) * 100.0
            val endV = (safeVoltage - dropV).coerceAtLeast(0.0)
            val lossFactor = if (isThreePhase) 3.0 else 2.0
            val powerLossW = if (hasValidInput) {
                lossFactor * safeCurrent * safeCurrent * rPerMeter * safeLength
            } else 0.0
            val ampacity = deratedAmpacity(spec, material, insulation, installation, ambientTempC)
            return CableCandidateResult(
                spec = spec,
                deratedAmpacityA = ampacity,
                voltageDropV = dropV,
                voltageDropPct = dropPct,
                endVoltageV = endV,
                powerLossW = powerLossW,
                meetsDrop = dropPct <= safeDropPct + 1e-6,
                meetsAmpacity = ampacity >= safeCurrent,
                isRecommended = isRec
            )
        }

        val allEvaluated = STANDARD_CABLE_SPECS.map { buildCandidate(it, isRec = false) }
        val minAmpSpec = allEvaluated.firstOrNull { it.meetsAmpacity }?.spec
        val minDropSpec = allEvaluated.firstOrNull { it.meetsDrop }?.spec
        val recommendedRaw = allEvaluated.firstOrNull { it.meetsDrop && it.meetsAmpacity }
            ?: allEvaluated.last()
        val recommended = recommendedRaw.copy(isRecommended = true)

        val parallelRunsNeeded = if (hasValidInput && (!recommendedRaw.meetsDrop || !recommendedRaw.meetsAmpacity)) {
            val ratioDrop = recommendedRaw.voltageDropPct / safeDropPct
            val ratioAmp = safeCurrent / recommendedRaw.deratedAmpacityA.coerceAtLeast(1.0)
            kotlin.math.ceil(maxOf(ratioDrop, ratioAmp)).toInt().coerceAtLeast(2)
        } else 1

        val governing = when {
            !recommendedRaw.meetsDrop || !recommendedRaw.meetsAmpacity -> GoverningCriterion.EXCEEDS_MAX
            minAmpSpec != null && minDropSpec != null && minDropSpec.areaMm2 > minAmpSpec.areaMm2 -> GoverningCriterion.VOLTAGE_DROP
            minAmpSpec != null && minDropSpec != null && minAmpSpec.areaMm2 > minDropSpec.areaMm2 -> GoverningCriterion.AMPACITY
            else -> GoverningCriterion.BOTH
        }

        // Standard breaker selection: I_load <= I_breaker <= I_cable_derated (or closest standard)
        val suggestedBreaker = if (hasValidInput) {
            STANDARD_BREAKERS_A.firstOrNull { it >= safeCurrent && it <= recommended.deratedAmpacityA }
                ?: STANDARD_BREAKERS_A.firstOrNull { it >= safeCurrent }
        } else null

        val recIndex = STANDARD_CABLE_SPECS.indexOfFirst { it.areaMm2 == recommended.spec.areaMm2 }
            .coerceAtLeast(0)
        val startIdx = (recIndex - 1).coerceAtLeast(0)
        val endIdx = (recIndex + 2).coerceAtMost(STANDARD_CABLE_SPECS.lastIndex)
        val nearby = (startIdx..endIdx).map { i ->
            allEvaluated[i].copy(isRecommended = i == recIndex)
        }

        return WireSizingCalculation(
            hasValidInput = hasValidInput,
            isThreePhase = isThreePhase,
            material = material,
            insulation = insulation,
            installation = installation,
            ambientTempC = ambientTempC,
            currentAmps = safeCurrent,
            lengthMeters = safeLength,
            nominalVoltageV = safeVoltage,
            maxDropPct = safeDropPct,
            powerFactor = safePf,
            resistivityOperating = rhoOp,
            maxAllowableDropV = maxDropV,
            minAreaByVoltageDropMm2 = minAreaDrop,
            recommended = recommended,
            minAmpacityOnlySpec = minAmpSpec,
            minDropOnlySpec = minDropSpec,
            governingCriterion = governing,
            suggestedBreakerA = suggestedBreaker,
            nearbyCandidates = nearby,
            parallelRunsNeeded = parallelRunsNeeded
        )
    }
}
