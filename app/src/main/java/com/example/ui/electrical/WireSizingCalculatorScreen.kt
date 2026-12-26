package com.example.ui.electrical

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange
import java.util.Locale
import kotlin.math.sqrt

private fun fmtW1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmtW2(v: Double): String = String.format(Locale.US, "%.2f", v)
private fun fmtArea(v: Double): String = if (v % 1.0 == 0.0) "${v.toInt()}" else fmtW1(v)

@Composable
fun WireSizingCalculatorSection(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isThreePhase by remember { mutableStateOf(false) }
    var material by remember { mutableStateOf(ConductorMaterial.COPPER) }
    var insulation by remember { mutableStateOf(InsulationType.PVC) }
    var installation by remember { mutableStateOf(InstallationMethod.CONDUIT) }
    var ambientTemp by remember { mutableStateOf(AmbientTempOption.T40) }

    var currentInput by remember { mutableStateOf("25") }
    var lengthInput by remember { mutableStateOf("35") }
    var voltageInput by remember { mutableStateOf("220") }
    var maxDropInput by remember { mutableStateOf("3.0") }
    var pfInput by remember { mutableStateOf("0.85") }

    val calc = remember(
        isThreePhase, material, insulation, installation, ambientTemp,
        currentInput, lengthInput, voltageInput, maxDropInput, pfInput
    ) {
        WireSizingEngine.calculate(
            isThreePhase = isThreePhase,
            material = material,
            insulation = insulation,
            installation = installation,
            ambientTempC = ambientTemp.tempC,
            currentAmps = currentInput.replace(',', '.').toDoubleOrNull() ?: 0.0,
            lengthMeters = lengthInput.replace(',', '.').toDoubleOrNull() ?: 0.0,
            nominalVoltageV = voltageInput.replace(',', '.').toDoubleOrNull() ?: if (isThreePhase) 380.0 else 220.0,
            maxDropPct = maxDropInput.replace(',', '.').toDoubleOrNull() ?: 3.0,
            powerFactor = pfInput.replace(',', '.').toDoubleOrNull() ?: 0.85
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("wire_sizing_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Quick Presets
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "حاسبة مساحة مقطع السلك وهبوط الجهد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "حساب مزدوج آمن: التحمل الحراري (IEC) + حد هبوط الجهد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick Load Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WIRE_PRESETS.forEachIndexed { idx, preset ->
                        AssistChip(
                            onClick = {
                                isThreePhase = preset.isThreePhase
                                voltageInput = preset.voltage.toInt().toString()
                                currentInput = preset.currentAmps.toInt().toString()
                                lengthInput = preset.lengthMeters.toInt().toString()
                                maxDropInput = fmtW1(preset.maxDropPct)
                                pfInput = fmtW2(preset.powerFactor)
                            },
                            label = { Text(preset.labelAr, fontSize = 11.sp) },
                            modifier = Modifier.testTag("wire_preset_$idx")
                        )
                    }
                }
            }
        }

        // Visual Result Hero Card (live-updating!)
        item(key = "result_hero") {
            WireSizingResultHeroCard(
                calc = calc,
                onCopyReport = {
                    val report = buildWireReportText(calc)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Wire Sizing Report", report))
                    Toast.makeText(context, "تم نسخ تقرير مقاس السلك", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Inputs Card
        item(key = "inputs_card") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "بيانات الحمل والمسار",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = currentInput,
                            onValueChange = { currentInput = it },
                            label = { Text("التيار المسحوب (A)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wire_current_input")
                        )
                        OutlinedTextField(
                            value = lengthInput,
                            onValueChange = { lengthInput = it },
                            label = { Text("طول المسافة (متر)") },
                            supportingText = { Text("ذهاب فقط (اتجاه واحد)", fontSize = 10.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wire_length_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = voltageInput,
                            onValueChange = { voltageInput = it },
                            label = { Text("الجهد (V)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wire_voltage_input")
                        )
                        OutlinedTextField(
                            value = pfInput,
                            onValueChange = { pfInput = it },
                            label = { Text("معامل القدرة cosφ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wire_pf_input")
                        )
                    }

                    // Max Drop Quick Chips + Input
                    Text(
                        text = "أقصى هبوط جهد مسموح (%):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("1.5", "3.0", "5.0").forEach { pct ->
                            val selected = maxDropInput.toDoubleOrNull() == pct.toDouble()
                            FilterChip(
                                selected = selected,
                                onClick = { maxDropInput = pct },
                                label = { Text("$pct%", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("wire_drop_pct_$pct")
                            )
                        }
                        OutlinedTextField(
                            value = maxDropInput,
                            onValueChange = { maxDropInput = it },
                            singleLine = true,
                            label = { Text("مخصّص %", fontSize = 10.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wire_max_drop_input")
                        )
                    }
                }
            }
        }

        // System & Cable Conditions Card
        item(key = "conditions_card") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "خصائص الكابل وظروف التركيب",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isThreePhase,
                            onClick = {
                                isThreePhase = false
                                voltageInput = "220"
                            },
                            label = { Text("أحادي الطور 1~") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wire_phase_1p")
                        )
                        FilterChip(
                            selected = isThreePhase,
                            onClick = {
                                isThreePhase = true
                                voltageInput = "380"
                            },
                            label = { Text("ثلاثي الطور 3~") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wire_phase_3p")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConductorMaterial.entries.forEach { mat ->
                            FilterChip(
                                selected = material == mat,
                                onClick = { material = mat },
                                label = { Text(mat.labelAr) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wire_mat_${mat.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InsulationType.entries.forEach { ins ->
                            FilterChip(
                                selected = insulation == ins,
                                onClick = { insulation = ins },
                                label = { Text(ins.labelAr, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wire_ins_${ins.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InstallationMethod.entries.forEach { method ->
                            FilterChip(
                                selected = installation == method,
                                onClick = { installation = method },
                                label = { Text(method.labelAr, fontSize = 11.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "حرارة الجو:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        AmbientTempOption.entries.forEach { temp ->
                            FilterChip(
                                selected = ambientTemp == temp,
                                onClick = { ambientTemp = temp },
                                label = { Text(temp.labelAr, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // Adjacent Cable Sizes Comparison Table
        item(key = "comparison_table") {
            CableComparisonTableCard(calc = calc)
        }

        // Step-by-step Formula Card
        item(key = "formula_card") {
            WireFormulaBreakdownCard(calc = calc)
        }

        // Code Guidelines Card
        item(key = "guidelines_card") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "إرشادات الكود الكهربائي (IEC 60364 / NEC)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• الدوائر الفرعية (إنارة ومقابس): يُنصح بألا يتجاوز هبوط الجهد 3%.\n" +
                                "• إجمالي التغذية الرئيسية مع الفرعية: الحد الأقصى 5%.\n" +
                                "• لا تعتمد على هبوط الجهد وحده في المسافات القصيرة — يجب مطابقة سعة التحمل الحراري والقاطع (I_load ≤ I_cb ≤ I_cable).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WireSizingResultHeroCard(
    calc: WireSizingCalculation,
    onCopyReport: () -> Unit
) {
    val rec = calc.recommended
    val isSafe = calc.hasValidInput && rec.meetsDrop && rec.meetsAmpacity
    val statusColor = when {
        !calc.hasValidInput -> MaterialTheme.colorScheme.onSurfaceVariant
        isSafe -> SafetyGreen
        else -> DangerRed
    }
    val dropRatio = if (calc.maxDropPct > 0.0) {
        (rec.voltageDropPct / calc.maxDropPct).toFloat().coerceIn(0f, 1.35f)
    } else 0f
    val animDropBar by animateFloatAsState(
        targetValue = dropRatio.coerceAtMost(1f),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "drop_gauge"
    )
    val gaugeColor = when {
        rec.voltageDropPct <= calc.maxDropPct * 0.70 -> SafetyGreen
        rec.voltageDropPct <= calc.maxDropPct -> ElectricAmber
        else -> DangerRed
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wire_result_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            statusColor.copy(alpha = 0.11f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isSafe) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            !calc.hasValidInput -> "أدخل التيار وطول المسافة للحساب"
                            isSafe -> calc.governingCriterion.labelAr
                            else -> "يلزم تشغيل ${calc.parallelRunsNeeded} كابلات على التوازي!"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }

                OutlinedButton(
                    onClick = onCopyReport,
                    enabled = calc.hasValidInput,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("wire_copy_report_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "نسخ النتيجة",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نسخ", fontSize = 12.sp)
                }
            }

            // Cross-section Visual + Main KPI
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CableCrossSectionDiagram(
                    areaMm2 = rec.spec.areaMm2,
                    material = calc.material,
                    insulation = calc.insulation,
                    modifier = Modifier.size(92.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مساحة المقطع الموصى بها",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = fmtArea(rec.spec.areaMm2),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "مم²  (${rec.spec.awgApprox})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                    calc.suggestedBreakerA?.let { breaker ->
                        Surface(
                            color = ElectricBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "القاطع المقترح: ${breaker}A (${if (calc.isThreePhase) "3P" else "1P/2P"})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ElectricBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Voltage Drop Gauge Bar
            if (calc.hasValidInput) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "هبوط الجهد الفعلي مقابل الحد (${fmtW1(calc.maxDropPct)}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${fmtW2(rec.voltageDropPct)}% (${fmtW2(rec.voltageDropV)} V)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = gaugeColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animDropBar)
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(gaugeColor)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricMiniBlock("الجهد بنهاية الخط", "${fmtW1(rec.endVoltageV)} V", Modifier.weight(1f))
                    MetricMiniBlock("التحمل الحراري", "${fmtW1(rec.deratedAmpacityA)} A", Modifier.weight(1f))
                    MetricMiniBlock("الفقد الحراري", "${fmtW1(rec.powerLossW)} W", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CableCrossSectionDiagram(
    areaMm2: Double,
    material: ConductorMaterial,
    insulation: InsulationType,
    modifier: Modifier = Modifier
) {
    val conductorColor = if (material == ConductorMaterial.COPPER) {
        Color(0xFFD97706)
    } else {
        Color(0xFF94A3B8)
    }
    val conductorHighlight = if (material == ConductorMaterial.COPPER) {
        Color(0xFFFBBF24)
    } else {
        Color(0xFFE2E8F0)
    }
    val jacketColor = if (insulation == InsulationType.PVC) {
        Color(0xFF1E293B)
    } else {
        Color(0xFF0F766E)
    }

    // Scale radius smoothly on a logarithmic curve across 1.0..240 mm²
    val norm = (sqrt(areaMm2) / sqrt(240.0)).toFloat().coerceIn(0.22f, 1f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxOuterR = size.minDimension / 2f - 4f
            val innerR = (maxOuterR * 0.24f) + (maxOuterR * 0.48f * norm)
            val outerR = (innerR + 12f).coerceAtMost(maxOuterR)

            // Outer Insulation Jacket
            drawCircle(color = jacketColor, radius = outerR, center = center)
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = outerR - 2f,
                center = center,
                style = Stroke(width = 2.5f)
            )
            // Inner metallic conductor
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(conductorHighlight, conductorColor),
                    center = Offset(center.x - innerR * 0.25f, center.y - innerR * 0.25f),
                    radius = innerR * 1.3f
                ),
                radius = innerR,
                center = center
            )
            // Strand lines cue
            if (areaMm2 >= 10.0) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.16f),
                    radius = innerR * 0.56f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
            }
            // Dimension hairline
            drawLine(
                color = Color.White.copy(alpha = 0.7f),
                start = Offset(center.x - innerR, center.y),
                end = Offset(center.x + innerR, center.y),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
        }
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = material.symbol,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun MetricMiniBlock(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CableComparisonTableCard(calc: WireSizingCalculation) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "مقارنة المقاسات القياسية المجاورة",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text("المقطع", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                Text("التحمل", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text("الهبوط", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
                Text("الحالة", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }

            calc.nearbyCandidates.forEach { row ->
                val ok = row.meetsDrop && row.meetsAmpacity
                val bg = if (row.isRecommended) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else Color.Transparent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${fmtArea(row.spec.areaMm2)} مم²",
                        fontSize = 12.sp,
                        fontWeight = if (row.isRecommended) FontWeight.Black else FontWeight.Medium,
                        modifier = Modifier.weight(1.1f)
                    )
                    Text(
                        text = "${fmtW1(row.deratedAmpacityA)} A",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = if (row.meetsAmpacity) MaterialTheme.colorScheme.onSurface else DangerRed,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${fmtW2(row.voltageDropPct)}%",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = if (row.meetsDrop) SafetyGreen else SafetyOrange,
                        modifier = Modifier.weight(1.1f)
                    )
                    Text(
                        text = when {
                            row.isRecommended && ok -> "موصى به ✓"
                            ok -> "مناسب"
                            !row.meetsAmpacity -> "حرارة عالية"
                            else -> "هبوط عالٍ"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        color = when {
                            row.isRecommended && ok -> MaterialTheme.colorScheme.primary
                            ok -> SafetyGreen
                            else -> DangerRed
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WireFormulaBreakdownCard(calc: WireSizingCalculation) {
    val kLabel = if (calc.isThreePhase) "√3" else "2"
    val formulaStr = "A = ($kLabel × L × I × ρ × cosφ) / ΔV_max"
    val subStr = "A = ($kLabel × ${fmtW1(calc.lengthMeters)} × ${fmtW1(calc.currentAmps)} × ${String.format(Locale.US, "%.4f", calc.resistivityOperating)} × ${fmtW2(calc.powerFactor)}) / ${fmtW2(calc.maxAllowableDropV)} = ${fmtW2(calc.minAreaByVoltageDropMm2)} mm²"

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Functions,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "المعادلة المستخدمة والتعويض الرقمي",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formulaStr,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = subStr,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Text(
                text = "المقاومة النوعية ρ عند درجة تشغيل العزل (${calc.insulation.maxTempC}°C): ${String.format(Locale.US, "%.4f", calc.resistivityOperating)} Ω·mm²/m.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun buildWireReportText(calc: WireSizingCalculation): String = buildString {
    val rec = calc.recommended
    appendLine("تقرير حساب مساحة مقطع السلك وهبوط الجهد")
    appendLine("النظام: ${if (calc.isThreePhase) "ثلاثي الطور 3~" else "أحادي الطور 1~"} (${fmtW1(calc.nominalVoltageV)} V)")
    appendLine("الموصل: ${calc.material.labelAr} — ${calc.insulation.labelAr}")
    appendLine("طريقة التركيب: ${calc.installation.labelAr} عند ${calc.ambientTempC}°C")
    appendLine("التيار: ${fmtW1(calc.currentAmps)} A | المسافة: ${fmtW1(calc.lengthMeters)} m | cosφ: ${fmtW2(calc.powerFactor)}")
    appendLine("المقاس الموصى به: ${fmtArea(rec.spec.areaMm2)} مم² (${rec.spec.awgApprox})")
    appendLine("هبوط الجهد الفعلي: ${fmtW2(rec.voltageDropV)} V (${fmtW2(rec.voltageDropPct)}%)")
    appendLine("الجهد عند نهاية الخط: ${fmtW1(rec.endVoltageV)} V")
    appendLine("سعة التحمل المصححة: ${fmtW1(rec.deratedAmpacityA)} A")
    calc.suggestedBreakerA?.let { appendLine("القاطع المقترح: ${it} A") }
    appendLine("الفقد الحراري بالكابل: ${fmtW1(rec.powerLossW)} W")
}.trim()
