package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Date

/**
 * Supported calculation categories saved to a user's private favorites list.
 * Values match firestore.rules enum allowlist strictly.
 */
enum class SavedCalcType(val labelAr: String, val shortLabelAr: String) {
    OHM_LAW("قانون أوم", "أوم"),
    RESISTOR("ألوان المقاومات", "مقاومة"),
    POWER("القدرة والوحدات", "قدرة");

    companion object {
        fun fromRaw(raw: String?): SavedCalcType {
            return entries.firstOrNull { it.name == raw } ?: OHM_LAW
        }
    }
}

/**
 * Private user-scoped saved electrical calculation stored at:
 * /users/{userId}/saved_calculations/{calcId}
 */
@Keep
@IgnoreExtraProperties
data class SavedCalculation(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val type: String = SavedCalcType.OHM_LAW.name,
    val title: String = "",
    val primaryValue: String = "",
    val summary: String = "",
    val note: String = "",
    val detailsText: String = "",
    val createdAt: Date? = null,
    val updatedAt: Date? = null
) {
    val calcType: SavedCalcType
        get() = SavedCalcType.fromRaw(type)

    fun toClipboardText(): String = buildString {
        appendLine(title.ifBlank { calcType.labelAr })
        if (primaryValue.isNotBlank()) appendLine(primaryValue)
        if (summary.isNotBlank()) appendLine(summary)
        if (detailsText.isNotBlank()) appendLine(detailsText)
        if (note.isNotBlank()) appendLine("ملاحظة: $note")
    }.trim()
}

/**
 * Payload emitted by calculators when the user taps Save to Favorites.
 */
data class SavedCalculationInput(
    val type: SavedCalcType,
    val title: String,
    val primaryValue: String,
    val summary: String,
    val detailsText: String = "",
    val note: String = ""
)
