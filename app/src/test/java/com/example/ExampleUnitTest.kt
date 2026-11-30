package com.example

import com.example.data.ClimateSettings
import com.example.data.EgyptPlantingCalendar
import com.example.data.PlantEntity
import com.example.data.PlantRepository.Companion.toPlantItem
import com.example.data.PlantTipsCatalog
import com.example.data.Season
import com.example.data.SeasonSelectionMode
import com.example.data.WeatherCondition
import com.example.data.WeatherSeasonAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `watering countdown detects overdue and due today correctly`() {
        val plant = PlantEntity(
            id = 1L,
            name = "ريحان",
            wateringIntervalDays = 3,
            fertilizingIntervalDays = 14,
            lastWateredEpochDay = 100L,
            lastFertilizedEpochDay = 100L
        )
        val mildClimate = ClimateSettings(
            seasonMode = SeasonSelectionMode.SPRING,
            weatherCondition = WeatherCondition.MILD,
            autoAdjustSchedule = true
        )

        val fresh = plant.toPlantItem(todayEpochDay = 100L, climate = mildClimate)
        assertEquals(3, fresh.daysUntilWatering)
        assertFalse(fresh.isWaterOverdue)

        val dueToday = plant.toPlantItem(todayEpochDay = 103L, climate = mildClimate)
        assertEquals(0, dueToday.daysUntilWatering)
        assertTrue(dueToday.isWaterDueToday)
        assertFalse(dueToday.isWaterOverdue)

        val overdue = plant.toPlantItem(todayEpochDay = 105L, climate = mildClimate)
        assertEquals(-2, overdue.daysUntilWatering)
        assertTrue(overdue.isWaterOverdue)
    }

    @Test
    fun `mint and pothos catalog defaults match expected schedules and adjust for winter and summer`() {
        val tips = PlantTipsCatalog.defaultTips
        val mint = PlantTipsCatalog.findBestMatch("نعناع بلدي", tips)
        assertNotNull(mint)
        assertEquals(2, mint!!.suggestedWateringDays)
        assertEquals(21, mint.suggestedFertilizingDays)

        val pothos = PlantTipsCatalog.findBestMatch("بوتس", tips)
        assertNotNull(pothos)
        assertEquals(5, pothos!!.suggestedWateringDays)

        // Mild spring keeps exact defaults
        assertEquals(5, WeatherSeasonAdvisor.adjustedWateringDays(5, Season.SPRING, WeatherCondition.MILD))
        // Hot summer shortens watering interval
        assertEquals(3, WeatherSeasonAdvisor.adjustedWateringDays(5, Season.SUMMER, WeatherCondition.HOT_DRY))
        // Cold winter lengthens watering interval
        assertEquals(7, WeatherSeasonAdvisor.adjustedWateringDays(5, Season.WINTER, WeatherCondition.MILD))
    }

    @Test
    fun `egypt planting calendar filters suitable plants per month and category`() {
        val novNames = EgyptPlantingCalendar.plantsForMonth(11).map { it.name }
        assertTrue(novNames.contains("جرجير"))
        assertTrue(novNames.contains("نعناع"))
        assertTrue(novNames.contains("بقدونس"))
        assertTrue(novNames.contains("بوتس"))

        val juneNames = EgyptPlantingCalendar.plantsForMonth(6).map { it.name }
        assertTrue(juneNames.contains("ريحان"))
        assertTrue(juneNames.contains("ملوخية"))
        assertFalse(juneNames.contains("سبانخ"))

        val novHerbs = EgyptPlantingCalendar.plantsForMonth(11, "أعشاب وعطريات").map { it.name }
        assertTrue(novHerbs.contains("نعناع"))
        assertFalse(novHerbs.contains("جرجير"))
        assertEquals(12, EgyptPlantingCalendar.monthNames.size)
    }
}
