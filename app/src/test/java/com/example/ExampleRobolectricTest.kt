package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CareActionType
import com.example.data.ClimateSettings
import com.example.data.EgyptPlantingCalendar
import com.example.data.NabatatiDatabase
import com.example.data.PlantPhotoStorage
import com.example.data.PlantRepository
import com.example.data.PlantTipsCatalog
import com.example.data.SeasonSelectionMode
import com.example.data.WeatherCondition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read arabic app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("نباتاتي", appName)
    }

    @Test
    fun `save plant, mark watered and fertilized creates care logs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            NabatatiDatabase::class.java
        ).allowMainThreadQueries().build()

        val repo = PlantRepository(
            plantDao = db.plantDao(),
            careLogDao = db.careLogDao(),
            plantTipDao = db.plantTipDao(),
            photoStorage = PlantPhotoStorage(context)
        )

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

        val logs = repo.observeCareLogs(plantId).first()
        assertEquals(2, logs.size)

        db.close()
    }

    @Test
    fun `add plant from calendar and save diagnosis log persists to room`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            NabatatiDatabase::class.java
        ).allowMainThreadQueries().build()

        val repo = PlantRepository(
            plantDao = db.plantDao(),
            careLogDao = db.careLogDao(),
            plantTipDao = db.plantTipDao(),
            photoStorage = PlantPhotoStorage(context)
        )

        val arugulaEntry = EgyptPlantingCalendar.entries.first { it.name == "جرجير" }
        repo.addPlantFromCalendar(arugulaEntry)

        val climateFlow = flowOf(
            ClimateSettings(
                seasonMode = SeasonSelectionMode.SPRING,
                weatherCondition = WeatherCondition.MILD,
                autoAdjustSchedule = true
            )
        )
        val plants = repo.observePlants(climateFlow).first()
        assertEquals(1, plants.size)
        val addedPlant = plants.first()
        assertEquals("جرجير", addedPlant.entity.name)
        assertEquals(arugulaEntry.defaultWateringDays, addedPlant.entity.wateringIntervalDays)
        assertEquals(arugulaEntry.defaultFertilizingDays, addedPlant.entity.fertilizingIntervalDays)

        repo.saveDiagnosisToPlantLog(
            plantId = addedPlant.entity.id,
            issueTitle = "اصفرار الأوراق السفلية",
            probableCause = "زيادة الري أو نقص النيتروجين",
            treatmentSteps = listOf("تقليل عدد مرات الري", "فحص تصريف الأصيص"),
            preventionTip = "تأكد من جفاف سطح التربة قبل السقي"
        )

        val logs = repo.observeCareLogs(addedPlant.entity.id).first()
        assertEquals(1, logs.size)
        val diagLog = logs.first()
        assertEquals(CareActionType.DIAGNOSIS.name, diagLog.actionType)
        assertEquals("اصفرار الأوراق السفلية", diagLog.title)
        assertTrue(diagLog.details?.contains("تقليل عدد مرات الري") == true)

        db.close()
    }
}
