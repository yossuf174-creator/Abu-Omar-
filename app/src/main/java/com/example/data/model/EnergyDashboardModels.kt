package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange
import java.util.UUID

enum class ApplianceCategory(
    val labelAr: String,
    val color: Color,
    val summerFactor: Double,
    val winterFactor: Double
) {
    COOLING(
        labelAr = "التكييف والتبريد",
        color = ElectricCyan,
        summerFactor = 1.45,
        winterFactor = 0.55
    ),
    HEATING_KITCHEN(
        labelAr = "المطبخ والتسخين",
        color = SafetyOrange,
        summerFactor = 0.85,
        winterFactor = 1.30
    ),
    LAUNDRY(
        labelAr = "الغسيل والتنظيف",
        color = ElectricBlue,
        summerFactor = 1.05,
        winterFactor = 1.00
    ),
    LIGHTING(
        labelAr = "الإضاءة والإنارة",
        color = ElectricAmber,
        summerFactor = 0.90,
        winterFactor = 1.15
    ),
    ENTERTAINMENT_OFFICE(
        labelAr = "الترفيه والمكاتب",
        color = SafetyGreen,
        summerFactor = 1.00,
        winterFactor = 1.05
    )
}

enum class CurrencyOption(
    val code: String,
    val symbolAr: String,
    val defaultRatePerKwh: Double
) {
    SAR(code = "SAR", symbolAr = "ر.س", defaultRatePerKwh = 0.18),
    EGP(code = "EGP", symbolAr = "ج.م", defaultRatePerKwh = 1.25),
    AED(code = "AED", symbolAr = "د.إ", defaultRatePerKwh = 0.29),
    USD(code = "USD", symbolAr = "$", defaultRatePerKwh = 0.16)
}

data class HomeApplianceItem(
    val id: String = UUID.randomUUID().toString(),
    val nameAr: String,
    val category: ApplianceCategory,
    val wattageWatts: Double,
    val hoursPerDay: Double,
    val quantity: Int = 1,
    val daysPerMonth: Int = 30,
    val isEnabled: Boolean = true
) {
    val totalWattage: Double
        get() = wattageWatts * quantity.coerceAtLeast(1)

    val dailyKwh: Double
        get() = if (!isEnabled) 0.0 else (wattageWatts * hoursPerDay * quantity.coerceAtLeast(1)) / 1000.0

    val monthlyKwh: Double
        get() = dailyKwh * daysPerMonth.coerceIn(1, 31)

    fun monthlyCost(ratePerKwh: Double): Double = monthlyKwh * ratePerKwh.coerceAtLeast(0.0)

    fun savingsIfMinusOneHour(ratePerKwh: Double): Double {
        if (!isEnabled || hoursPerDay <= 0.0) return 0.0
        val reducedHours = (hoursPerDay - 1.0).coerceAtLeast(0.0)
        val deltaHours = hoursPerDay - reducedHours
        val savedKwh = (wattageWatts * deltaHours * quantity.coerceAtLeast(1) * daysPerMonth) / 1000.0
        return savedKwh * ratePerKwh.coerceAtLeast(0.0)
    }
}

data class CategoryBreakdownSlice(
    val category: ApplianceCategory,
    val monthlyKwh: Double,
    val monthlyCost: Double,
    val percentage: Double
)

data class MonthlyTrendPoint(
    val monthLabelAr: String,
    val estimatedKwh: Double,
    val estimatedCost: Double
)

data class AppliancePreset(
    val nameAr: String,
    val category: ApplianceCategory,
    val wattageWatts: Double,
    val hoursPerDay: Double
)

enum class ChartMetricMode(val labelAr: String) {
    KWH("ك.و.س"),
    COST("التكلفة")
}

val APPLIANCE_PRESETS: List<AppliancePreset> = listOf(
    AppliancePreset("مكيف سبليت 1.5 طن", ApplianceCategory.COOLING, 1500.0, 8.0),
    AppliancePreset("ثلاجة منزلية إنفرتر", ApplianceCategory.COOLING, 180.0, 24.0),
    AppliancePreset("مروحة سقف", ApplianceCategory.COOLING, 65.0, 10.0),
    AppliancePreset("سخان ماء كهربائي", ApplianceCategory.HEATING_KITCHEN, 2000.0, 2.5),
    AppliancePreset("فرن / مايكروويف", ApplianceCategory.HEATING_KITCHEN, 1200.0, 1.0),
    AppliancePreset("غلاية مياه (كاتل)", ApplianceCategory.HEATING_KITCHEN, 1800.0, 0.4),
    AppliancePreset("غسالة ملابس", ApplianceCategory.LAUNDRY, 600.0, 1.5),
    AppliancePreset("مكواة كهربائية", ApplianceCategory.LAUNDRY, 1500.0, 0.6),
    AppliancePreset("مكنسة كهربائية", ApplianceCategory.LAUNDRY, 1400.0, 0.5),
    AppliancePreset("إضاءة LED المنزل", ApplianceCategory.LIGHTING, 12.0, 7.0),
    AppliancePreset("تلفاز LED 55 بوصة", ApplianceCategory.ENTERTAINMENT_OFFICE, 120.0, 5.0),
    AppliancePreset("كمبيوتر مكتبي + شاشة", ApplianceCategory.ENTERTAINMENT_OFFICE, 320.0, 4.0)
)

fun defaultHomeAppliances(): List<HomeApplianceItem> = listOf(
    HomeApplianceItem(
        id = "ac_split",
        nameAr = "مكيف سبليت 1.5 طن",
        category = ApplianceCategory.COOLING,
        wattageWatts = 1500.0,
        hoursPerDay = 8.0,
        quantity = 1
    ),
    HomeApplianceItem(
        id = "fridge",
        nameAr = "ثلاجة منزلية",
        category = ApplianceCategory.COOLING,
        wattageWatts = 180.0,
        hoursPerDay = 24.0,
        quantity = 1
    ),
    HomeApplianceItem(
        id = "water_heater",
        nameAr = "سخان ماء كهربائي",
        category = ApplianceCategory.HEATING_KITCHEN,
        wattageWatts = 2000.0,
        hoursPerDay = 2.0,
        quantity = 1
    ),
    HomeApplianceItem(
        id = "washing_machine",
        nameAr = "غسالة ملابس",
        category = ApplianceCategory.LAUNDRY,
        wattageWatts = 600.0,
        hoursPerDay = 1.5,
        quantity = 1
    ),
    HomeApplianceItem(
        id = "microwave",
        nameAr = "مايكروويف / فرن",
        category = ApplianceCategory.HEATING_KITCHEN,
        wattageWatts = 1200.0,
        hoursPerDay = 0.8,
        quantity = 1
    ),
    HomeApplianceItem(
        id = "led_lights",
        nameAr = "مصابيح LED",
        category = ApplianceCategory.LIGHTING,
        wattageWatts = 12.0,
        hoursPerDay = 7.0,
        quantity = 10
    ),
    HomeApplianceItem(
        id = "smart_tv",
        nameAr = "تلفاز ذكي 55 بوصة",
        category = ApplianceCategory.ENTERTAINMENT_OFFICE,
        wattageWatts = 120.0,
        hoursPerDay = 5.0,
        quantity = 1
    ),
    HomeApplianceItem(
        id = "desktop_pc",
        nameAr = "كمبيوتر مكتبي",
        category = ApplianceCategory.ENTERTAINMENT_OFFICE,
        wattageWatts = 300.0,
        hoursPerDay = 3.5,
        quantity = 1
    )
)

/**
 * Computes a 6-month seasonal estimate derived from the user's active appliance categories
 * (cooling loads peak in summer; water/heating loads rise in cooler months).
 */
fun buildSeasonalTrend(
    appliances: List<HomeApplianceItem>,
    ratePerKwh: Double
): List<MonthlyTrendPoint> {
    val active = appliances.filter { it.isEnabled }
    val months = listOf(
        "مايو" to 0.35,
        "يونيو" to 0.70,
        "يوليو" to 1.00,
        "أغسطس" to 0.95,
        "سبتمبر" to 0.60,
        "أكتوبر" to 0.25
    )
    return months.map { (label, summerBlend) ->
        val winterBlend = 1.0 - summerBlend
        val monthKwh = active.sumOf { item ->
            val factor = (item.category.summerFactor * summerBlend) +
                (item.category.winterFactor * winterBlend)
            item.monthlyKwh * factor
        }
        MonthlyTrendPoint(
            monthLabelAr = label,
            estimatedKwh = monthKwh,
            estimatedCost = monthKwh * ratePerKwh.coerceAtLeast(0.0)
        )
    }
}
