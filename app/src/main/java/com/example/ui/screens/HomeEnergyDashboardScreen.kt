package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.APPLIANCE_PRESETS
import com.example.data.model.ApplianceCategory
import com.example.data.model.CurrencyOption
import com.example.data.model.HomeApplianceItem
import com.example.ui.components.ApplianceBarChartCard
import com.example.ui.components.CategoryDonutChartCard
import com.example.ui.components.PeakUsageTipsCard
import com.example.ui.components.SeasonalTrendLineChartCard
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SafetyGreen
import com.example.ui.viewmodel.EnergyDashboardViewModel
import java.util.Locale
import kotlin.math.roundToInt

private fun fmtNum1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmtNum2(v: Double): String = String.format(Locale.US, "%.2f", v)

@Composable
fun HomeEnergyDashboardScreen(
    viewModel: EnergyDashboardViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<HomeApplianceItem?>(null) }

    val totalKwh = state.totalMonthlyKwh
    val totalCost = state.totalMonthlyCost
    val dailyKwh = state.totalDailyKwh
    val highest = state.highestConsumer
    val symbol = state.currency.symbolAr

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_energy_dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero KPI Banner
        item(key = "hero_kpi") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.ed_hero_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.ed_hero_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = ElectricAmber.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${state.activeAppliances.size} جهاز",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiMiniCard(
                                label = "الاستهلاك الشهري",
                                value = "${fmtNum1(totalKwh).removeSuffix(".0")} ك.و.س",
                                icon = Icons.Default.Bolt,
                                accent = ElectricAmber,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "التكلفة الشهرية",
                                value = "${fmtNum2(totalCost)} $symbol",
                                icon = Icons.Default.Payments,
                                accent = SafetyGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiMiniCard(
                                label = "المتوسط اليومي",
                                value = "${fmtNum1(dailyKwh)} ك.و.س",
                                icon = Icons.Default.TrendingUp,
                                accent = ElectricCyan,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "الأعلى استهلاكاً",
                                value = highest?.nameAr?.split(" ")?.take(2)?.joinToString(" ") ?: "—",
                                icon = Icons.Default.Kitchen,
                                accent = highest?.category?.color ?: MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Tariff & Currency Settings Card
        item(key = "tariff_card") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.ed_tariff_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.rateInput,
                            onValueChange = { viewModel.updateRateInput(it) },
                            label = { Text("سعر ك.و.س ($symbol)", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .width(142.dp)
                                .testTag("ed_tariff_input")
                        )

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyOption.entries.forEach { curr ->
                                val selected = state.currency == curr
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectCurrency(curr) },
                                    label = { Text(curr.symbolAr, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("ed_currency_${curr.code.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chart 1: Interactive Appliance Bar Chart
        item(key = "bar_chart") {
            ApplianceBarChartCard(
                appliances = state.rankedAppliances,
                ratePerKwh = state.ratePerKwh,
                currencySymbol = symbol,
                metricMode = state.metricMode,
                selectedId = state.selectedBarId,
                onSelectMetricMode = { viewModel.selectMetricMode(it) },
                onSelectBar = { viewModel.selectBar(it) }
            )
        }

        // Chart 2: Category Donut Distribution Chart
        item(key = "donut_chart") {
            CategoryDonutChartCard(
                slices = state.categorySlices,
                currencySymbol = symbol,
                selectedCategory = state.selectedCategory,
                onSelectCategory = { viewModel.selectCategory(it) }
            )
        }

        // Chart 3: Seasonal 6-Month Area / Line Trend Chart
        item(key = "trend_chart") {
            SeasonalTrendLineChartCard(
                trend = state.seasonalTrend,
                currencySymbol = symbol,
                selectedIndex = state.selectedTrendIndex,
                onSelectIndex = { viewModel.selectTrendIndex(it) }
            )
        }

        // Dynamic Savings Insight
        item(key = "savings_tip") {
            PeakUsageTipsCard(
                highestConsumer = highest,
                ratePerKwh = state.ratePerKwh,
                currencySymbol = symbol
            )
        }

        // Appliances Header + Actions
        item(key = "appliances_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "الأجهزة المنزلية (${state.appliances.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.resetToDefaults() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ed_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.ed_reset_defaults),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Button(
                        onClick = {
                            editingItem = null
                            showAddDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("ed_add_appliance_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(R.string.ed_add_appliance), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (state.appliances.isEmpty()) {
            item(key = "empty_appliances") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Kitchen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لا توجد أجهزة مضافة حالياً",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "أضف أجهزتك المنزلية أو استعد القائمة الافتراضية لتحليل الاستهلاك",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.appliances, key = { it.id }) { item ->
                val share = if (totalKwh > 0.0 && item.isEnabled) {
                    (item.monthlyKwh / totalKwh).toFloat().coerceIn(0f, 1f)
                } else 0f

                ApplianceControlCard(
                    item = item,
                    shareFraction = share,
                    ratePerKwh = state.ratePerKwh,
                    currencySymbol = symbol,
                    onToggle = { viewModel.toggleAppliance(item.id) },
                    onAdjustHours = { delta -> viewModel.adjustHours(item.id, delta) },
                    onEdit = {
                        editingItem = item
                        showAddDialog = true
                    },
                    onDelete = { viewModel.deleteAppliance(item.id) }
                )
            }
        }
    }

    if (showAddDialog) {
        ApplianceEditorDialog(
            initialItem = editingItem,
            onDismiss = { showAddDialog = false },
            onSave = { saved ->
                viewModel.addOrUpdateAppliance(saved)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ApplianceControlCard(
    item: HomeApplianceItem,
    shareFraction: Float,
    ratePerKwh: Double,
    currencySymbol: String,
    onToggle: () -> Unit,
    onAdjustHours: (Double) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val contentAlpha = if (item.isEnabled) 1f else 0.55f
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isEnabled) MaterialTheme.colorScheme.outlineVariant
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appliance_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(item.category.color.copy(alpha = contentAlpha))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (item.quantity > 1) "${item.nameAr} (×${item.quantity})" else item.nameAr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.category.labelAr} • ${item.totalWattage.roundToInt()} واط",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                        )
                    }
                }

                Switch(
                    checked = item.isEnabled,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("appliance_switch_${item.id}")
                )
            }

            AnimatedVisibility(visible = item.isEnabled) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${fmtNum1(item.monthlyKwh)} ك.و.س/شهر (${(shareFraction * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${fmtNum2(item.monthlyCost(ratePerKwh))} $currencySymbol",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { shareFraction },
                        color = item.category.color,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Daily Hours Stepper (48dp touch targets)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { onAdjustHours(-0.5) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "إنقاص نصف ساعة",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "${fmtNum1(item.hoursPerDay)} س/يوم",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    FilledTonalIconButton(
                        onClick = { onAdjustHours(0.5) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "زيادة نصف ساعة",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Edit & Delete
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "تعديل الجهاز",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف الجهاز",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApplianceEditorDialog(
    initialItem: HomeApplianceItem?,
    onDismiss: () -> Unit,
    onSave: (HomeApplianceItem) -> Unit
) {
    var name by remember { mutableStateOf(initialItem?.nameAr ?: "") }
    var category by remember { mutableStateOf(initialItem?.category ?: ApplianceCategory.COOLING) }
    var wattsText by remember {
        mutableStateOf(initialItem?.wattageWatts?.roundToInt()?.toString() ?: "1000")
    }
    var hoursText by remember {
        mutableStateOf(initialItem?.hoursPerDay?.let(::fmtNum1) ?: "4.0")
    }
    var qtyText by remember { mutableStateOf(initialItem?.quantity?.toString() ?: "1") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialItem == null) "إضافة جهاز كهربائي" else "تعديل الجهاز",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialItem == null) {
                    Text(
                        text = "اختيار سريع:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        APPLIANCE_PRESETS.forEach { preset ->
                            AssistChip(
                                onClick = {
                                    name = preset.nameAr
                                    category = preset.category
                                    wattsText = preset.wattageWatts.roundToInt().toString()
                                    hoursText = fmtNum1(preset.hoursPerDay)
                                    errorText = null
                                },
                                label = { Text(preset.nameAr, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("اسم الجهاز") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "الفئة:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ApplianceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelAr, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = wattsText,
                        onValueChange = { wattsText = it; errorText = null },
                        label = { Text("القدرة (واط)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it; errorText = null },
                        label = { Text("العدد") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(84.dp)
                    )
                }

                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it; errorText = null },
                    label = { Text("ساعات التشغيل اليومية (0.1 – 24)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val watts = wattsText.replace(',', '.').toDoubleOrNull()
                    val hours = hoursText.replace(',', '.').toDoubleOrNull()
                    val qty = qtyText.toIntOrNull() ?: 1
                    when {
                        trimmed.isEmpty() -> errorText = "يرجى إدخال اسم الجهاز"
                        watts == null || watts <= 0.0 -> errorText = "أدخل قدرة صحيحة بالواط"
                        hours == null || hours !in 0.1..24.0 -> errorText = "ساعات التشغيل يجب أن تكون بين 0.1 و 24"
                        else -> onSave(
                            (initialItem ?: HomeApplianceItem(
                                nameAr = trimmed,
                                category = category,
                                wattageWatts = watts,
                                hoursPerDay = hours
                            )).copy(
                                nameAr = trimmed,
                                category = category,
                                wattageWatts = watts,
                                hoursPerDay = hours,
                                quantity = qty.coerceIn(1, 100)
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("ed_dialog_save_button")
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
