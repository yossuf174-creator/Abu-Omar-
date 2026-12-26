package com.example.ui.electrical

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SavedCalculationInput
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange
import com.example.ui.viewmodel.SavedCalcsUiState
import com.example.ui.viewmodel.SavedCalculationsViewModel
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class CalcTab(val title: String) {
    OHM_LAW("قانون أوم والقدرة"),
    CIRCUIT_BUILDER("رسم الدوائر"),
    RESISTOR_COLOR("ألوان المقاومات"),
    UNIT_CONVERTER("تحويل الوحدات"),
    WIRE_SIZE("مقاس السلك"),
    ENERGY_COST("استهلاك وتكلفة الطاقة"),
    FAVORITES("المفضلة")
}

@Composable
fun ElectricalCalculatorsScreen(
    modifier: Modifier = Modifier,
    savedCalcViewModel: SavedCalculationsViewModel? = null,
    isSignedIn: Boolean = false,
    onRequestSignIn: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(CalcTab.OHM_LAW) }
    var pendingSaveInput by remember { mutableStateOf<SavedCalculationInput?>(null) }
    var showSignInPromptDialog by remember { mutableStateOf(false) }

    val savedState = savedCalcViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val favoritesCount = (savedState as? SavedCalcsUiState.Success)?.items?.size ?: 0
    val isSaving = savedCalcViewModel?.isSaving?.collectAsStateWithLifecycle()?.value ?: false
    val actionMessage = savedCalcViewModel?.actionMessage?.collectAsStateWithLifecycle()?.value

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank() && savedCalcViewModel != null) {
            Toast.makeText(context, actionMessage, Toast.LENGTH_SHORT).show()
            savedCalcViewModel.clearActionMessage()
        }
    }

    val handleSaveRequest: (SavedCalculationInput) -> Unit = { input ->
        if (isSignedIn && savedCalcViewModel != null) {
            pendingSaveInput = input
        } else {
            showSignInPromptDialog = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("electrical_calculators_screen")
    ) {
        // Scrollable Tab Row for crisp Arabic labels across all calculators + favorites
        ScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 12.dp
        ) {
            CalcTab.entries.forEach { tab ->
                val label = if (tab == CalcTab.FAVORITES && favoritesCount > 0) {
                    "${tab.title} ($favoritesCount)"
                } else {
                    tab.title
                }
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    text = {
                        Text(
                            text = label,
                            fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("calc_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Tab Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp)
        ) {
            when (selectedTab) {
                CalcTab.OHM_LAW -> OhmsLawCalculator(onSaveFavorite = handleSaveRequest)
                CalcTab.CIRCUIT_BUILDER -> CircuitBuilderScreen()
                CalcTab.RESISTOR_COLOR -> ResistorColorCalculator(onSaveFavorite = handleSaveRequest)
                CalcTab.UNIT_CONVERTER -> ElectricalUnitConverterSection(onSaveFavorite = handleSaveRequest)
                CalcTab.WIRE_SIZE -> WireSizingCalculator()
                CalcTab.ENERGY_COST -> EnergyCostCalculator()
                CalcTab.FAVORITES -> SavedCalculationsTabContent(
                    viewModel = savedCalcViewModel,
                    isSignedIn = isSignedIn,
                    onRequestSignIn = onRequestSignIn
                )
            }
        }
    }

    pendingSaveInput?.let { input ->
        if (savedCalcViewModel != null) {
            SaveFavoriteDialog(
                input = input,
                isSaving = isSaving,
                onDismiss = { pendingSaveInput = null },
                onConfirm = { title, note ->
                    savedCalcViewModel.saveCalculation(
                        input.copy(title = title, note = note)
                    ) { ok ->
                        if (ok) {
                            pendingSaveInput = null
                        }
                    }
                }
            )
        }
    }

    if (showSignInPromptDialog) {
        AlertDialog(
            onDismissRequest = { showSignInPromptDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("تسجيل الدخول لحفظ المفضلة") },
            text = {
                Text("لحفظ نتائج قانون أوم والمقاومات والقدرة في قائمة المفضلة الخاصة بك، يرجى تسجيل الدخول بحساب Google.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignInPromptDialog = false
                        onRequestSignIn()
                    },
                    modifier = Modifier.testTag("calc_sign_in_prompt_confirm")
                ) {
                    Text("تسجيل الدخول")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignInPromptDialog = false }) {
                    Text("لاحقاً")
                }
            }
        )
    }
}

// ---------------------------------------------------------------------------
// 1. OHM'S LAW CALCULATOR
// ---------------------------------------------------------------------------
@Composable
fun OhmsLawCalculator(
    onSaveFavorite: ((SavedCalculationInput) -> Unit)? = null
) {
    OhmsLawCalculatorSection(onSaveFavorite = onSaveFavorite)
}

// ---------------------------------------------------------------------------
// 2. WIRE SIZING & VOLTAGE DROP CALCULATOR
// ---------------------------------------------------------------------------
@Composable
fun WireSizingCalculator() {
    WireSizingCalculatorSection()
}

// ---------------------------------------------------------------------------
// 3. ENERGY CONSUMPTION & COST CALCULATOR
// ---------------------------------------------------------------------------
@Composable
fun EnergyCostCalculator() {
    var appliancePowerWatts by remember { mutableStateOf("1500") }
    var hoursPerDay by remember { mutableStateOf("8") }
    var costPerKwh by remember { mutableStateOf("0.20") }

    val watts = appliancePowerWatts.toDoubleOrNull() ?: 0.0
    val hours = hoursPerDay.toDoubleOrNull() ?: 0.0
    val rate = costPerKwh.toDoubleOrNull() ?: 0.0

    val dailyKwh = (watts * hours) / 1000.0
    val monthlyKwh = dailyKwh * 30.0
    val yearlyKwh = dailyKwh * 365.0

    val dailyCost = dailyKwh * rate
    val monthlyCost = monthlyKwh * rate
    val yearlyCost = yearlyKwh * rate

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "حاسبة استهلاك الطاقة وتكلفة فاتورة الكهرباء",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = appliancePowerWatts,
                onValueChange = { appliancePowerWatts = it },
                label = { Text("قدرة الجهاز (واط W)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = hoursPerDay,
                onValueChange = { hoursPerDay = it },
                label = { Text("ساعات التشغيل/يوم") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = costPerKwh,
            onValueChange = { costPerKwh = it },
            label = { Text("سعر الكيلوواط/ساعة (التعرفة)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Cost Estimates Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "تقدير الاستهلاك والتكلفة المتوقعة:",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                ResultRow("الاستهلاك اليومي:", String.format(Locale.US, "%.2f", dailyKwh), "kWh")
                ResultRow("التكلفة اليومية التقديرية:", String.format(Locale.US, "%.2f", dailyCost), "")
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)

                ResultRow("الاستهلاك الشهري (30 يوماً):", String.format(Locale.US, "%.1f", monthlyKwh), "kWh")
                ResultRow("فاتورة الشهر التقديرية:", String.format(Locale.US, "%.2f", monthlyCost), "")
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)

                ResultRow("الاستهلاك السنوي:", String.format(Locale.US, "%.1f", yearlyKwh), "kWh")
                ResultRow("التكلفة السنوية الإجمالية:", String.format(Locale.US, "%.2f", yearlyCost), "")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. RESISTOR COLOR CODE CALCULATOR
// ---------------------------------------------------------------------------
data class ColorBand(
    val nameAr: String,
    val color: Color,
    val digit: Int,
    val multiplier: Double,
    val tolerance: Double? = null
)

val resColors = listOf(
    ColorBand("أسود", Color(0xFF1E1E1E), 0, 1.0, null),
    ColorBand("بني", Color(0xFF8D5B4C), 1, 10.0, 1.0),
    ColorBand("أحمر", Color(0xFFE53935), 2, 100.0, 2.0),
    ColorBand("برتقالي", Color(0xFFFB8C00), 3, 1000.0, null),
    ColorBand("أصفر", Color(0xFFFDD835), 4, 10000.0, null),
    ColorBand("أخضر", Color(0xFF43A047), 5, 100000.0, 0.5),
    ColorBand("أزرق", Color(0xFF1E88E5), 6, 1000000.0, 0.25),
    ColorBand("بنفسجي", Color(0xFF8E24AA), 7, 10000000.0, 0.1),
    ColorBand("رمادي", Color(0xFF757575), 8, 100000000.0, 0.05),
    ColorBand("أبيض", Color(0xFFF5F5F5), 9, 1000000000.0, null),
    ColorBand("ذهبي", Color(0xFFFFD700), -1, 0.1, 5.0),
    ColorBand("فضي", Color(0xFFC0C0C0), -1, 0.01, 10.0)
)

@Composable
fun ResistorColorCalculator(
    onSaveFavorite: ((SavedCalculationInput) -> Unit)? = null
) {
    ResistorColorCalculatorSection(onSaveFavorite = onSaveFavorite)
}

@Composable
fun ColorCircleButton(
    colorBand: ColorBand,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colorBand.color)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (colorBand.color == Color(0xFFF5F5F5) || colorBand.color == Color(0xFFFDD835)) Color.Black else Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ResultRow(label: String, value: String, unit: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (unit.isNotEmpty()) "$value $unit" else value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun formatNum(d: Double?): String {
    if (d == null) return "-"
    return if (d == d.toLong().toDouble()) {
        d.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", d)
    }
}
