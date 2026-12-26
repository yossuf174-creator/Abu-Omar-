package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ApplianceCategory
import com.example.data.model.CategoryBreakdownSlice
import com.example.data.model.ChartMetricMode
import com.example.data.model.HomeApplianceItem
import com.example.data.model.MonthlyTrendPoint
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.SafetyGreen
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

@Composable
fun ApplianceBarChartCard(
    appliances: List<HomeApplianceItem>,
    ratePerKwh: Double,
    currencySymbol: String,
    metricMode: ChartMetricMode,
    selectedId: String?,
    onSelectMetricMode: (ChartMetricMode) -> Unit,
    onSelectBar: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val topItems = appliances.take(7)
    val totalKwh = appliances.sumOf { it.monthlyKwh }.coerceAtLeast(0.001)
    val values = topItems.map { item ->
        if (metricMode == ChartMetricMode.COST) item.monthlyCost(ratePerKwh) else item.monthlyKwh
    }
    val rawMax = (values.maxOrNull() ?: 10.0).coerceAtLeast(1.0)
    val yMax = ceil(rawMax * 1.15 / 5.0) * 5.0
    var animStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animStarted = true }
    val animProgress by animateFloatAsState(
        targetValue = if (animStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "bar_chart_anim"
    )
    val selectedItem = topItems.firstOrNull { it.id == selectedId } ?: topItems.firstOrNull()

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("energy_bar_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "مقارنة استهلاك الأجهزة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChartMetricMode.entries.forEach { mode ->
                        val active = metricMode == mode
                        FilterChip(
                            selected = active,
                            onClick = { onSelectMetricMode(mode) },
                            label = {
                                Text(
                                    text = mode.labelAr,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("chart_metric_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            if (topItems.isEmpty()) {
                ChartEmptyState("فعّل أو أضف جهازاً لعرض مخطط الأعمدة")
            } else {
                Text(
                    text = "اضغط على أي عمود لعرض التفاصيل الدقيقة (% من إجمالي المنزل)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                )

                // Recharts-style dynamic tooltip strip
                selectedItem?.let { item ->
                    val share = (item.monthlyKwh / totalKwh) * 100.0
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, item.category.color.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(item.category.color)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = item.nameAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.totalWattage.roundToInt()} واط • ${fmt1(item.hoursPerDay)} س/يوم • ${fmt1(share)}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${fmt2(item.monthlyCost(ratePerKwh))} $currencySymbol",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${fmt1(item.monthlyKwh)} ك.و.س/شهر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // LTR canvas + X labels so touch x-coordinates align deterministically
                val gridColor = MaterialTheme.colorScheme.outlineVariant
                val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                val activeBorder = MaterialTheme.colorScheme.onSurface

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            // Y-Axis Labels
                            Column(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(180.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.End
                            ) {
                                val steps = listOf(1.0, 0.75, 0.5, 0.25, 0.0)
                                steps.forEach { frac ->
                                    Text(
                                        text = fmt1(yMax * frac).removeSuffix(".0"),
                                        fontSize = 10.sp,
                                        color = labelColor,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))

                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(180.dp)
                                    .pointerInput(topItems) {
                                        detectTapGestures { offset ->
                                            val slotW = size.width / topItems.size.toFloat()
                                            val idx = (offset.x / slotW).toInt()
                                                .coerceIn(0, topItems.lastIndex)
                                            onSelectBar(topItems[idx].id)
                                        }
                                    }
                            ) {
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                                val gridLevels = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
                                gridLevels.forEach { frac ->
                                    val y = size.height * frac
                                    drawLine(
                                        color = gridColor.copy(alpha = if (frac == 1f) 0.9f else 0.55f),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = if (frac == 1f) 2f else 1.5f,
                                        pathEffect = if (frac == 1f) null else dashEffect
                                    )
                                }

                                val count = topItems.size
                                val slotW = size.width / count.toFloat()
                                val barW = (slotW * 0.58f).coerceIn(18f, 64f)

                                topItems.forEachIndexed { idx, item ->
                                    val value = values[idx]
                                    val ratio = (value / yMax).toFloat().coerceIn(0f, 1f)
                                    val barHeight = (ratio * size.height * animProgress).coerceAtLeast(4f)
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    val top = size.height - barHeight
                                    val isSelected = selectedItem?.id == item.id
                                    val baseColor = item.category.color
                                    val alpha = if (selectedItem == null || isSelected) 1f else 0.42f

                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                baseColor.copy(alpha = alpha),
                                                baseColor.copy(alpha = alpha * 0.65f)
                                            ),
                                            startY = top,
                                            endY = size.height
                                        ),
                                        topLeft = Offset(left, top),
                                        size = Size(barW, barHeight),
                                        cornerRadius = CornerRadius(10f, 10f)
                                    )
                                    if (isSelected) {
                                        drawRoundRect(
                                            color = activeBorder.copy(alpha = 0.65f),
                                            topLeft = Offset(left, top),
                                            size = Size(barW, barHeight),
                                            cornerRadius = CornerRadius(10f, 10f),
                                            style = Stroke(width = 3f)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // X-Axis Labels aligned under Canvas
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 48.dp)
                        ) {
                            topItems.forEach { item ->
                                val isSelected = selectedItem?.id == item.id
                                Text(
                                    text = item.nameAr.split(" ").firstOrNull().orEmpty(),
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else labelColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectBar(item.id) }
                                        .padding(vertical = 2.dp)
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
fun CategoryDonutChartCard(
    slices: List<CategoryBreakdownSlice>,
    currencySymbol: String,
    selectedCategory: ApplianceCategory?,
    onSelectCategory: (ApplianceCategory?) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalKwh = slices.sumOf { it.monthlyKwh }
    val totalCost = slices.sumOf { it.monthlyCost }
    var sweepStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { sweepStarted = true }
    val sweepAnim by animateFloatAsState(
        targetValue = if (sweepStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )
    val activeSlice = slices.firstOrNull { it.category == selectedCategory }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("energy_donut_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DonutLarge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "توزيع الاستهلاك حسب الفئة",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (slices.isEmpty()) {
                ChartEmptyState("لا توجد بيانات فئات للعرض حالياً")
            } else {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(164.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(slices) {
                                    detectTapGestures { offset ->
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val dx = offset.x - cx
                                        val dy = offset.y - cy
                                        val dist = hypot(dx, dy)
                                        val minDim = minOf(size.width, size.height)
                                        val minR = minDim * 0.24f
                                        val maxR = minDim * 0.50f
                                        if (dist in minR..maxR) {
                                            var deg = (atan2(dy, dx) * 180.0 / PI) + 90.0
                                            if (deg < 0.0) deg += 360.0
                                            var acc = 0.0
                                            val hit = slices.firstOrNull { slice ->
                                                val sweep = (slice.percentage / 100.0) * 360.0
                                                val matched = deg in acc..(acc + sweep)
                                                acc += sweep
                                                matched
                                            }
                                            onSelectCategory(hit?.category)
                                        } else {
                                            onSelectCategory(null)
                                        }
                                    }
                                }
                        ) {
                            val strokeW = 34f
                            val inset = strokeW / 2f + 10f
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW)
                            )

                            var startAngle = -90f
                            val gap = if (slices.size > 1) 2.5f else 0f
                            slices.forEach { slice ->
                                val rawSweep = ((slice.percentage / 100.0) * 360.0).toFloat() * sweepAnim
                                val drawSweep = (rawSweep - gap).coerceAtLeast(1f)
                                val isSelected = selectedCategory == slice.category
                                val alpha = if (selectedCategory == null || isSelected) 1f else 0.35f
                                drawArc(
                                    color = slice.category.color.copy(alpha = alpha),
                                    startAngle = startAngle,
                                    sweepAngle = drawSweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(
                                        width = if (isSelected) strokeW + 10f else strokeW,
                                        cap = StrokeCap.Butt
                                    )
                                )
                                startAngle += rawSweep
                            }
                        }

                        // Center KPI Readout
                        AnimatedContent(
                            targetState = activeSlice,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "donut_center"
                        ) { focused ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (focused != null) {
                                    Text(
                                        text = "${focused.percentage.roundToInt()}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Black,
                                        color = focused.category.color
                                    )
                                    Text(
                                        text = "${fmt1(focused.monthlyKwh)} ك.و.س",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${fmt1(focused.monthlyCost)} $currencySymbol",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = fmt1(totalKwh).removeSuffix(".0"),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "ك.و.س / شهر",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${fmt1(totalCost)} $currencySymbol",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Legend list
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slices.forEach { slice ->
                            val isSelected = selectedCategory == slice.category
                            Surface(
                                color = if (isSelected) slice.category.color.copy(alpha = 0.14f)
                                else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectCategory(slice.category) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(slice.category.color)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = slice.category.labelAr,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${slice.percentage.roundToInt()}%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = slice.category.color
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

@Composable
fun SeasonalTrendLineChartCard(
    trend: List<MonthlyTrendPoint>,
    currencySymbol: String,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeIndex = selectedIndex.coerceIn(0, (trend.size - 1).coerceAtLeast(0))
    val activePoint = trend.getOrNull(safeIndex)
    val lineColor = MaterialTheme.colorScheme.primary
    val secondaryColor = ElectricAmber
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    val maxCost = (trend.maxOfOrNull { it.estimatedCost } ?: 10.0).coerceAtLeast(1.0)
    val minCost = (trend.minOfOrNull { it.estimatedCost } ?: 0.0) * 0.80
    val yRange = (maxCost * 1.15 - minCost).coerceAtLeast(1.0)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("energy_trend_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ShowChart,
                        contentDescription = null,
                        tint = lineColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "التوقع الموسمي للتكلفة (6 أشهر)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = "تقدير موسمي محسوب تلقائياً بناءً على أجهزتك النشطة (التكييف صيفاً والتدفئة شتاءً)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )

            if (trend.isEmpty() || maxCost <= 1.0) {
                ChartEmptyState("فعّل بعض الأجهزة لعرض التوقع الموسمي")
            } else {
                activePoint?.let { pt ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "شهر ${pt.monthLabelAr}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${fmt1(pt.estimatedKwh)} ك.و.س  •  ${fmt2(pt.estimatedCost)} $currencySymbol",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Black,
                                color = lineColor
                            )
                        }
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(160.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(fmt1(minCost + yRange).removeSuffix(".0"), fontSize = 10.sp, color = labelColor)
                                Text(fmt1(minCost + yRange * 0.5).removeSuffix(".0"), fontSize = 10.sp, color = labelColor)
                                Text(fmt1(minCost).removeSuffix(".0"), fontSize = 10.sp, color = labelColor)
                            }
                            Spacer(modifier = Modifier.width(6.dp))

                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(160.dp)
                                    .pointerInput(trend.size) {
                                        detectTapGestures { offset ->
                                            val idx = ((offset.x / size.width) * (trend.size - 1))
                                                .roundToInt()
                                                .coerceIn(0, trend.lastIndex)
                                            onSelectIndex(idx)
                                        }
                                    }
                                    .pointerInput(trend.size) {
                                        detectHorizontalDragGestures { change, _ ->
                                            val idx = ((change.position.x / size.width) * (trend.size - 1))
                                                .roundToInt()
                                                .coerceIn(0, trend.lastIndex)
                                            onSelectIndex(idx)
                                        }
                                    }
                            ) {
                                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                                listOf(0f, 0.5f, 1f).forEach { frac ->
                                    val y = size.height * frac
                                    drawLine(
                                        color = gridColor.copy(alpha = 0.6f),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 1.5f,
                                        pathEffect = if (frac == 1f) null else dash
                                    )
                                }

                                val padH = 14f
                                val usableW = (size.width - padH * 2).coerceAtLeast(1f)
                                val pts = trend.mapIndexed { idx, point ->
                                    val x = padH + (idx.toFloat() / (trend.size - 1).coerceAtLeast(1)) * usableW
                                    val norm = ((point.estimatedCost - minCost) / yRange).toFloat().coerceIn(0f, 1f)
                                    val y = size.height - (norm * size.height)
                                    Offset(x, y)
                                }

                                val curve = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 0 until pts.lastIndex) {
                                        val p0 = pts[i]
                                        val p1 = pts[i + 1]
                                        val cx = (p0.x + p1.x) / 2f
                                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                    }
                                }

                                val fillPath = Path().apply {
                                    addPath(curve)
                                    lineTo(pts.last().x, size.height)
                                    lineTo(pts.first().x, size.height)
                                    close()
                                }

                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            lineColor.copy(alpha = 0.30f),
                                            lineColor.copy(alpha = 0.02f)
                                        )
                                    )
                                )

                                drawPath(
                                    path = curve,
                                    color = lineColor,
                                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                                )

                                // Vertical crosshair at selected month
                                val activeOffset = pts[safeIndex]
                                drawLine(
                                    color = secondaryColor.copy(alpha = 0.7f),
                                    start = Offset(activeOffset.x, 0f),
                                    end = Offset(activeOffset.x, size.height),
                                    strokeWidth = 2.5f,
                                    pathEffect = dash
                                )

                                pts.forEachIndexed { idx, pt ->
                                    val isActive = idx == safeIndex
                                    if (isActive) {
                                        drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 16f, center = pt)
                                        drawCircle(color = lineColor, radius = 9f, center = pt)
                                        drawCircle(color = surfaceColor, radius = 4f, center = pt)
                                    } else {
                                        drawCircle(color = lineColor, radius = 5.5f, center = pt)
                                        drawCircle(color = surfaceColor, radius = 2.5f, center = pt)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 48.dp)
                        ) {
                            trend.forEachIndexed { idx, pt ->
                                val isActive = idx == safeIndex
                                Text(
                                    text = pt.monthLabelAr,
                                    fontSize = 10.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isActive) lineColor else labelColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectIndex(idx) }
                                        .padding(vertical = 2.dp)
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
fun PeakUsageTipsCard(
    highestConsumer: HomeApplianceItem?,
    ratePerKwh: Double,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = highestConsumer != null) {
        highestConsumer?.let { item ->
            val savedMonthly = item.savingsIfMinusOneHour(ratePerKwh)
            Surface(
                color = SafetyGreen.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SafetyGreen.copy(alpha = 0.35f)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SafetyGreen.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = SafetyGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "فرصة توفير فورية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "الجهاز الأعلى استهلاكاً هو «${item.nameAr}». تقليل تشغيله بمقدار ساعة واحدة يومياً يوفر لك تقريباً ${fmt2(savedMonthly)} $currencySymbol شهرياً (${fmt1(savedMonthly * 12)} $currencySymbol سنوياً).",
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
private fun ChartEmptyState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
