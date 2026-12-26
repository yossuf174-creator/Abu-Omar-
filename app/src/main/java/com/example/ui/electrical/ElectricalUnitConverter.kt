package com.example.ui.electrical

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import com.example.data.model.SavedCalcType
import com.example.data.model.SavedCalculationInput
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

private const val WATTS_PER_HP = 745.7

enum class ElectricalConvUnit(
    val symbol: String,
    val labelAr: String,
    val shortDescAr: String
) {
    KILOWATT("kW", "كيلووات", "قدرة كهربائية"),
    WATT("W", "واط", "قدرة فعلية"),
    HORSEPOWER("HP", "حصان", "قدرة ميكانيكية"),
    AMPERE("A", "أمبير", "شدة التيار"),
    VOLT("V", "فولت", "فرق الجهد")
}

enum class ElectricalSystemMode(val labelAr: String, val defaultVoltage: String, val factor: Double) {
    DC("تيار مستمر DC", "12", 1.0),
    SINGLE_PHASE("أحادي الطور 1~", "220", 1.0),
    THREE_PHASE("ثلاثي الطور 3~", "380", sqrt(3.0))
}

private data class ConversionOutputs(
    val kw: Double?,
    val watts: Double?,
    val hp: Double?,
    val amps: Double?,
    val volts: Double?,
    val formulaNote: String
)

private fun unitAccent(unit: ElectricalConvUnit): Color = when (unit) {
    ElectricalConvUnit.KILOWATT -> SafetyOrange
    ElectricalConvUnit.WATT -> ElectricAmber
    ElectricalConvUnit.HORSEPOWER -> SafetyGreen
    ElectricalConvUnit.AMPERE -> ElectricCyan
    ElectricalConvUnit.VOLT -> ElectricBlue
}

private fun formatConvValue(value: Double?): String {
    if (value == null || value.isNaN() || value.isInfinite()) return "—"
    val absVal = abs(value)
    return when {
        absVal == 0.0 -> "0"
        absVal >= 10000 -> String.format(Locale.US, "%,.0f", value)
        absVal >= 100 -> String.format(Locale.US, "%,.1f", value)
        absVal >= 1 -> String.format(Locale.US, "%.2f", value)
        else -> String.format(Locale.US, "%.4f", value)
    }.trimEnd('0').trimEnd('.').let { if (it.isEmpty() || it == "-") "0" else it }
}

private fun computeElectricalConversions(
    sourceUnit: ElectricalConvUnit,
    sourceValue: Double?,
    system: ElectricalSystemMode,
    refVoltage: Double?,
    refCurrent: Double?,
    powerFactor: Double
): ConversionOutputs {
    if (sourceValue == null || sourceValue < 0.0) {
        return ConversionOutputs(null, null, null, null, null, "أدخل قيمة موجبة لبدء التحويل الفوري.")
    }

    val effectivePf = if (system == ElectricalSystemMode.DC) 1.0 else powerFactor.coerceIn(0.1, 1.0)
    val kFactor = system.factor * effectivePf
    val pfTag = if (system == ElectricalSystemMode.DC) "" else " × PF"
    val phaseTag = if (system == ElectricalSystemMode.THREE_PHASE) "√3 × " else ""

    return when (sourceUnit) {
        ElectricalConvUnit.KILOWATT,
        ElectricalConvUnit.WATT,
        ElectricalConvUnit.HORSEPOWER -> {
            val watts = when (sourceUnit) {
                ElectricalConvUnit.KILOWATT -> sourceValue * 1000.0
                ElectricalConvUnit.WATT -> sourceValue
                ElectricalConvUnit.HORSEPOWER -> sourceValue * WATTS_PER_HP
                else -> sourceValue
            }
            val amps = if (refVoltage != null && refVoltage > 0.0) watts / (kFactor * refVoltage) else null
            val volts = if (refCurrent != null && refCurrent > 0.0) watts / (kFactor * refCurrent) else null
            ConversionOutputs(
                kw = watts / 1000.0,
                watts = watts,
                hp = watts / WATTS_PER_HP,
                amps = amps,
                volts = volts,
                formulaNote = "1 kW = 1000 W ≈ 1.341 HP   •   I = P / (${phaseTag}V$pfTag)"
            )
        }

        ElectricalConvUnit.AMPERE -> {
            val v = refVoltage?.takeIf { it > 0.0 }
            val watts = v?.let { sourceValue * it * kFactor }
            ConversionOutputs(
                kw = watts?.div(1000.0),
                watts = watts,
                hp = watts?.div(WATTS_PER_HP),
                amps = sourceValue,
                volts = v,
                formulaNote = "P = ${phaseTag}V × I$pfTag   •   kW = P / 1000   •   HP = P / 745.7"
            )
        }

        ElectricalConvUnit.VOLT -> {
            val i = refCurrent?.takeIf { it > 0.0 }
            val watts = i?.let { sourceValue * it * kFactor }
            ConversionOutputs(
                kw = watts?.div(1000.0),
                watts = watts,
                hp = watts?.div(WATTS_PER_HP),
                amps = i,
                volts = sourceValue,
                formulaNote = "P = ${phaseTag}V × I$pfTag   •   لحساب القدرة اضبط التيار المرجعي (I)"
            )
        }
    }
}

/**
 * Fast bi-directional Electrical Unit Converter between kW, W, HP, A, and V.
 * Supports DC, Single-Phase AC, and Three-Phase AC with adjustable reference Voltage/Current and PF.
 */
@Composable
fun ElectricalUnitConverterSection(
    modifier: Modifier = Modifier,
    onSaveFavorite: ((SavedCalculationInput) -> Unit)? = null
) {
    val context = LocalContext.current

    var selectedUnit by remember { mutableStateOf(ElectricalConvUnit.KILOWATT) }
    var inputText by remember { mutableStateOf("2.2") }
    var systemMode by remember { mutableStateOf(ElectricalSystemMode.SINGLE_PHASE) }
    var refVoltageText by remember { mutableStateOf("220") }
    var refCurrentText by remember { mutableStateOf("10") }
    var powerFactor by remember { mutableFloatStateOf(0.85f) }

    val parsedInput = inputText.trim().replace(',', '.').toDoubleOrNull()
    val parsedVoltage = refVoltageText.trim().replace(',', '.').toDoubleOrNull()
    val parsedCurrent = refCurrentText.trim().replace(',', '.').toDoubleOrNull()

    val outputs = computeElectricalConversions(
        sourceUnit = selectedUnit,
        sourceValue = parsedInput,
        system = systemMode,
        refVoltage = parsedVoltage,
        refCurrent = parsedCurrent,
        powerFactor = powerFactor.toDouble()
    )

    val copyText: (String) -> Unit = { text ->
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("ElectricalConversion", text))
        Toast.makeText(context, R.string.unit_conv_copied, Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 680.dp)
            .testTag("unit_converter_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.unit_conv_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.unit_conv_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Electrical System Mode Switcher (DC / 1~ / 3~)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ElectricalSystemMode.entries.forEach { mode ->
                val selected = systemMode == mode
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable {
                            systemMode = mode
                            refVoltageText = mode.defaultVoltage
                        }
                        .testTag("conv_system_${mode.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = mode.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3. Main Input Card with Unit Chips & Quick Presets
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.25.dp, unitAccent(selectedUnit).copy(alpha = 0.55f)),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.unit_conv_select_source),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ElectricalConvUnit.entries) { unit ->
                        val isSelected = selectedUnit == unit
                        val accent = unitAccent(unit)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedUnit = unit },
                            label = {
                                Text(
                                    text = "${unit.labelAr} (${unit.symbol})",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("conv_unit_${unit.symbol.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { raw ->
                            inputText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        },
                        label = { Text("${selectedUnit.labelAr} (${selectedUnit.symbol})") },
                        suffix = {
                            Text(
                                text = selectedUnit.symbol,
                                fontWeight = FontWeight.ExtraBold,
                                color = unitAccent(selectedUnit)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = unitAccent(selectedUnit),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("unit_conv_input")
                    )

                    OutlinedButton(
                        onClick = { inputText = "" },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("unit_conv_clear_button")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.ohm_reset_button),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Quick numeric values for rapid field conversion
                val quickValues = when (selectedUnit) {
                    ElectricalConvUnit.KILOWATT -> listOf("0.5", "1", "1.5", "2.2", "5", "10")
                    ElectricalConvUnit.WATT -> listOf("100", "500", "1000", "1500", "2000", "3000")
                    ElectricalConvUnit.HORSEPOWER -> listOf("0.5", "1", "2", "3", "5", "10")
                    ElectricalConvUnit.AMPERE -> listOf("5", "10", "16", "20", "32", "63")
                    ElectricalConvUnit.VOLT -> listOf("12", "24", "110", "220", "380", "400")
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickValues) { preset ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { inputText = preset }
                        ) {
                            Text(
                                text = "$preset ${selectedUnit.symbol}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Reference Electrical Parameters (Voltage / Current / Power Factor)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.unit_conv_ref_params),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = refVoltageText,
                        onValueChange = { raw -> refVoltageText = raw.filter { it.isDigit() || it == '.' } },
                        label = { Text(stringResource(R.string.unit_conv_ref_voltage)) },
                        suffix = { Text("V", fontWeight = FontWeight.Bold) },
                        enabled = selectedUnit != ElectricalConvUnit.VOLT,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = refCurrentText,
                        onValueChange = { raw -> refCurrentText = raw.filter { it.isDigit() || it == '.' } },
                        label = { Text(stringResource(R.string.unit_conv_ref_current)) },
                        suffix = { Text("A", fontWeight = FontWeight.Bold) },
                        enabled = selectedUnit != ElectricalConvUnit.AMPERE,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quick Voltage Presets
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val voltages = listOf("12", "24", "110", "220", "380", "400")
                    items(voltages) { v ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (refVoltageText == v) ElectricBlue.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                0.75.dp,
                                if (refVoltageText == v) ElectricBlue else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { refVoltageText = v }
                        ) {
                            Text(
                                text = "${v}V",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (refVoltageText == v) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Power Factor Slider (only for AC modes)
                AnimatedVisibility(visible = systemMode != ElectricalSystemMode.DC) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.unit_conv_pf_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f", powerFactor),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = powerFactor,
                            onValueChange = { powerFactor = it },
                            valueRange = 0.5f..1.0f,
                            steps = 9,
                            modifier = Modifier.testTag("unit_conv_pf_slider")
                        )
                    }
                }
            }
        }

        // 5. All 5 Live Converted Result Cards
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.unit_conv_results_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onSaveFavorite != null) {
                        Button(
                            onClick = {
                                val kwStr = formatConvValue(outputs.kw)
                                val wStr = formatConvValue(outputs.watts)
                                val hpStr = formatConvValue(outputs.hp)
                                val aStr = formatConvValue(outputs.amps)
                                val vStr = formatConvValue(outputs.volts)
                                val pfPart = if (systemMode != ElectricalSystemMode.DC) {
                                    "  •  PF: ${String.format(Locale.US, "%.2f", powerFactor)}"
                                } else ""
                                onSaveFavorite(
                                    SavedCalculationInput(
                                        type = SavedCalcType.POWER,
                                        title = "تحويل قدرة (${systemMode.labelAr})",
                                        primaryValue = "$kwStr kW  ≈  $hpStr HP",
                                        summary = "kW: $kwStr  |  W: $wStr  |  HP: $hpStr  |  A: $aStr  |  V: $vStr",
                                        detailsText = "النظام: ${systemMode.labelAr}$pfPart\n${outputs.formulaNote}"
                                    )
                                )
                            },
                            enabled = parsedInput != null && parsedInput > 0.0,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("unit_conv_save_favorite_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.fav_save_button),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("تحويل الوحدات الكهربائية (${systemMode.labelAr}):")
                                appendLine("كيلووات (kW): ${formatConvValue(outputs.kw)}")
                                appendLine("واط (W): ${formatConvValue(outputs.watts)}")
                                appendLine("حصان (HP): ${formatConvValue(outputs.hp)}")
                                appendLine("أمبير (A): ${formatConvValue(outputs.amps)}")
                                appendLine("فولت (V): ${formatConvValue(outputs.volts)}")
                            }
                            copyText(summary)
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("unit_conv_copy_all_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.copy_all), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val itemsList = listOf(
                ElectricalConvUnit.KILOWATT to outputs.kw,
                ElectricalConvUnit.WATT to outputs.watts,
                ElectricalConvUnit.HORSEPOWER to outputs.hp,
                ElectricalConvUnit.AMPERE to outputs.amps,
                ElectricalConvUnit.VOLT to outputs.volts
            )

            itemsList.forEach { (unit, value) ->
                val formatted = formatConvValue(value)
                val accent = unitAccent(unit)
                val isSource = unit == selectedUnit
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSource) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSource) 1.5.dp else 1.dp,
                        color = if (isSource) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    tonalElevation = if (isSource) 2.dp else 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedUnit = unit
                            if (value != null) inputText = formatted.replace(",", "")
                        }
                        .testTag("conv_result_${unit.symbol.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.18f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = unit.symbol,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                        color = accent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = unit.labelAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isSource) stringResource(R.string.unit_conv_source_badge) else unit.shortDescAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSource) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedContent(
                                targetState = "$formatted ${unit.symbol}",
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(110)) },
                                label = "conv_val_${unit.symbol}"
                            ) { display ->
                                Text(
                                    text = display,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSource) accent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { copyText("$formatted ${unit.symbol}") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = stringResource(R.string.ohm_copy_results_button),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Active Conversion Formula Reference
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Functions,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = outputs.formulaNote,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
