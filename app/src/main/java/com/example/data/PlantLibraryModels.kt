package com.example.data

import com.example.i18n.AppLanguage
import org.json.JSONObject

enum class PlantLibraryCategory {
    ORNAMENTAL,
    VEGETABLES,
    HERBS,
    FRUITS,
    SUCCULENTS,
    ROSES
}

enum class SunRequirement {
    FULL_SUN,
    PARTIAL_SUN,
    INDIRECT_SHADE
}

data class LocalizedText(
    val arEg: String,
    val arStd: String,
    val en: String
) {
    fun get(language: AppLanguage): String = when (language) {
        AppLanguage.EGYPTIAN_ARABIC -> arEg.ifBlank { arStd }
        AppLanguage.STANDARD_ARABIC -> arStd.ifBlank { arEg }
        AppLanguage.ENGLISH -> en.ifBlank { arStd }
    }

    companion object {
        fun fromJson(obj: JSONObject?): LocalizedText {
            if (obj == null) return LocalizedText("", "", "")
            return LocalizedText(
                arEg = obj.optString("arEg", "").trim(),
                arStd = obj.optString("arStd", "").trim(),
                en = obj.optString("en", "").trim()
            )
        }
    }
}

data class SeasonalWateringDays(
    val spring: Int,
    val summer: Int,
    val autumn: Int,
    val winter: Int
) {
    fun forSeason(season: Season): Int = when (season) {
        Season.SPRING -> spring
        Season.SUMMER -> summer
        Season.AUTUMN -> autumn
        Season.WINTER -> winter
    }.coerceAtLeast(1)
}

data class LibraryPlant(
    val id: String,
    val category: PlantLibraryCategory,
    val icon: String,
    val name: LocalizedText,
    val scientificName: String,
    val keywords: List<String>,
    val wateringDays: SeasonalWateringDays,
    val wateringGuide: LocalizedText,
    val sunRequirement: SunRequirement,
    val sunGuide: LocalizedText,
    val soil: LocalizedText,
    val fertilizing: LocalizedText,
    val fertilizingDays: Int,
    val pruning: LocalizedText,
    val pruningDays: Int,
    val bestPlantingTime: LocalizedText,
    val pestsAndTreatment: LocalizedText,
    val quickTip: LocalizedText,
    val lowWater: Boolean,
    val dominantColorHex: Long,
    val imageAsset: String? = null
) {
    val needsDirectSun: Boolean
        get() = sunRequirement == SunRequirement.FULL_SUN
}
