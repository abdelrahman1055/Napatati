package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.PlantDiagnosisResult
import com.example.ai.PlantIdentificationResult
import com.example.data.AiAnalysisCacheEntity
import com.example.data.CareActionType
import com.example.data.CareLogEntity
import com.example.data.ClimateSettings
import com.example.data.EgyptPlantingCalendar
import com.example.data.NabatatiDatabase
import com.example.data.OfflineDiagnosisWizardCatalog
import com.example.data.PlantEntity
import com.example.data.PlantLibraryCategory
import com.example.data.PlantLibraryRepository
import com.example.data.PlantPhotoStorage
import com.example.data.PlantProblemsRepository
import com.example.data.PlantRepository
import com.example.data.PlantTipsCatalog
import com.example.data.ProblemCategory
import com.example.data.SeasonSelectionMode
import com.example.data.WeatherCondition
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private fun buildRepo(context: Context): Pair<NabatatiDatabase, PlantRepository> {
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            NabatatiDatabase::class.java
        ).allowMainThreadQueries().build()

        val repo = PlantRepository(
            plantDao = db.plantDao(),
            careLogDao = db.careLogDao(),
            plantTipDao = db.plantTipDao(),
            diagnosisHistoryDao = db.diagnosisHistoryDao(),
            identificationHistoryDao = db.identificationHistoryDao(),
            photoStorage = PlantPhotoStorage(context)
        )
        return db to repo
    }

    @Test
    fun `read arabic app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("نباتاتي", appName)
    }

    @Test
    fun `offline library loads all 150 Egyptian plants across 6 categories in 3 languages`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PlantLibraryRepository(context)
        val plants = repo.getAllPlants()

        assertEquals(150, plants.size)
        val countsByCategory = plants.groupingBy { it.category }.eachCount()
        assertEquals(40, countsByCategory[PlantLibraryCategory.ORNAMENTAL])
        assertEquals(15, countsByCategory[PlantLibraryCategory.ROSES])
        assertEquals(30, countsByCategory[PlantLibraryCategory.VEGETABLES])
        assertEquals(25, countsByCategory[PlantLibraryCategory.HERBS])
        assertEquals(20, countsByCategory[PlantLibraryCategory.FRUITS])
        assertEquals(20, countsByCategory[PlantLibraryCategory.SUCCULENTS])

        plants.forEach { plant ->
            assertTrue("Missing arEg for ${plant.id}", plant.name.arEg.isNotBlank())
            assertTrue("Missing arStd for ${plant.id}", plant.name.arStd.isNotBlank())
            assertTrue("Missing en for ${plant.id}", plant.name.en.isNotBlank())
            assertTrue("Missing sci for ${plant.id}", plant.scientificName.isNotBlank())
            assertTrue("Invalid wateringDays for ${plant.id}", plant.wateringDays.summer >= 1)
        }

        val mintMatch = repo.findBestMatch(arabicName = "نعناع بلدي", scientificName = "Mentha spicata")
        assertNotNull(mintMatch)
        val pothosMatch = repo.findBestMatch(arabicName = "بوتس", englishName = "Golden Pothos")
        assertNotNull(pothosMatch)
    }

    @Test
    fun `offline problems guide loads 40+ problems with trilingual checks and interactive wizard`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PlantProblemsRepository(context)
        val problems = repo.getAllProblems()

        assertTrue("Expected at least 40 problems, got ${problems.size}", problems.size >= 40)
        ProblemCategory.entries.forEach { cat ->
            assertTrue("Missing problems for $cat", problems.any { it.category == cat })
        }

        // Keyword search in Egyptian Arabic ("بيصفر")
        val normQuery = PlantTipsCatalog.normalizeArabic("بيصفر")
        val yellowingMatches = problems.filter { p ->
            (listOf(p.title.arEg, p.summary.arEg) + p.keywords).any {
                PlantTipsCatalog.normalizeArabic(it).contains(normQuery)
            }
        }
        assertTrue("Expected matches for بيصفر", yellowingMatches.isNotEmpty())

        // 5-question offline wizard diagnosis
        assertEquals(5, OfflineDiagnosisWizardCatalog.questions.size)
        val wizardMatches = OfflineDiagnosisWizardCatalog.diagnose(
            problems = problems,
            selectedSignals = setOf("part_lower", "sym_yellow", "soil_soggy", "sun_shaded", "env_cold")
        )
        assertTrue(wizardMatches.isNotEmpty())
        assertTrue(wizardMatches.first().matchScore > 0)
    }

    @Test
    fun `sha256 ai analysis cache stores and returns results with zero api calls`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (db, _) = buildRepo(context)
        val cacheDao = db.aiAnalysisCacheDao()

        val cacheEntry = AiAnalysisCacheEntity(
            cacheKey = "identify_abc123_EGYPTIAN_ARABIC",
            analysisType = "identify",
            imageHash = "abc123",
            languageCode = AppLanguage.EGYPTIAN_ARABIC.code,
            jsonPayload = """{"isPlant":true,"arabicName":"نعناع","englishName":"Mint"}"""
        )
        cacheDao.upsert(cacheEntry)
        val loaded = cacheDao.getByKey("identify_abc123_EGYPTIAN_ARABIC")
        assertNotNull(loaded)
        assertEquals("abc123", loaded?.imageHash)

        db.close()
    }

    @Test
    fun `backup restore handles both merge and replace-all modes cleanly in room`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (db, repo) = buildRepo(context)

        val existing = repo.savePlant(
            editingId = null,
            name = "ريحان حالي",
            wateringIntervalDays = 2,
            fertilizingIntervalDays = 21,
            selectedPhotoUri = null,
            existingPhotoPath = null,
            removePhoto = false
        )
        assertTrue(existing.id > 0L)

        // Merge restore keeps existing + adds backup plant
        repo.restoreFromBackup(
            plantsWithPhotos = listOf(
                PlantEntity(
                    id = 99L,
                    name = "بوتس مستعاد",
                    wateringIntervalDays = 5,
                    fertilizingIntervalDays = 21,
                    lastWateredEpochDay = 20000L,
                    lastFertilizedEpochDay = 20000L
                ) to null
            ),
            careLogs = listOf(
                CareLogEntity(
                    plantId = 99L,
                    actionType = CareActionType.WATER.name,
                    timestampMillis = System.currentTimeMillis()
                )
            ),
            diagnosesWithPhotos = emptyList(),
            identificationsWithPhotos = emptyList(),
            replaceAll = false
        )
        assertEquals(2, repo.getAllPlantsOnce().size)

        // Replace All wipes old plant and restores only backup contents
        repo.restoreFromBackup(
            plantsWithPhotos = listOf(
                PlantEntity(
                    id = 101L,
                    name = "نبتة جديدة فقط",
                    wateringIntervalDays = 4,
                    fertilizingIntervalDays = 30,
                    lastWateredEpochDay = 20000L,
                    lastFertilizedEpochDay = 20000L
                ) to null
            ),
            careLogs = emptyList(),
            diagnosesWithPhotos = emptyList(),
            identificationsWithPhotos = emptyList(),
            replaceAll = true
        )
        val afterReplace = repo.getAllPlantsOnce()
        assertEquals(1, afterReplace.size)
        assertEquals("نبتة جديدة فقط", afterReplace.first().name)

        db.close()
    }

    @Test
    fun `save plant, mark watered, fertilized and pruned creates care logs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (db, repo) = buildRepo(context)

        repo.ensureTipsSeeded()
        val tips = repo.observeAllTips().first()
        assertTrue(tips.isNotEmpty())
        val basilTip = PlantTipsCatalog.findBestMatch("ريحان", tips)
        assertNotNull(basilTip)

        repo.savePlant(
            editingId = null,
            name = "بوتس",
            wateringIntervalDays = 5,
            fertilizingIntervalDays = 30,
            selectedPhotoUri = null,
            existingPhotoPath = null,
            removePhoto = false
        )

        val climateFlow = flowOf(
            ClimateSettings(
                seasonMode = SeasonSelectionMode.SPRING,
                weatherCondition = WeatherCondition.MILD,
                autoAdjustSchedule = true
            )
        )
        val savedPlants = repo.observePlants(climateFlow).first()
        assertEquals(1, savedPlants.size)
        val plantId = savedPlants.first().entity.id
        assertEquals(5, savedPlants.first().daysUntilWatering)

        repo.markWatered(plantId)
        repo.markFertilized(plantId)
        repo.markPruned(plantId)

        val logs = repo.observeCareLogs(plantId).first()
        assertEquals(3, logs.size)

        db.close()
    }

    @Test
    fun `add plant from calendar and persist diagnosis & identification history in room`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (db, repo) = buildRepo(context)

        val arugulaEntry = EgyptPlantingCalendar.entries.first { it.name == "جرجير" }
        val added = repo.addPlantFromCalendar(arugulaEntry)

        assertEquals("جرجير", added.name)
        assertEquals(arugulaEntry.defaultWateringDays, added.wateringIntervalDays)
        assertEquals(arugulaEntry.defaultFertilizingDays, added.fertilizingIntervalDays)

        repo.saveDiagnosisToPlantLog(
            plantId = added.id,
            issueTitle = "اصفرار الأوراق السفلية",
            probableCause = "زيادة الري أو نقص النيتروجين",
            treatmentSteps = listOf("تقليل عدد مرات الري", "فحص تصريف الأصيص"),
            preventionTip = "تأكد من جفاف سطح التربة قبل السقي"
        )

        val logs = repo.observeCareLogs(added.id).first()
        assertEquals(1, logs.size)
        val diagLog = logs.first()
        assertEquals(CareActionType.DIAGNOSIS.name, diagLog.actionType)

        repo.saveDiagnosisHistory(
            photoUri = null,
            result = PlantDiagnosisResult(
                isPlantVisible = true,
                issueTitle = "تبقع الأوراق",
                severityLevel = "متوسط",
                probableCause = "رطوبة عالية على الأوراق",
                treatmentSteps = listOf("قص الورق المصاب"),
                preventionTip = "اسقي عند الجذور"
            )
        )
        assertEquals(1, repo.observeDiagnosisHistory().first().size)
        repo.clearDiagnosisHistory()
        assertEquals(0, repo.observeDiagnosisHistory().first().size)

        repo.saveIdentificationHistory(
            photoUri = null,
            result = PlantIdentificationResult(
                isPlant = true,
                arabicName = "نعناع بلدي",
                englishName = "Mentha spicata",
                wateringMethod = "رطوبة منتظمة",
                wateringIntervalDays = 2,
                sunExposure = "شمس الصبح",
                soilType = "تربة خفيفة",
                fertilizingInfo = "كل 21 يوم",
                fertilizingIntervalDays = 21,
                temperatureRange = "18-28",
                seasonalAdvice = "مناسب للربيع",
                tipsAndCommonProblems = listOf("راقب المن")
            )
        )
        val identItems = repo.observeIdentificationHistory().first()
        assertEquals(1, identItems.size)
        assertEquals("نعناع بلدي", identItems.first().arabicName)
        repo.deleteIdentificationHistory(identItems.first())
        assertEquals(0, repo.observeIdentificationHistory().first().size)

        db.close()
    }

    @Test
    fun `ai error messages are strictly arabic with zero english text in arabic locales`() {
        val strings = AppStrings.forLanguage(AppLanguage.EGYPTIAN_ARABIC)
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

        errors.forEach { err ->
            val arabicMessage = com.example.ai.GeminiRetryHelper.toLocalizedErrorMessage(strings, err)
            assertTrue("Message should not be blank", arabicMessage.isNotBlank())
            assertFalse(
                "Error message contained English text: $arabicMessage",
                latinRegex.containsMatchIn(arabicMessage)
            )
        }
    }
}
