package com.example

import com.example.ai.AiExecutionStage
import com.example.ai.GeminiModelConfig
import com.example.ai.GeminiRetryHelper
import com.example.data.BackupSettingsSnapshot
import com.example.data.CalendarActivityType
import com.example.data.CalendarCategory
import com.example.data.CalendarSeasonFilter
import com.example.data.CareActionType
import com.example.data.CareLogEntity
import com.example.data.ClimateSettings
import com.example.data.DiagnosisHistoryEntity
import com.example.data.EgyptPlantingCalendar
import com.example.data.IdentificationHistoryEntity
import com.example.data.NabatatiBackupManager
import com.example.data.PlantEntity
import com.example.data.PlantRepository.Companion.toPlantItem
import com.example.data.PlantTipsCatalog
import com.example.data.Season
import com.example.data.SeasonSelectionMode
import com.example.data.WeatherCondition
import com.example.data.WeatherSeasonAdvisor
import com.example.i18n.AppColorPalette
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.AppThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    fun `ai config defines light model first then single fallback with 25s timeout`() {
        assertEquals(
            listOf("gemini-3.5-flash-lite", "gemini-3.8-flash"),
            GeminiModelConfig.MODEL_FALLBACK_ORDER
        )
        assertEquals(25_000L, GeminiModelConfig.PER_MODEL_TIMEOUT_MS)
        assertEquals(1024, GeminiModelConfig.MAX_IMAGE_DIMENSION_PX)
    }

    @Test
    fun `single fallback tries light model once then stronger model once with zero same-model retries`() = runTest {
        val calledModels = mutableListOf<String>()
        val stages = mutableListOf<AiExecutionStage>()

        val result = GeminiRetryHelper.executeWithSingleFallback(
            onStageChange = { stage, _ -> stages.add(stage) }
        ) { modelName ->
            calledModels.add(modelName)
            if (modelName == "gemini-3.5-flash-lite") {
                throw IllegalStateException("503 Service Unavailable")
            }
            "fallback-success"
        }

        assertEquals("fallback-success", result)
        assertEquals(listOf("gemini-3.5-flash-lite", "gemini-3.8-flash"), calledModels)
        assertEquals(
            listOf(AiExecutionStage.TRYING_LIGHT_MODEL, AiExecutionStage.FALLBACK_STRONGER_MODEL),
            stages
        )
    }

    @Test
    fun `single fallback triggers on timeout exceeding perModelTimeoutMs`() = runTest {
        val calledModels = mutableListOf<String>()

        val result = GeminiRetryHelper.executeWithSingleFallback(
            perModelTimeoutMs = 40L
        ) { modelName ->
            calledModels.add(modelName)
            if (modelName == "gemini-3.5-flash-lite") {
                delay(200L)
            }
            "recovered-on-second"
        }

        assertEquals("recovered-on-second", result)
        assertEquals(listOf("gemini-3.5-flash-lite", "gemini-3.8-flash"), calledModels)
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
    fun `multi language strings cover all 3 requested languages and 6 theme palettes`() {
        assertEquals(3, AppLanguage.entries.size)
        assertEquals(6, AppColorPalette.entries.size)
        assertEquals(6, AppColorPalette.entries.map { it.previewHex }.distinct().size)

        val egy = AppStrings.forLanguage(AppLanguage.EGYPTIAN_ARABIC)
        val std = AppStrings.forLanguage(AppLanguage.STANDARD_ARABIC)
        val eng = AppStrings.forLanguage(AppLanguage.ENGLISH)

        assertTrue(AppLanguage.EGYPTIAN_ARABIC.isRtl)
        assertTrue(AppLanguage.STANDARD_ARABIC.isRtl)
        assertFalse(AppLanguage.ENGLISH.isRtl)

        assertEquals("نباتاتي", egy.appName)
        assertEquals("نباتاتي", std.appName)
        assertEquals("Nabatati", eng.appName)
        assertEquals("Plants", eng.navMyPlants)
        assertEquals("Library", eng.navLibrary)
        assertEquals("Problems", eng.navProblems)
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

    @Test
    fun `backup json serialization validates and preserves plants photos logs and settings`() {
        val sampleJson = NabatatiBackupManager.serializeBackupJson(
            createdAtMillis = 1_700_000_000_000L,
            settings = BackupSettingsSnapshot(
                language = AppLanguage.STANDARD_ARABIC,
                themeMode = AppThemeMode.DARK,
                colorPalette = AppColorPalette.ROYAL_PURPLE,
                dynamicPlantTheme = true,
                dailyReminderEnabled = true,
                weeklyCalendarReminderEnabled = false,
                climateSettings = ClimateSettings(
                    seasonMode = SeasonSelectionMode.WINTER,
                    weatherCondition = WeatherCondition.COLD_RAINY,
                    autoAdjustSchedule = true
                )
            ),
            plantsWithPhotos = listOf(
                PlantEntity(
                    id = 42L,
                    name = "نعناع بلدي",
                    wateringIntervalDays = 2,
                    fertilizingIntervalDays = 21,
                    lastWateredEpochDay = 20000L,
                    lastFertilizedEpochDay = 20000L
                ) to "ZmFrZS1iYXNlNjQtcGhvdG8="
            ),
            careLogs = listOf(
                CareLogEntity(
                    id = 1L,
                    plantId = 42L,
                    actionType = CareActionType.WATER.name,
                    timestampMillis = 1_700_000_000_000L
                )
            ),
            diagnosesWithPhotos = listOf(
                DiagnosisHistoryEntity(
                    id = 1L,
                    photoPath = null,
                    diseaseName = "اصفرار الأوراق",
                    severityLevel = "خفيف",
                    probableCause = "ري زائد",
                    treatmentStepsText = "تقليل الري",
                    preventionTip = "تحقق من التربة",
                    timestampMillis = 1_700_000_000_000L
                ) to null
            ),
            identificationsWithPhotos = listOf(
                IdentificationHistoryEntity(
                    id = 1L,
                    photoPath = null,
                    arabicName = "ريحان",
                    englishName = "Ocimum basilicum",
                    wateringMethod = "رطوبة معتدلة",
                    wateringIntervalDays = 2,
                    sunExposure = "شمس 6 ساعات",
                    soilType = "طينية خفيفة",
                    fertilizingInfo = "كل 21 يوم",
                    fertilizingIntervalDays = 21,
                    temperatureRange = "20-32",
                    seasonalAdvice = "يزدهر صيفاً",
                    tipsText = "قص القمم",
                    timestampMillis = 1_700_000_000_000L
                ) to "aWRlbnQtbWluaQ=="
            )
        )

        val parsed = NabatatiBackupManager.parseAndValidateBackupJson(sampleJson)
        assertTrue(parsed.isSuccess)
        val summary = parsed.getOrThrow()
        assertEquals(1, summary.plantCount)
        assertEquals(2, summary.photoCount)
        assertEquals(1, summary.careLogCount)
        assertEquals(2, summary.historyCount)
        assertEquals(AppColorPalette.ROYAL_PURPLE, summary.parsedData.settings?.colorPalette)
        assertEquals(AppThemeMode.DARK, summary.parsedData.settings?.themeMode)
        assertEquals(AppLanguage.STANDARD_ARABIC, summary.parsedData.settings?.language)
        assertTrue(summary.parsedData.settings?.dynamicPlantTheme == true)

        val invalid = NabatatiBackupManager.parseAndValidateBackupJson("""{"app":"OtherApp","version":1}""")
        assertTrue(invalid.isFailure)
    }

    @Test
    fun `monthly backup reminder appears only after 30 days and respects dismissal`() {
        val dayMs = 24L * 60L * 60L * 1000L
        val launchTime = 1_000_000_000L

        // Empty garden -> never show
        assertFalse(
            NabatatiBackupManager.shouldShowMonthlyBackupReminder(
                plantCount = 0,
                firstLaunchMillis = launchTime,
                lastBackupMillis = 0L,
                dismissedAtMillis = 0L,
                nowMillis = launchTime + 40 * dayMs
            )
        )

        // 15 days after launch -> do not show yet
        assertFalse(
            NabatatiBackupManager.shouldShowMonthlyBackupReminder(
                plantCount = 2,
                firstLaunchMillis = launchTime,
                lastBackupMillis = 0L,
                dismissedAtMillis = 0L,
                nowMillis = launchTime + 15 * dayMs
            )
        )

        // 32 days after launch with no backup -> show!
        assertTrue(
            NabatatiBackupManager.shouldShowMonthlyBackupReminder(
                plantCount = 2,
                firstLaunchMillis = launchTime,
                lastBackupMillis = 0L,
                dismissedAtMillis = 0L,
                nowMillis = launchTime + 32 * dayMs
            )
        )

        // Dismissed 2 days ago -> suppress
        assertFalse(
            NabatatiBackupManager.shouldShowMonthlyBackupReminder(
                plantCount = 2,
                firstLaunchMillis = launchTime,
                lastBackupMillis = 0L,
                dismissedAtMillis = launchTime + 30 * dayMs,
                nowMillis = launchTime + 32 * dayMs
            )
        )
    }

    private fun resolveAssetFile(fileName: String): java.io.File {
        val candidates = listOf(
            java.io.File("src/main/assets/$fileName"),
            java.io.File("app/src/main/assets/$fileName")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate asset file $fileName from ${java.io.File(".").absolutePath}")
    }

    @Test
    fun `offline 150-plant library JSON assets parse cleanly across all 6 categories and 3 languages`() {
        val plants = com.example.data.PlantLibraryRepository.ASSET_FILES.flatMap { asset ->
            val raw = resolveAssetFile(asset).readText(Charsets.UTF_8)
            com.example.data.PlantLibraryRepository.parsePlantsFromJson(raw)
        }

        assertEquals(150, plants.size)
        val byCat = plants.groupingBy { it.category }.eachCount()
        assertEquals(40, byCat[com.example.data.PlantLibraryCategory.ORNAMENTAL])
        assertEquals(15, byCat[com.example.data.PlantLibraryCategory.ROSES])
        assertEquals(30, byCat[com.example.data.PlantLibraryCategory.VEGETABLES])
        assertEquals(25, byCat[com.example.data.PlantLibraryCategory.HERBS])
        assertEquals(20, byCat[com.example.data.PlantLibraryCategory.FRUITS])
        assertEquals(20, byCat[com.example.data.PlantLibraryCategory.SUCCULENTS])

        assertEquals(150, plants.map { it.id }.distinct().size)
        plants.forEach { plant ->
            assertTrue("Missing arEg for ${plant.id}", plant.name.arEg.isNotBlank())
            assertTrue("Missing arStd for ${plant.id}", plant.name.arStd.isNotBlank())
            assertTrue("Missing en for ${plant.id}", plant.name.en.isNotBlank())
            assertTrue("Missing sci for ${plant.id}", plant.scientificName.isNotBlank())
            assertTrue("Invalid wateringDays for ${plant.id}", plant.wateringDays.summer >= 1)
            assertEquals(
                "Unexpected imageAsset for ${plant.id}",
                "${plant.id}.webp",
                plant.imageAsset
            )
        }

        val fallbackParsed = com.example.data.PlantLibraryRepository.parsePlantsFromJson(
            """[{"id":"p_missing","icon":"🌿","name":{"arEg":"نبتة","arStd":"نبتة","en":"Plant"}},{"id":"p_null","imageAsset":null,"icon":"🌵","name":{"arEg":"صبار","arStd":"صبار","en":"Cactus"}}]"""
        )
        assertEquals(2, fallbackParsed.size)
        assertNull(fallbackParsed[0].imageAsset)
        assertNull(fallbackParsed[1].imageAsset)

        val mintMatch = com.example.data.PlantLibraryRepository.findBestMatchSync(
            all = plants,
            arabicName = "نعناع بلدي",
            scientificName = "Mentha spicata"
        )
        assertNotNull(mintMatch)
        val pothosMatch = com.example.data.PlantLibraryRepository.findBestMatchSync(
            all = plants,
            arabicName = "بوتس",
            englishName = "Golden Pothos"
        )
        assertNotNull(pothosMatch)
    }

    @Test
    fun `offline problems guide JSON assets contain 40+ problems, support arabic keyword search, and 5-question wizard`() {
        val problems = com.example.data.PlantProblemsRepository.ASSET_FILES.flatMap { asset ->
            val raw = resolveAssetFile(asset).readText(Charsets.UTF_8)
            com.example.data.PlantProblemsRepository.parseProblemsFromJson(raw)
        }

        assertTrue("Expected >= 40 problems, found ${problems.size}", problems.size >= 40)
        assertEquals(problems.size, problems.map { it.id }.distinct().size)
        com.example.data.ProblemCategory.entries.forEach { cat ->
            assertTrue("Missing category $cat", problems.any { it.category == cat })
        }

        problems.forEach { entry ->
            assertTrue("Missing title arEg for ${entry.id}", entry.title.arEg.isNotBlank())
            assertTrue("Missing title arStd for ${entry.id}", entry.title.arStd.isNotBlank())
            assertTrue("Missing title en for ${entry.id}", entry.title.en.isNotBlank())
            assertTrue("Missing probableCauses for ${entry.id}", entry.probableCauses.isNotEmpty())
            assertTrue("Missing verificationChecks for ${entry.id}", entry.verificationChecks.isNotEmpty())
            assertTrue("Missing treatmentSteps for ${entry.id}", entry.treatmentSteps.isNotEmpty())
        }

        val normQuery = PlantTipsCatalog.normalizeArabic("بيصفر")
        val yellowingMatches = problems.filter { p ->
            (listOf(p.title.arEg, p.summary.arEg) + p.keywords).any {
                PlantTipsCatalog.normalizeArabic(it).contains(normQuery)
            }
        }
        assertTrue("Expected matches for بيصفر", yellowingMatches.isNotEmpty())

        assertEquals(5, com.example.data.OfflineDiagnosisWizardCatalog.questions.size)
        val wizardMatches = com.example.data.OfflineDiagnosisWizardCatalog.diagnose(
            problems = problems,
            selectedSignals = setOf("part_lower", "sym_yellow", "soil_soggy", "sun_shaded", "env_cold")
        )
        assertTrue(wizardMatches.isNotEmpty())
        assertTrue(wizardMatches.first().matchScore > 0)
    }

    @Test
    fun `image compression config enforces 1024px 80 quality and under 500KB ladder`() {
        assertEquals(1024, GeminiModelConfig.MAX_IMAGE_DIMENSION_PX)
        assertEquals(80, GeminiModelConfig.JPEG_QUALITY)
        assertEquals(500 * 1024, GeminiModelConfig.MAX_UPLOAD_IMAGE_BYTES)
        assertEquals(256, GeminiModelConfig.THUMBNAIL_MAX_DIMENSION_PX)

        val ladder = GeminiRetryHelper.compressionLadder()
        assertEquals(1024 to 80, ladder.first())
        assertTrue(ladder.all { (dim, q) -> dim <= 1024 && q in 1..80 })
        assertTrue(ladder.last().first < 1024)
    }

    @Test
    fun `offline problems guide covers stems aphids mites mealybugs fungi sunburn overwatering underwatering and matches diagnosis`() {
        val problems = com.example.data.PlantProblemsRepository.ASSET_FILES.flatMap { asset ->
            val raw = resolveAssetFile(asset).readText(Charsets.UTF_8)
            com.example.data.PlantProblemsRepository.parseProblemsFromJson(raw)
        }

        assertEquals(49, problems.size)
        assertTrue(problems.any { it.category == com.example.data.ProblemCategory.STEMS })

        val expectedIds = listOf("pr01", "pr04", "pr07", "pr08", "pr09", "pr15", "pr23", "pr24", "pr26", "pr45", "pr48", "pr49")
        expectedIds.forEach { expectedId ->
            assertTrue("Missing problem $expectedId", problems.any { it.id == expectedId })
        }

        val rootRotMatch = com.example.data.PlantProblemsRepository.findBestMatchForDiagnosis(
            problems = problems,
            issueTitle = "عفن الجذور",
            probableCause = "ري زائد وسوء تصريف في الأصيص",
            treatmentSteps = listOf("فحص الجذور السوداء الطرية", "قص الجذور المتعفنة")
        )
        assertEquals("pr15", rootRotMatch?.id)

        val spiderMitesMatch = com.example.data.PlantProblemsRepository.findBestMatchForDiagnosis(
            problems = problems,
            issueTitle = "إصابة بالعنكبوت الأحمر",
            probableCause = "جفاف الهواء وظهور خيوط عنكبوت دقيقة أسفل الورق",
            treatmentSteps = listOf("غسل الأوراق ورش مبيد أكاروسي")
        )
        assertEquals("pr26", spiderMitesMatch?.id)

        val mealybugsMatch = com.example.data.PlantProblemsRepository.findBestMatchForDiagnosis(
            problems = problems,
            issueTitle = "بق دقيقي",
            probableCause = "تجمعات قطنية بيضاء عند تفرع الساق",
            treatmentSteps = listOf("مسح القطن بالكحول")
        )
        assertEquals("pr24", mealybugsMatch?.id)

        val overwaterMatch = com.example.data.PlantProblemsRepository.findBestMatchForDiagnosis(
            problems = problems,
            issueTitle = "ري زائد",
            probableCause = "التربة غرقانة ومبلولة باستمرار",
            treatmentSteps = listOf("أوقف الري")
        )
        assertEquals("pr48", overwaterMatch?.id)
    }

    @Test
    fun `backup json marks photoIncluded explicitly and rejects corrupt or missing plants array`() {
        val sampleJson = NabatatiBackupManager.serializeBackupJson(
            createdAtMillis = 1_700_000_000_000L,
            settings = BackupSettingsSnapshot(
                language = AppLanguage.EGYPTIAN_ARABIC,
                themeMode = AppThemeMode.LIGHT,
                colorPalette = AppColorPalette.NATURE_GREEN,
                dynamicPlantTheme = false,
                dailyReminderEnabled = true,
                weeklyCalendarReminderEnabled = true,
                climateSettings = ClimateSettings()
            ),
            plantsWithPhotos = listOf(
                PlantEntity(
                    id = 1L,
                    name = "نعناع",
                    wateringIntervalDays = 2,
                    fertilizingIntervalDays = 21,
                    lastWateredEpochDay = 20000L,
                    lastFertilizedEpochDay = 20000L
                ) to "abc123",
                PlantEntity(
                    id = 2L,
                    name = "بوتس",
                    wateringIntervalDays = 5,
                    fertilizingIntervalDays = 14,
                    lastWateredEpochDay = 20000L,
                    lastFertilizedEpochDay = 20000L
                ) to null
            ),
            careLogs = emptyList(),
            diagnosesWithPhotos = emptyList(),
            identificationsWithPhotos = emptyList()
        )

        assertTrue(sampleJson.contains("\"photoIncluded\": true"))
        assertTrue(sampleJson.contains("\"photoIncluded\": false"))
        assertTrue(sampleJson.contains("embedded_base64"))
        assertTrue(sampleJson.contains("no_photo_attached"))

        val parsed = NabatatiBackupManager.parseAndValidateBackupJson(sampleJson).getOrThrow()
        assertEquals(2, parsed.plantCount)
        assertEquals(1, parsed.plantsWithPhotoCount)
        assertEquals(1, parsed.plantsWithoutPhotoCount)

        val missingPlants = NabatatiBackupManager.parseAndValidateBackupJson("""{"app":"Nabatati","version":1}""")
        assertTrue(missingPlants.isFailure)

        val corruptJson = NabatatiBackupManager.parseAndValidateBackupJson("{not-valid-json")
        assertTrue(corruptJson.isFailure)
    }

    @Test
    fun `updated arabic labels match prompt specifications`() {
        val egy = AppStrings.forLanguage(AppLanguage.EGYPTIAN_ARABIC)
        assertEquals("دليل المشاكل", egy.problemsTitle)
        assertEquals("شوف الدليل", egy.diagnoseViewGuideButton)
        assertEquals("تصدير البيانات", egy.backupSaveButton)
        assertEquals("استيراد البيانات", egy.backupRestoreButton)
        assertEquals("ساق", egy.problemsCatStems)
        assertEquals("الأعراض", egy.problemsSymptomsLabel)
    }

    @Test
    fun `runtime library image asset map matches plant IDs by prefix and handles missing files safely`() {
        val assetFiles = arrayOf(
            "library_fruits.json",
            "p001_pothos.webp",
            "p086.webp",
            "p010.webp",
            "p002.webp"
        )
        val map = com.example.data.PlantLibraryRepository.buildPlantImageAssetMap(
            plantIds = listOf("p001", "p001_pothos", "p002_monstera", "p086", "p099", "p01"),
            assetFileNames = assetFiles
        )

        assertEquals("p001_pothos.webp", map["p001"])
        assertEquals("p001_pothos.webp", map["p001_pothos"])
        assertEquals("p002.webp", map["p002_monstera"])
        assertEquals("p086.webp", map["p086"])
        assertNull(map["p099"])
        assertNull(map["p01"])
    }
}
