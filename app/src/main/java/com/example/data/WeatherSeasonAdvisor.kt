package com.example.data

import java.util.Calendar
import kotlin.math.roundToInt

enum class Season(val arabicName: String) {
    SPRING("الربيع"),
    SUMMER("الصيف"),
    AUTUMN("الخريف"),
    WINTER("الشتاء")
}

enum class SeasonSelectionMode(val arabicName: String) {
    AUTO("تلقائي حسب التاريخ"),
    SPRING("الربيع"),
    SUMMER("الصيف"),
    AUTUMN("الخريف"),
    WINTER("الشتاء")
}

enum class WeatherCondition(val arabicName: String) {
    MILD("معتدل"),
    HOT_DRY("حار وجاف"),
    COLD_RAINY("بارد أو ممطر"),
    HUMID("رطب")
}

data class ClimateSettings(
    val seasonMode: SeasonSelectionMode = SeasonSelectionMode.AUTO,
    val weatherCondition: WeatherCondition = WeatherCondition.MILD,
    val autoAdjustSchedule: Boolean = true
) {
    val activeSeason: Season
        get() = when (seasonMode) {
            SeasonSelectionMode.AUTO -> WeatherSeasonAdvisor.detectCurrentSeason()
            SeasonSelectionMode.SPRING -> Season.SPRING
            SeasonSelectionMode.SUMMER -> Season.SUMMER
            SeasonSelectionMode.AUTUMN -> Season.AUTUMN
            SeasonSelectionMode.WINTER -> Season.WINTER
        }
}

object WeatherSeasonAdvisor {

    fun detectCurrentSeason(nowMillis: Long = System.currentTimeMillis()): Season {
        val month = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.MONTH)
        return when (month) {
            Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY -> Season.WINTER
            Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> Season.SPRING
            Calendar.JUNE, Calendar.JULY, Calendar.AUGUST -> Season.SUMMER
            else -> Season.AUTUMN
        }
    }

    fun adjustedWateringDays(
        baseDays: Int,
        season: Season,
        weather: WeatherCondition,
        autoAdjust: Boolean = true
    ): Int {
        val safeBase = baseDays.coerceAtLeast(1)
        if (!autoAdjust) return safeBase

        val seasonFactor = when (season) {
            Season.SPRING -> 1.0f
            Season.AUTUMN -> 1.0f
            Season.SUMMER -> 0.8f
            Season.WINTER -> 1.45f
        }
        val weatherFactor = when (weather) {
            WeatherCondition.MILD -> 1.0f
            WeatherCondition.HOT_DRY -> 0.75f
            WeatherCondition.HUMID -> 1.2f
            WeatherCondition.COLD_RAINY -> 1.4f
        }
        val combined = (seasonFactor * weatherFactor).coerceIn(0.6f, 2.0f)
        if (combined == 1.0f) return safeBase
        return (safeBase * combined).roundToInt().coerceAtLeast(1)
    }

    fun adjustedFertilizingDays(
        baseDays: Int,
        season: Season,
        autoAdjust: Boolean = true
    ): Int {
        val safeBase = baseDays.coerceAtLeast(1)
        if (!autoAdjust) return safeBase

        val factor = when (season) {
            Season.SPRING -> 1.0f
            Season.SUMMER -> 1.0f
            Season.AUTUMN -> 1.15f
            Season.WINTER -> 1.5f
        }
        if (factor == 1.0f) return safeBase
        return (safeBase * factor).roundToInt().coerceAtLeast(1)
    }

    fun isScheduleModified(season: Season, weather: WeatherCondition, autoAdjust: Boolean): Boolean {
        if (!autoAdjust) return false
        return season == Season.SUMMER || season == Season.WINTER || weather != WeatherCondition.MILD
    }

    fun getContextualTip(season: Season, weather: WeatherCondition): String {
        return when {
            weather == WeatherCondition.HOT_DRY || season == Season.SUMMER ->
                "في الأجواء الحارة تزداد حاجة النباتات للماء؛ يُفضّل السقي صباحاً باكراً أو مساءً."
            weather == WeatherCondition.COLD_RAINY || season == Season.WINTER ->
                "في الشتاء والجو البارد تتباطأ التبخر والنمو؛ تأكد من جفاف التربة قبل السقي لتجنب تعفن الجذور."
            weather == WeatherCondition.HUMID ->
                "الرطوبة العالية تقلل تبخر الماء؛ باعد قليلاً بين الريات ووفّر تهوية جيدة."
            else ->
                "الجو معتدل ومناسب لنمو معظم النباتات المنزلية بانتظام."
        }
    }
}
