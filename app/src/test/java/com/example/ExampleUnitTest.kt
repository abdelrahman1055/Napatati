package com.example

import com.example.ai.AiExecutionStage
import com.example.ai.FALLBACK_GEMINI_MODEL
import com.example.ai.GeminiRetryHelper
import com.example.ai.PRIMARY_GEMINI_MODEL
import com.example.data.CalendarActivityType
import com.example.data.CalendarCategory
import com.example.data.CalendarSeasonFilter
import com.example.data.ClimateSettings
import com.example.data.EgyptPlantingCalendar
import com.example.data.PlantEntity
import com.example.data.PlantRepository.Companion.toPlantItem
import com.example.data.PlantTipsCatalog
import com.example.data.Season
import com.example.data.SeasonSelectionMode
import com.example.data.WeatherCondition
import com.example.data.WeatherSeasonAdvisor
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import kotlinx.coroutines.test.runTest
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

        assertEquals(5, WeatherSeasonAdvisor.adjustedWateringDays(5, Season.SPRING, WeatherCondition.MILD))
        assertEquals(3, WeatherSeasonAdvisor.adjustedWateringDays(5, Season.SUMMER, WeatherCondition.HOT_DRY))
        assertEquals(7, WeatherSeasonAdvisor.adjustedWateringDays(5, Season.WINTER, WeatherCondition.MILD))
    }

    @Test
    fun `egypt planting calendar filters suitable plants per month category season and activity`() {
        val novNames = EgyptPlantingCalendar.plantsForMonth(11).map { it.name }
        assertTrue(novNames.contains("جرجير"))
        assertTrue(novNames.contains("نعناع"))
        assertTrue(novNames.contains("بقدونس"))
        assertTrue(novNames.contains("بوتس"))

        val juneNames = EgyptPlantingCalendar.plantsForMonth(6).map { it.name }
        assertTrue(juneNames.contains("ريحان"))
        assertTrue(juneNames.contains("ملوخية"))
        assertFalse(juneNames.contains("سبانخ"))

        val novHerbs = EgyptPlantingCalendar.filterEntries(
            month = 11,
            category = CalendarCategory.HERBS,
            season = CalendarSeasonFilter.AUTUMN,
            activity = CalendarActivityType.PLANT
        ).map { it.name }
        assertTrue(novHerbs.contains("نعناع"))
        assertFalse(novHerbs.contains("جرجير"))

        val winterFruitsPrune = EgyptPlantingCalendar.filterEntries(
            month = 2,
            category = CalendarCategory.FRUITS,
            season = CalendarSeasonFilter.WINTER,
            activity = CalendarActivityType.PRUNE
        ).map { it.name }
        assertTrue(winterFruitsPrune.isNotEmpty())
        assertEquals(12, EgyptPlantingCalendar.monthNames.size)
    }

    @Test
    fun `high demand 503 retries 3 times with 2s 4s 8s delays then falls back to lighter model`() = runTest {
        val recordedDelays = mutableListOf<Long>()
        val calledModels = mutableListOf<String>()
        val stages = mutableListOf<AiExecutionStage>()

        val result = GeminiRetryHelper.executeWithRetryAndFallback(
            delayFn = { recordedDelays.add(it) },
            onStageChange = { stage, _ -> stages.add(stage) }
        ) { modelName ->
            calledModels.add(modelName)
            if (modelName == PRIMARY_GEMINI_MODEL) {
                throw IllegalStateException("503 This model is currently experiencing high demand.")
            }
            "fallback-success"
        }

        assertEquals("fallback-success", result)
        assertEquals(listOf(2_000L, 4_000L, 8_000L), recordedDelays)
        assertEquals(
            listOf(
                PRIMARY_GEMINI_MODEL,
                PRIMARY_GEMINI_MODEL,
                PRIMARY_GEMINI_MODEL,
                PRIMARY_GEMINI_MODEL,
                FALLBACK_GEMINI_MODEL
            ),
            calledModels
        )
        assertEquals(AiExecutionStage.FALLBACK_LIGHTER_MODEL, stages.last())
    }

    @Test
    fun `high demand retry succeeds before fallback when primary recovers on second retry`() = runTest {
        val recordedDelays = mutableListOf<Long>()
        val calledModels = mutableListOf<String>()

        val result = GeminiRetryHelper.executeWithRetryAndFallback(
            delayFn = { recordedDelays.add(it) }
        ) { modelName ->
            calledModels.add(modelName)
            if (calledModels.size < 3) {
                throw IllegalStateException("HTTP 503 Service Unavailable")
            }
            "recovered-on-primary"
        }

        assertEquals("recovered-on-primary", result)
        assertEquals(listOf(2_000L, 4_000L), recordedDelays)
        assertEquals(listOf(PRIMARY_GEMINI_MODEL, PRIMARY_GEMINI_MODEL, PRIMARY_GEMINI_MODEL), calledModels)
    }

    @Test
    fun `image scaling respects max 1024px constraint`() {
        val (w1, h1) = GeminiRetryHelper.calculateScaledDimensions(4000, 3000, 1024)
        assertEquals(1024, w1)
        assertEquals(768, h1)

        val (w2, h2) = GeminiRetryHelper.calculateScaledDimensions(800, 600, 1024)
        assertEquals(800, w2)
        assertEquals(600, h2)
    }

    @Test
    fun `multi language strings cover all 4 languages and correct rtl directions`() {
        val egy = AppStrings.forLanguage(AppLanguage.EGYPTIAN_ARABIC)
        val std = AppStrings.forLanguage(AppLanguage.STANDARD_ARABIC)
        val eng = AppStrings.forLanguage(AppLanguage.ENGLISH)
        val fr = AppStrings.forLanguage(AppLanguage.FRENCH)

        assertTrue(AppLanguage.EGYPTIAN_ARABIC.isRtl)
        assertTrue(AppLanguage.STANDARD_ARABIC.isRtl)
        assertFalse(AppLanguage.ENGLISH.isRtl)
        assertFalse(AppLanguage.FRENCH.isRtl)

        assertEquals("نباتاتي", egy.appName)
        assertEquals("نباتاتي", std.appName)
        assertEquals("Nabatati", eng.appName)
        assertEquals("Nabatati", fr.appName)
        assertEquals("Plants", eng.navMyPlants)
        assertEquals("Plantes", fr.navMyPlants)
        assertTrue(egy.developerNameLine.contains("Abdelrahman Samy"))
        assertEquals("abdelrahman1055@gmail.com", egy.developerEmail)
    }

    @Test
    fun `ai error messages are strictly arabic with zero english text in arabic locales`() {
        val latinRegex = Regex("[A-Za-z]")
        val errors = listOf(
            IllegalStateException("503 This model is currently experiencing high demand."),
            java.net.UnknownHostException("Unable to resolve host generativelanguage.googleapis.com"),
            RuntimeException("HTTP 429 Too Many Requests"),
            com.example.ai.UnreadableImageException(),
            com.example.ai.EmptyAiResponseException(),
            com.example.ai.MissingApiKeyException(),
            RuntimeException("Unexpected internal error occurred")
        )

        listOf(AppLanguage.EGYPTIAN_ARABIC, AppLanguage.STANDARD_ARABIC).forEach { lang ->
            val strings = AppStrings.forLanguage(lang)
            errors.forEach { err ->
                val arabicMessage = GeminiRetryHelper.toLocalizedErrorMessage(strings, err)
                assertTrue("Message should not be blank", arabicMessage.isNotBlank())
                assertFalse(
                    "Error message contained English text ($lang): $arabicMessage",
                    latinRegex.containsMatchIn(arabicMessage)
                )
            }
        }
    }
}
