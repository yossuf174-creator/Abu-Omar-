package com.example.data.model.electrical

enum class ToolCategory(val titleAr: String, val iconName: String) {
    ALL("الكل", "All"),
    MEASURING_TESTING("أجهزة القياس والفحص", "Speed"),
    INSULATED_HAND("الأدوات اليدوية المعزولة", "Handyman"),
    POWER_TOOLS("المعدات الكهربائية والآلات", "Power"),
    WIRING_COMPONENTS("لوحات ومستلزمات التوصيل", "Cable"),
    SAFETY_PPE("معدات السلامة والوقاية", "Shield")
}

data class ElectricalTool(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val category: ToolCategory,
    val voltageRating: String, // e.g. "1000V VDE", "CAT III 600V", "220V AC"
    val shortDesc: String,
    val fullDescription: String,
    val primaryUse: String,
    val howToUse: List<String>,
    val safetyTips: List<String>,
    val specifications: Map<String, String>,
    val isEssential: Boolean = true
)

enum class SymbolCategory(val titleAr: String) {
    SWITCHES_BREAKERS("مفاتيح وقواطع"),
    PROTECTION_EARTH("حماية وتأريض"),
    LOADS_MOTORS("أحمال وإنارة ومحركات"),
    COMPONENTS("عناصر أساسية"),
    ELECTRONICS("إلكترونيات وقدرة"),
    SOURCES_METERS("مصادر وأجهزة قياس"),
    PANELS_SCHEMATICS("لوحات وتوزيع")
}

data class ElectricalSymbol(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val category: SymbolCategory,
    val standardCode: String, // e.g. IEC 60617-07-13
    val description: String,
    val practicalUse: String,
    val symbolType: String, // Used to render the exact schematic shape
    val terminals: String = "",
    val wiringNotes: String = "",
    val commonMistake: String = "",
    val keySpecs: List<String> = emptyList(),
    val ansiCode: String = ""
)

data class SchematicDiagram(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val standardRef: String,
    val summary: String,
    val diagramType: String,
    val symbolIds: List<String>,
    val steps: List<String>,
    val notes: String
)

data class StandardComparisonItem(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val iecCode: String,
    val ansiCode: String,
    val iecSymbolType: String,
    val ansiSymbolType: String,
    val keyDifference: String
)

data class SafetyRule(
    val id: Int,
    val title: String,
    val summary: String,
    val detailedProcedure: String,
    val isCritical: Boolean = true
)

data class TroubleshootingItem(
    val id: String,
    val title: String,
    val symptoms: String,
    val probableCauses: List<String>,
    val solutionSteps: List<String>,
    val warning: String
)
