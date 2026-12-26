package com.example.ui.electrical

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.electrical.ElectricalData
import com.example.data.model.electrical.ElectricalSymbol
import com.example.data.model.electrical.SafetyRule
import com.example.data.model.electrical.SymbolCategory
import com.example.data.model.electrical.TroubleshootingItem
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange

enum class GuideSection(val title: String) {
    SYMBOLS("رموز المخططات"),
    SAFETY_RULES("قواعد السلامة الـ 10"),
    TROUBLESHOOTING("تشخيص الأعطال")
}

@Composable
fun ElectricalSymbolsScreen(
    modifier: Modifier = Modifier
) {
    var currentSection by remember { mutableStateOf(GuideSection.SYMBOLS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("electrical_symbols_screen")
    ) {
        // Tab Row
        TabRow(
            selectedTabIndex = currentSection.ordinal,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            GuideSection.entries.forEach { section ->
                Tab(
                    selected = currentSection == section,
                    onClick = { currentSection = section },
                    text = {
                        Text(
                            text = section.title,
                            fontWeight = if (currentSection == section) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp)
        ) {
            when (currentSection) {
                GuideSection.SYMBOLS -> SymbolsSection()
                GuideSection.SAFETY_RULES -> SafetyRulesSection()
                GuideSection.TROUBLESHOOTING -> TroubleshootingSection()
            }
        }
    }
}

@Composable
fun SymbolsSection() {
    SymbolsLibrarySection()
}

@Composable
fun SymbolCard(symbol: ElectricalSymbol) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Visual Symbol Canvas
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SymbolCanvas(symbolType = symbol.symbolType)
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = symbol.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = symbol.standardCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = symbol.nameEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = symbol.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "الاستخدام: ${symbol.practicalUse}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun SymbolCanvas(symbolType: String) {
    val strokeColor = MaterialTheme.colorScheme.onSurface
    Canvas(modifier = Modifier.size(44.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 3.5f)

        when (symbolType) {
            "BREAKER" -> {
                drawLine(strokeColor, Offset(4f, h / 2), Offset(14f, h / 2), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(14f, h / 2), Offset(32f, 8f), strokeWidth = 3.5f)
                drawCircle(strokeColor, radius = 4f, center = Offset(32f, 8f))
                drawLine(strokeColor, Offset(30f, h / 2), Offset(w - 4f, h / 2), strokeWidth = 3.5f)
                // Cross mark for breaker
                drawLine(strokeColor, Offset(18f, 18f), Offset(28f, 28f), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(28f, 18f), Offset(18f, 28f), strokeWidth = 3.5f)
            }
            "RCD" -> {
                drawRect(strokeColor, topLeft = Offset(6f, 6f), size = Size(w - 12f, h - 12f), style = stroke)
                drawCircle(strokeColor, radius = 9f, center = Offset(w / 2, h / 2), style = stroke)
                drawLine(strokeColor, Offset(w / 2, 2f), Offset(w / 2, 10f), strokeWidth = 3f)
            }
            "SWITCH_1P" -> {
                drawLine(strokeColor, Offset(4f, h / 2), Offset(14f, h / 2), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(14f, h / 2), Offset(30f, 12f), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(30f, h / 2), Offset(w - 4f, h / 2), strokeWidth = 3.5f)
            }
            "SWITCH_2WAY" -> {
                drawLine(strokeColor, Offset(4f, h / 2), Offset(14f, h / 2), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(14f, h / 2), Offset(30f, 10f), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(30f, 10f), Offset(w - 4f, 10f), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(30f, h - 10f), Offset(w - 4f, h - 10f), strokeWidth = 3.5f)
            }
            "SOCKET_EARTH" -> {
                drawArc(strokeColor, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(6f, 10f), size = Size(w - 12f, h - 20f), style = stroke)
                drawLine(strokeColor, Offset(6f, h / 2), Offset(w - 6f, h / 2), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(w / 2, 10f), Offset(w / 2, 0f), strokeWidth = 3.5f)
            }
            "LIGHTING" -> {
                drawCircle(strokeColor, radius = 16f, center = Offset(w / 2, h / 2), style = stroke)
                drawLine(strokeColor, Offset(w / 2 - 11f, h / 2 - 11f), Offset(w / 2 + 11f, h / 2 + 11f), strokeWidth = 3f)
                drawLine(strokeColor, Offset(w / 2 + 11f, h / 2 - 11f), Offset(w / 2 - 11f, h / 2 + 11f), strokeWidth = 3f)
            }
            "MOTOR" -> {
                drawCircle(strokeColor, radius = 17f, center = Offset(w / 2, h / 2), style = stroke)
                // Draw letter M in center
                drawLine(strokeColor, Offset(14f, 28f), Offset(14f, 16f), strokeWidth = 3f)
                drawLine(strokeColor, Offset(14f, 16f), Offset(22f, 24f), strokeWidth = 3f)
                drawLine(strokeColor, Offset(22f, 24f), Offset(30f, 16f), strokeWidth = 3f)
                drawLine(strokeColor, Offset(30f, 16f), Offset(30f, 28f), strokeWidth = 3f)
            }
            "EARTH" -> {
                drawLine(strokeColor, Offset(w / 2, 4f), Offset(w / 2, 22f), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(6f, 22f), Offset(w - 6f, 22f), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(12f, 29f), Offset(w - 12f, 29f), strokeWidth = 3.5f)
                drawLine(strokeColor, Offset(18f, 36f), Offset(w - 18f, 36f), strokeWidth = 3.5f)
            }
            "TRANSFORMER" -> {
                drawCircle(strokeColor, radius = 11f, center = Offset(18f, h / 2), style = stroke)
                drawCircle(strokeColor, radius = 11f, center = Offset(26f, h / 2), style = stroke)
            }
            "FUSE" -> {
                drawRect(strokeColor, topLeft = Offset(10f, 14f), size = Size(w - 20f, h - 28f), style = stroke)
                drawLine(strokeColor, Offset(2f, h / 2), Offset(w - 2f, h / 2), strokeWidth = 3f)
            }
            else -> {
                drawCircle(strokeColor, radius = 14f, center = Offset(w / 2, h / 2), style = stroke)
            }
        }
    }
}

@Composable
fun SafetyRulesSection() {
    val rules = remember { ElectricalData.safetyRules }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SafetyOrange.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = SafetyOrange,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "القواعد الذهبية الـ 10 للسلامة الكهربائية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SafetyOrange
                        )
                        Text(
                            text = "احترام هذه القواعد يحفظ الأرواح ويمنع الصعق والحرائق بنسبة 100%.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        items(rules, key = { it.id }) { rule ->
            SafetyRuleCard(rule)
        }
    }
}

@Composable
fun SafetyRuleCard(rule: SafetyRule) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (rule.isCritical) SafetyOrange else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${rule.id}",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = rule.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "الإجراء الميداني الإلزامي:",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = rule.detailedProcedure,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TroubleshootingSection() {
    val items = remember { ElectricalData.troubleshootingItems }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "دليل تشخيص وإصلاح الأعطال الكهربائية الشائعة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "خطوات منهجية لعلاج فصل القواطع، سخونة الأسلاك، ومشاكل التأريض.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(items, key = { it.id }) { item ->
            TroubleshootingCard(item)
        }
    }
}

@Composable
fun TroubleshootingCard(item: TroubleshootingItem) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "الأعراض: ${item.symptoms}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 1
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(thickness = 0.5.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "الأسباب المحتملة:",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    item.probableCauses.forEach { cause ->
                        Text(
                            text = "• $cause",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "خطوات العلاج والإصلاح:",
                        fontWeight = FontWeight.Bold,
                        color = SafetyGreen
                    )
                    item.solutionSteps.forEachIndexed { i, step ->
                        Text(
                            text = "${i + 1}. $step",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = SafetyOrange.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = SafetyOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.warning,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SafetyOrange
                            )
                        }
                    }
                }
            }
        }
    }
}
