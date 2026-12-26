package com.example.ui.electrical

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.R
import com.example.data.model.SavedCalcType
import com.example.data.model.SavedCalculationInput
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange
import java.util.Locale

/**
 * Interactive, comprehensive Ohm's Law & Power calculator section supporting
 * Voltage (V), Current (I), Resistance (R), and Power (P) with unit conversion,
 * smart 2-input solving, animated schematic, interactive formula wheel,
 * step-by-step equations, safety guidance, and calculation history.
 */
@Composable
fun OhmsLawCalculatorSection(
    modifier: Modifier = Modifier,
    onSaveFavorite: ((SavedCalculationInput) -> Unit)? = null
) {
    val context = LocalContext.current

    val rawInputs = remember {
        mutableStateMapOf(
            OhmVariable.VOLTAGE to "220",
            OhmVariable.CURRENT to "10",
            OhmVariable.RESISTANCE to "",
            OhmVariable.POWER to ""
        )
    }
    val selectedUnits = remember {
        mutableStateMapOf(
            OhmVariable.VOLTAGE to OhmVariable.VOLTAGE.defaultUnit,
            OhmVariable.CURRENT to OhmVariable.CURRENT.defaultUnit,
            OhmVariable.RESISTANCE to OhmVariable.RESISTANCE.defaultUnit,
            OhmVariable.POWER to OhmVariable.POWER.defaultUnit
        )
    }
    // Tracks the two most recently edited non-empty variables
    val activePair = remember {
        mutableStateListOf(OhmVariable.VOLTAGE, OhmVariable.CURRENT)
    }

    var selectedPresetId by remember { mutableStateOf<String?>("home_220") }
    var selectedWheelVariable by remember { mutableStateOf(OhmVariable.POWER) }
    var nextHistoryId by remember { mutableLongStateOf(1L) }
    val historyEntries = remember { mutableStateListOf<OhmHistoryEntry>() }

    // Convert active numeric inputs to SI base units (V, A, Ω, W)
    val baseValues = OhmVariable.entries.mapNotNull { variable ->
        val raw = rawInputs[variable]?.trim()?.replace(',', '.') ?: ""
        val parsed = raw.toDoubleOrNull()
        val unit = selectedUnits[variable] ?: variable.defaultUnit
        if (parsed != null) variable to (parsed * unit.multiplier) else null
    }.toMap()

    val result = solveOhmsLaw(activePair.toList(), baseValues)

    val onValueEdited: (OhmVariable, String) -> Unit = { variable, newValue ->
        val sanitized = newValue.filter { it.isDigit() || it == '.' || it == ',' }
        rawInputs[variable] = sanitized
        selectedPresetId = null

        val isNumeric = sanitized.trim().replace(',', '.').toDoubleOrNull() != null
        if (isNumeric) {
            if (activePair.contains(variable)) {
                activePair.remove(variable)
                activePair.add(variable)
            } else {
                if (activePair.size >= 2) {
                    val removed = activePair.removeAt(0)
                    rawInputs[removed] = ""
                }
                activePair.add(variable)
            }
        } else if (sanitized.isBlank()) {
            activePair.remove(variable)
        }
    }

    val applyPreset: (OhmPreset) -> Unit = { preset ->
        selectedPresetId = preset.id
        OhmVariable.entries.forEach { variable ->
            rawInputs[variable] = ""
            selectedUnits[variable] = variable.defaultUnit
        }
        selectedUnits[preset.firstVar] = preset.firstVar.units
            .firstOrNull { it.symbol == preset.firstUnitSymbol } ?: preset.firstVar.defaultUnit
        selectedUnits[preset.secondVar] = preset.secondVar.units
            .firstOrNull { it.symbol == preset.secondUnitSymbol } ?: preset.secondVar.defaultUnit
        rawInputs[preset.firstVar] = preset.firstText
        rawInputs[preset.secondVar] = preset.secondText
        activePair.clear()
        activePair.add(preset.firstVar)
        activePair.add(preset.secondVar)
    }

    val resetCalculator: () -> Unit = {
        selectedPresetId = null
        OhmVariable.entries.forEach { rawInputs[it] = "" }
        activePair.clear()
    }

    val copyResults: () -> Unit = {
        if (result.isValid) {
            val summary = buildString {
                appendLine("نتائج حاسبة قانون أوم والقدرة:")
                appendLine("الجهد (V): ${formatAutoUnit(OhmVariable.VOLTAGE, result.voltageV)}")
                appendLine("التيار (I): ${formatAutoUnit(OhmVariable.CURRENT, result.currentA)}")
                appendLine("المقاومة (R): ${formatAutoUnit(OhmVariable.RESISTANCE, result.resistanceOhm)}")
                appendLine("القدرة (P): ${formatAutoUnit(OhmVariable.POWER, result.powerW)}")
                result.formulaSteps.forEach { step ->
                    appendLine("• ${step.equation}: ${step.substitution}")
                }
            }
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("OhmsLawResult", summary))
            Toast.makeText(context, R.string.ohm_results_copied, Toast.LENGTH_SHORT).show()
        }
    }

    val saveToHistory: () -> Unit = {
        if (result.isValid && result.solvedFrom != null) {
            val entry = OhmHistoryEntry(
                id = nextHistoryId++,
                summaryLabel = "${formatAutoUnit(OhmVariable.VOLTAGE, result.voltageV)} · ${formatAutoUnit(OhmVariable.CURRENT, result.currentA)} · ${formatAutoUnit(OhmVariable.POWER, result.powerW)}",
                voltageV = result.voltageV!!,
                currentA = result.currentA!!,
                resistanceOhm = result.resistanceOhm!!,
                powerW = result.powerW!!,
                firstVar = result.solvedFrom.first,
                secondVar = result.solvedFrom.second
            )
            historyEntries.add(0, entry)
            if (historyEntries.size > 8) historyEntries.removeAt(historyEntries.lastIndex)
            if (onSaveFavorite != null) {
                val vStr = formatAutoUnit(OhmVariable.VOLTAGE, result.voltageV)
                val iStr = formatAutoUnit(OhmVariable.CURRENT, result.currentA)
                val rStr = formatAutoUnit(OhmVariable.RESISTANCE, result.resistanceOhm)
                val pStr = formatAutoUnit(OhmVariable.POWER, result.powerW)
                val details = buildString {
                    if (result.formulaSteps.isNotEmpty()) {
                        appendLine("خطوات الحساب:")
                        result.formulaSteps.forEach { step ->
                            appendLine("• ${step.target.labelAr}: ${step.equation} (${step.substitution})")
                        }
                    }
                    result.safetyInfo?.let {
                        appendLine("السلامة: ${it.messageAr}")
                    }
                }.trim()
                onSaveFavorite(
                    SavedCalculationInput(
                        type = SavedCalcType.OHM_LAW,
                        title = "قانون أوم ($vStr / $iStr)",
                        primaryValue = "$vStr · $iStr · $pStr",
                        summary = "V: $vStr  |  I: $iStr  |  R: $rStr  |  P: $pStr",
                        detailsText = details
                    )
                )
            } else {
                Toast.makeText(context, R.string.ohm_saved_to_history, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 680.dp)
            .testTag("ohm_law_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Card
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ElectricBolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ohm_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.ohm_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Quick Presets
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.ohm_presets_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(items = defaultOhmPresets, key = { it.id }) { preset ->
                    FilterChip(
                        selected = selectedPresetId == preset.id,
                        onClick = { applyPreset(preset) },
                        label = {
                            Text(
                                text = preset.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedPresetId == preset.id) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ohm_preset_${preset.id}")
                    )
                }
            }
        }

        // 3. 2x2 Interactive Variable Input Cards
        val rows = listOf(
            OhmVariable.VOLTAGE to OhmVariable.CURRENT,
            OhmVariable.RESISTANCE to OhmVariable.POWER
        )
        rows.forEach { (firstVar, secondVar) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OhmVariableInputCard(
                    variable = firstVar,
                    rawValue = rawInputs[firstVar] ?: "",
                    selectedUnit = selectedUnits[firstVar] ?: firstVar.defaultUnit,
                    isActiveInput = activePair.contains(firstVar) && (rawInputs[firstVar]?.isNotBlank() == true),
                    solvedHintText = if (!activePair.contains(firstVar) && result.isValid) {
                        formatAutoUnit(firstVar, result.baseValue(firstVar))
                    } else null,
                    onValueChange = { onValueEdited(firstVar, it) },
                    onUnitSelected = { selectedUnits[firstVar] = it },
                    modifier = Modifier.weight(1f)
                )
                OhmVariableInputCard(
                    variable = secondVar,
                    rawValue = rawInputs[secondVar] ?: "",
                    selectedUnit = selectedUnits[secondVar] ?: secondVar.defaultUnit,
                    isActiveInput = activePair.contains(secondVar) && (rawInputs[secondVar]?.isNotBlank() == true),
                    solvedHintText = if (!activePair.contains(secondVar) && result.isValid) {
                        formatAutoUnit(secondVar, result.baseValue(secondVar))
                    } else null,
                    onValueChange = { onValueEdited(secondVar, it) },
                    onUnitSelected = { selectedUnits[secondVar] = it },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Quick Action Bar (Save / Copy / Reset)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = saveToHistory,
                enabled = result.isValid,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ohm_save_button")
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.ohm_save_history_button), fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = copyResults,
                enabled = result.isValid,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ohm_copy_button")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.ohm_copy_results_button), fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = resetCalculator,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("ohm_reset_button")
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.ohm_reset_button),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 5. Validation Error or Hint Banner
        AnimatedVisibility(
            visible = result.errorMessageAr != null || !result.isValid,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val isError = result.errorMessageAr != null
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Default.Warning else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = result.errorMessageAr ?: stringResource(R.string.ohm_enter_two_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        // 6. Live Animated Circuit Schematic
        LiveCircuitVisualizer(result = result)

        // 7. Calculated Results Summary Tiles
        AnimatedVisibility(
            visible = result.isValid,
            enter = fadeIn(tween(260)) + expandVertically(),
            exit = fadeOut(tween(180)) + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ohm_results_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.ohm_results_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OhmResultTile(
                            variable = OhmVariable.VOLTAGE,
                            valueText = formatAutoUnit(OhmVariable.VOLTAGE, result.voltageV),
                            isSolved = !activePair.contains(OhmVariable.VOLTAGE),
                            modifier = Modifier.weight(1f)
                        )
                        OhmResultTile(
                            variable = OhmVariable.CURRENT,
                            valueText = formatAutoUnit(OhmVariable.CURRENT, result.currentA),
                            isSolved = !activePair.contains(OhmVariable.CURRENT),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OhmResultTile(
                            variable = OhmVariable.RESISTANCE,
                            valueText = formatAutoUnit(OhmVariable.RESISTANCE, result.resistanceOhm),
                            isSolved = !activePair.contains(OhmVariable.RESISTANCE),
                            modifier = Modifier.weight(1f)
                        )
                        OhmResultTile(
                            variable = OhmVariable.POWER,
                            valueText = formatAutoUnit(OhmVariable.POWER, result.powerW),
                            isSolved = !activePair.contains(OhmVariable.POWER),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    result.powerW?.takeIf { it > 0.0 }?.let { watts ->
                        val hp = watts / 745.7
                        Text(
                            text = stringResource(
                                R.string.ohm_hp_equivalent,
                                String.format(Locale.US, "%.2f", hp)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Safety Insight Banner
                    result.safetyInfo?.let { safety ->
                        val tint = when (safety.level) {
                            OhmSafetyLevel.SAFE -> SafetyGreen
                            OhmSafetyLevel.CAUTION -> SafetyOrange
                            OhmSafetyLevel.HIGH_HAZARD -> MaterialTheme.colorScheme.error
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tint.copy(alpha = 0.12f),
                            border = BorderStroke(0.75.dp, tint.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (safety.level == OhmSafetyLevel.SAFE) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.Warning
                                    },
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = safety.messageAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Step-by-Step Solved Formulas
                    if (result.formulaSteps.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            text = stringResource(R.string.ohm_formulas_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        result.formulaSteps.forEach { step ->
                            val accent = ohmVariableAccent(step.target)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = step.equation,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = step.substitution,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Interactive Ohm's Law Power Wheel
        OhmsLawWheelCard(
            selectedVariable = selectedWheelVariable,
            onSelectVariable = { selectedWheelVariable = it }
        )

        // 9. Saved Calculations History
        AnimatedVisibility(visible = historyEntries.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ohm_history_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ohm_history_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = { historyEntries.clear() }) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ohm_clear_history), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    historyEntries.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    OhmVariable.entries.forEach {
                                        rawInputs[it] = ""
                                        selectedUnits[it] = it.defaultUnit
                                    }
                                    val firstVal = when (entry.firstVar) {
                                        OhmVariable.VOLTAGE -> entry.voltageV
                                        OhmVariable.CURRENT -> entry.currentA
                                        OhmVariable.RESISTANCE -> entry.resistanceOhm
                                        OhmVariable.POWER -> entry.powerW
                                    }
                                    val secondVal = when (entry.secondVar) {
                                        OhmVariable.VOLTAGE -> entry.voltageV
                                        OhmVariable.CURRENT -> entry.currentA
                                        OhmVariable.RESISTANCE -> entry.resistanceOhm
                                        OhmVariable.POWER -> entry.powerW
                                    }
                                    rawInputs[entry.firstVar] = formatOhmNumber(firstVal)
                                    rawInputs[entry.secondVar] = formatOhmNumber(secondVal)
                                    activePair.clear()
                                    activePair.add(entry.firstVar)
                                    activePair.add(entry.secondVar)
                                    selectedPresetId = null
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.summaryLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "R = ${formatAutoUnit(OhmVariable.RESISTANCE, entry.resistanceOhm)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SafetyGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OhmVariableInputCard(
    variable: OhmVariable,
    rawValue: String,
    selectedUnit: OhmUnit,
    isActiveInput: Boolean,
    solvedHintText: String?,
    onValueChange: (String) -> Unit,
    onUnitSelected: (OhmUnit) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = ohmVariableAccent(variable)
    var unitMenuExpanded by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isActiveInput) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        animationSpec = tween(220),
        label = "ohm_card_border"
    )
    val testTag = when (variable) {
        OhmVariable.VOLTAGE -> "input_voltage"
        OhmVariable.CURRENT -> "input_current"
        OhmVariable.RESISTANCE -> "input_resistance"
        OhmVariable.POWER -> "input_power"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActiveInput) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(width = if (isActiveInput) 1.5.dp else 1.dp, color = borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = if (isActiveInput) 0.22f else 0.12f),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = variable.symbol,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = accent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = variable.labelAr,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Unit dropdown trigger (48.dp touch target)
                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { unitMenuExpanded = true }
                            .testTag("unit_selector_${variable.symbol.lowercase()}")
                    ) {
                        Text(
                            text = selectedUnit.symbol,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = unitMenuExpanded,
                        onDismissRequest = { unitMenuExpanded = false }
                    ) {
                        variable.units.forEach { unit ->
                            DropdownMenuItem(
                                text = { Text(unit.symbol, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    onUnitSelected(unit)
                                    unitMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = rawValue,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        text = solvedHintText ?: "0",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (solvedHintText != null) accent.copy(alpha = 0.85f)
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontWeight = if (solvedHintText != null) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )

            Text(
                text = stringResource(
                    if (isActiveInput) R.string.ohm_input_badge else R.string.ohm_auto_badge
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (isActiveInput) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OhmResultTile(
    variable: OhmVariable,
    valueText: String,
    isSolved: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = ohmVariableAccent(variable)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (isSolved) 0.14f else 0.07f),
        border = BorderStroke(
            width = if (isSolved) 1.dp else 0.75.dp,
            color = accent.copy(alpha = if (isSolved) 0.45f else 0.22f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${variable.labelAr} (${variable.symbol})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isSolved) {
                    Text(
                        text = stringResource(R.string.ohm_auto_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
            AnimatedContent(
                targetState = valueText,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                label = "ohm_result_${variable.symbol}"
            ) { target ->
                Text(
                    text = target,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSolved) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
