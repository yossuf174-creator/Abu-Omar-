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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.data.model.SavedCalcType
import com.example.data.model.SavedCalculationInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

private enum class ResistorSlotRole(val labelAr: String) {
    DIGIT_1("الرقم 1"),
    DIGIT_2("الرقم 2"),
    DIGIT_3("الرقم 3"),
    MULTIPLIER("المضروب"),
    TOLERANCE("السماحية"),
    TCR("المعامل الحراري")
}

private enum class ResistorCalcDirection {
    COLORS_TO_VALUE,
    VALUE_TO_COLORS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResistorColorCalculatorSection(
    modifier: Modifier = Modifier,
    onSaveFavorite: ((SavedCalculationInput) -> Unit)? = null
) {
    val context = LocalContext.current

    var bandCount by remember { mutableStateOf(ResistorBandCount.FOUR) }
    var direction by remember { mutableStateOf(ResistorCalcDirection.COLORS_TO_VALUE) }

    var band1 by remember { mutableStateOf(resistorColorById("yellow")) }     // 4
    var band2 by remember { mutableStateOf(resistorColorById("violet")) }     // 7
    var band3 by remember { mutableStateOf(resistorColorById("black")) }      // 0 (5/6 band)
    var multiplier by remember { mutableStateOf(resistorColorById("red")) }   // ×100 => 4.7kΩ
    var tolerance by remember { mutableStateOf(resistorColorById("gold")) }   // ±5%
    var tcr by remember { mutableStateOf(resistorColorById("brown")) }        // 100 ppm/°C

    var activeSlotIndex by remember { mutableIntStateOf(0) }

    // Reverse lookup input state
    var reverseValueText by remember { mutableStateOf("4.7") }
    var reverseUnit by remember { mutableStateOf(ResistorUnit.KILO_OHM) }

    val slots = remember(bandCount) {
        when (bandCount) {
            ResistorBandCount.FOUR -> listOf(
                ResistorSlotRole.DIGIT_1,
                ResistorSlotRole.DIGIT_2,
                ResistorSlotRole.MULTIPLIER,
                ResistorSlotRole.TOLERANCE
            )
            ResistorBandCount.FIVE -> listOf(
                ResistorSlotRole.DIGIT_1,
                ResistorSlotRole.DIGIT_2,
                ResistorSlotRole.DIGIT_3,
                ResistorSlotRole.MULTIPLIER,
                ResistorSlotRole.TOLERANCE
            )
            ResistorBandCount.SIX -> listOf(
                ResistorSlotRole.DIGIT_1,
                ResistorSlotRole.DIGIT_2,
                ResistorSlotRole.DIGIT_3,
                ResistorSlotRole.MULTIPLIER,
                ResistorSlotRole.TOLERANCE,
                ResistorSlotRole.TCR
            )
        }
    }

    val safeActiveIndex = activeSlotIndex.coerceIn(0, slots.lastIndex)
    val activeRole = slots[safeActiveIndex]

    val activeColors = slots.map { role ->
        when (role) {
            ResistorSlotRole.DIGIT_1 -> band1
            ResistorSlotRole.DIGIT_2 -> band2
            ResistorSlotRole.DIGIT_3 -> band3
            ResistorSlotRole.MULTIPLIER -> multiplier
            ResistorSlotRole.TOLERANCE -> tolerance
            ResistorSlotRole.TCR -> tcr
        }
    }

    val result = calculateResistorFromBands(
        bandCount = bandCount,
        band1 = band1,
        band2 = band2,
        band3 = band3,
        multiplierBand = multiplier,
        toleranceBand = tolerance,
        tcrBand = tcr
    )

    val applyOhmsPreset: (Double) -> Unit = { ohms ->
        val solved = solveBandsFromOhms(ohms, bandCount)
        if (solved != null) {
            band1 = solved.band1
            band2 = solved.band2
            band3 = solved.band3
            multiplier = solved.multiplier
            val (valNum, unit) = when {
                ohms >= 1_000_000.0 -> ohms / 1_000_000.0 to ResistorUnit.MEGA_OHM
                ohms >= 1_000.0 -> ohms / 1_000.0 to ResistorUnit.KILO_OHM
                else -> ohms to ResistorUnit.OHM
            }
            reverseUnit = unit
            reverseValueText = String.format(java.util.Locale.US, "%.2f", valNum).trimEnd('0').trimEnd('.')
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 680.dp)
            .testTag("resistor_color_section"),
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
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.res_calc_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.res_calc_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Band Count Selector (4 / 5 / 6 Bands)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ResistorBandCount.entries.forEach { count ->
                val selected = bandCount == count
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
                            bandCount = count
                            activeSlotIndex = 0
                            if (count == ResistorBandCount.FOUR && band1.digit == 0) {
                                band1 = resistorColorById("brown")
                            }
                            if (direction == ResistorCalcDirection.VALUE_TO_COLORS) {
                                reverseValueText.trim().replace(',', '.').toDoubleOrNull()?.let { num ->
                                    solveBandsFromOhms(num * reverseUnit.multiplier, count)?.let {
                                        band1 = it.band1
                                        band2 = it.band2
                                        band3 = it.band3
                                        multiplier = it.multiplier
                                    }
                                }
                            }
                        }
                        .testTag("res_band_mode_${count.count}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = count.labelAr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 3. Direction Switcher (Colors -> Value vs Value -> Colors)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = direction == ResistorCalcDirection.COLORS_TO_VALUE,
                onClick = { direction = ResistorCalcDirection.COLORS_TO_VALUE },
                leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.res_mode_colors_to_val), fontSize = 12.sp) },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("res_dir_colors")
            )
            FilterChip(
                selected = direction == ResistorCalcDirection.VALUE_TO_COLORS,
                onClick = { direction = ResistorCalcDirection.VALUE_TO_COLORS },
                leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.res_mode_val_to_colors), fontSize = 12.sp) },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("res_dir_value")
            )
        }

        // 4. Interactive Photorealistic Shaded Resistor Canvas
        InteractiveResistorVisual(
            bandCount = bandCount,
            bandColors = activeColors,
            selectedBandIndex = if (direction == ResistorCalcDirection.COLORS_TO_VALUE) safeActiveIndex else -1,
            onBandTapped = { idx ->
                direction = ResistorCalcDirection.COLORS_TO_VALUE
                activeSlotIndex = idx.coerceIn(0, slots.lastIndex)
            }
        )

        // 5. Primary Resistance Reading Hero Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("res_result_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.res_calculated_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = result.shorthandCode,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = "${result.formattedValue} ± ${result.tolerancePercent}%",
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                    label = "resistor_value_anim"
                ) { valueText ->
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                }

                // Min-Max tolerance range pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = stringResource(
                            R.string.res_range_template,
                            formatResistanceOhms(result.minOhms),
                            formatResistanceOhms(result.maxOhms)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                if (result.tcrPpm != null) {
                    Text(
                        text = stringResource(R.string.res_tcr_template, result.tcrPpm),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Text(
                    text = result.equationBreakdown,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }

        // 6. Common Presets Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(commonResistorPresets) { preset ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { applyOhmsPreset(preset.ohms) }
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 7. Either Reverse Value Input OR Interactive Band Color Selector
        AnimatedContent(
            targetState = direction,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "resistor_direction_panel"
        ) { mode ->
            if (mode == ResistorCalcDirection.VALUE_TO_COLORS) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.res_reverse_input_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = reverseValueText,
                                onValueChange = { raw ->
                                    val clean = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                    reverseValueText = clean
                                    clean.trim().replace(',', '.').toDoubleOrNull()?.let { num ->
                                        solveBandsFromOhms(num * reverseUnit.multiplier, bandCount)?.let { solved ->
                                            band1 = solved.band1
                                            band2 = solved.band2
                                            band3 = solved.band3
                                            multiplier = solved.multiplier
                                        }
                                    }
                                },
                                label = { Text(stringResource(R.string.res_value_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("res_reverse_input")
                            )
                            ResistorUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = reverseUnit == unit,
                                    onClick = {
                                        reverseUnit = unit
                                        reverseValueText.trim().replace(',', '.').toDoubleOrNull()?.let { num ->
                                            solveBandsFromOhms(num * unit.multiplier, bandCount)?.let { solved ->
                                                band1 = solved.band1
                                                band2 = solved.band2
                                                band3 = solved.band3
                                                multiplier = solved.multiplier
                                            }
                                        }
                                    },
                                    label = { Text(unit.symbol, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Band slot tabs
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(slots.indices.toList()) { idx ->
                                val role = slots[idx]
                                val colorSpec = activeColors[idx]
                                val isSelected = idx == safeActiveIndex
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clickable { activeSlotIndex = idx }
                                        .testTag("res_slot_tab_$idx")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(colorSpec.color)
                                                .border(1.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = role.labelAr,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Filtered valid color palette for active role
                        val eligibleColors = when (activeRole) {
                            ResistorSlotRole.DIGIT_1 -> resistorColorSpecs.filter { it.digit != null && it.digit >= 1 }
                            ResistorSlotRole.DIGIT_2,
                            ResistorSlotRole.DIGIT_3 -> resistorColorSpecs.filter { it.digit != null }
                            ResistorSlotRole.MULTIPLIER -> resistorColorSpecs.filter { it.multiplier != null }
                            ResistorSlotRole.TOLERANCE -> resistorColorSpecs.filter { it.tolerance != null }
                            ResistorSlotRole.TCR -> resistorColorSpecs.filter { it.tcrPpm != null }
                        }

                        Text(
                            text = "${activeRole.labelAr}: ${activeColors[safeActiveIndex].nameAr}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            eligibleColors.forEach { spec ->
                                val isCurrent = activeColors[safeActiveIndex].id == spec.id
                                val badgeValue = when (activeRole) {
                                    ResistorSlotRole.DIGIT_1,
                                    ResistorSlotRole.DIGIT_2,
                                    ResistorSlotRole.DIGIT_3 -> "${spec.digit}"
                                    ResistorSlotRole.MULTIPLIER -> spec.multiplierLabel ?: ""
                                    ResistorSlotRole.TOLERANCE -> "±${spec.tolerance}%"
                                    ResistorSlotRole.TCR -> "${spec.tcrPpm}ppm"
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = spec.color,
                                    border = BorderStroke(
                                        width = if (isCurrent) 2.5.dp else 1.dp,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary
                                        else Color.Black.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            when (activeRole) {
                                                ResistorSlotRole.DIGIT_1 -> band1 = spec
                                                ResistorSlotRole.DIGIT_2 -> band2 = spec
                                                ResistorSlotRole.DIGIT_3 -> band3 = spec
                                                ResistorSlotRole.MULTIPLIER -> multiplier = spec
                                                ResistorSlotRole.TOLERANCE -> tolerance = spec
                                                ResistorSlotRole.TCR -> tcr = spec
                                            }
                                        }
                                        .testTag("res_color_${spec.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        if (isCurrent) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = spec.textOnColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = spec.nameAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = spec.textOnColor,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = badgeValue,
                                                fontSize = 10.sp,
                                                color = spec.textOnColor.copy(alpha = 0.9f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Band-by-Band Breakdown + Copy Button
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.res_breakdown_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                slots.forEachIndexed { idx, role ->
                    val spec = activeColors[idx]
                    val detail = when (role) {
                        ResistorSlotRole.DIGIT_1,
                        ResistorSlotRole.DIGIT_2,
                        ResistorSlotRole.DIGIT_3 -> "${spec.digit}"
                        ResistorSlotRole.MULTIPLIER -> spec.multiplierLabel ?: ""
                        ResistorSlotRole.TOLERANCE -> "±${spec.tolerance}%"
                        ResistorSlotRole.TCR -> "${spec.tcrPpm} ppm/°C"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(spec.color)
                                    .border(0.75.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${role.labelAr}: ${spec.nameAr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onSaveFavorite != null) {
                        Button(
                            onClick = {
                                val bandsText = activeColors.joinToString(" - ") { it.nameAr }
                                val details = buildString {
                                    appendLine("النوع: ${bandCount.labelAr}")
                                    appendLine("الألوان: $bandsText")
                                    appendLine("المدى: ${formatResistanceOhms(result.minOhms)} – ${formatResistanceOhms(result.maxOhms)}")
                                    if (result.tcrPpm != null) {
                                        appendLine("المعامل الحراري: ${result.tcrPpm} ppm/°C")
                                    }
                                    appendLine("المعادلة: ${result.equationBreakdown}")
                                }.trim()
                                onSaveFavorite(
                                    SavedCalculationInput(
                                        type = SavedCalcType.RESISTOR,
                                        title = "مقاومة ${result.formattedValue} (${bandCount.labelAr})",
                                        primaryValue = "${result.formattedValue} ± ${result.tolerancePercent}%",
                                        summary = "الرمز: ${result.shorthandCode}  |  الألوان: $bandsText",
                                        detailsText = details
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("res_save_favorite_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.fav_save_button),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val copySummary = buildString {
                                appendLine("قراءة المقاومة (${bandCount.labelAr}):")
                                appendLine("القيمة: ${result.formattedValue} ± ${result.tolerancePercent}% (${result.shorthandCode})")
                                appendLine("المدى: ${formatResistanceOhms(result.minOhms)} – ${formatResistanceOhms(result.maxOhms)}")
                                if (result.tcrPpm != null) appendLine("المعامل الحراري: ${result.tcrPpm} ppm/°C")
                                appendLine("الألوان: ${activeColors.joinToString(" - ") { it.nameAr }}")
                            }
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("ResistorCode", copySummary))
                            Toast.makeText(context, R.string.res_copied_toast, Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("res_copy_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.res_copy_button),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 9. Reading Orientation Tip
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
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.res_orientation_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
private fun InteractiveResistorVisual(
    bandCount: ResistorBandCount,
    bandColors: List<ResistorColorSpec>,
    selectedBandIndex: Int,
    onBandTapped: (Int) -> Unit
) {
    // Classic ceramic beige for 4-band carbon film, sky-blue for 5/6-band metal film
    val bodyTop = if (bandCount == ResistorBandCount.FOUR) Color(0xFFF3DFAF) else Color(0xFF7EC8E3)
    val bodyMid = if (bandCount == ResistorBandCount.FOUR) Color(0xFFE7C88B) else Color(0xFF4CA8CF)
    val bodyBot = if (bandCount == ResistorBandCount.FOUR) Color(0xFFC9A66A) else Color(0xFF2F7CA2)
    val indicatorColor = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("resistor_visual_canvas")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .pointerInput(bandCount) {
                        detectTapGestures { offset ->
                            val bodyLeft = size.width * 0.16f
                            val bodyWidth = size.width * 0.68f
                            val fractions = bandPositionFractions(bandCount)
                            val closest = fractions.indices.minByOrNull { idx ->
                                val bx = bodyLeft + bodyWidth * fractions[idx]
                                kotlin.math.abs(offset.x - bx)
                            }
                            if (closest != null) onBandTapped(closest)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val cy = h * 0.48f

                // Metallic lead wires with sheen
                drawLine(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFE0E6EC), Color(0xFF90A4AE), Color(0xFF607D8B)),
                        startY = cy - 6.dp.toPx(),
                        endY = cy + 6.dp.toPx()
                    ),
                    start = Offset(4.dp.toPx(), cy),
                    end = Offset(w - 4.dp.toPx(), cy),
                    strokeWidth = 9.dp.toPx()
                )

                val bodyLeft = w * 0.16f
                val bodyWidth = w * 0.68f
                val bodyHeight = 52.dp.toPx()
                val bodyTopY = cy - bodyHeight / 2f

                // Subtle drop shadow under body
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.12f),
                    topLeft = Offset(bodyLeft, bodyTopY + 5.dp.toPx()),
                    size = Size(bodyWidth, bodyHeight),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                )

                // Shaded cylindrical resistor body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(bodyTop, bodyMid, bodyBot),
                        startY = bodyTopY,
                        endY = bodyTopY + bodyHeight
                    ),
                    topLeft = Offset(bodyLeft, bodyTopY),
                    size = Size(bodyWidth, bodyHeight),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                )

                // Color bands
                val fractions = bandPositionFractions(bandCount)
                val bandWidth = if (bandCount == ResistorBandCount.SIX) 13.dp.toPx() else 16.dp.toPx()
                bandColors.forEachIndexed { idx, spec ->
                    if (idx < fractions.size) {
                        val bx = bodyLeft + bodyWidth * fractions[idx] - bandWidth / 2f
                        drawRect(
                            color = spec.color,
                            topLeft = Offset(bx, bodyTopY),
                            size = Size(bandWidth, bodyHeight)
                        )
                        // Realistic cylindrical light sheen across band
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (spec.isMetallic) 0.5f else 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.18f)
                                ),
                                startY = bodyTopY,
                                endY = bodyTopY + bodyHeight
                            ),
                            topLeft = Offset(bx, bodyTopY),
                            size = Size(bandWidth, bodyHeight)
                        )
                        // Active pointer triangle beneath selected band
                        if (idx == selectedBandIndex) {
                            val px = bx + bandWidth / 2f
                            val py = bodyTopY + bodyHeight + 6.dp.toPx()
                            val tri = Path().apply {
                                moveTo(px, py)
                                lineTo(px - 6.dp.toPx(), py + 9.dp.toPx())
                                lineTo(px + 6.dp.toPx(), py + 9.dp.toPx())
                                close()
                            }
                            drawPath(tri, indicatorColor)
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.res_tap_band_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun bandPositionFractions(bandCount: ResistorBandCount): List<Float> = when (bandCount) {
    ResistorBandCount.FOUR -> listOf(0.18f, 0.34f, 0.50f, 0.78f)
    ResistorBandCount.FIVE -> listOf(0.15f, 0.29f, 0.43f, 0.57f, 0.80f)
    ResistorBandCount.SIX -> listOf(0.13f, 0.25f, 0.37f, 0.49f, 0.68f, 0.85f)
}
