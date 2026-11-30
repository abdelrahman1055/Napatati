package com.example.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class PlantItem(
    val entity: PlantEntity,
    val daysUntilWatering: Int,
    val daysUntilFertilizing: Int,
    val effectiveWateringIntervalDays: Int = entity.wateringIntervalDays,
    val effectiveFertilizingIntervalDays: Int = entity.fertilizingIntervalDays,
    val isClimateAdjusted: Boolean = false
) {
    val isWaterOverdue: Boolean get() = daysUntilWatering < 0
    val isWaterDueToday: Boolean get() = daysUntilWatering == 0
    val needsWaterTodayOrOverdue: Boolean get() = daysUntilWatering <= 0
    val isFertilizeOverdue: Boolean get() = daysUntilFertilizing < 0
    val isFertilizeDueToday: Boolean get() = daysUntilFertilizing == 0
}

class PlantRepository(
    private val plantDao: PlantDao,
    private val careLogDao: CareLogDao,
    private val plantTipDao: PlantTipDao,
    private val photoStorage: PlantPhotoStorage
) {

    suspend fun ensureTipsSeeded() {
        if (plantTipDao.countTips() == 0) {
            plantTipDao.insertAll(PlantTipsCatalog.defaultTips)
        }
    }

    fun observeAllTips(): Flow<List<PlantTipEntity>> {
        return plantTipDao.observeAllTips()
    }

    fun observePlants(climateFlow: Flow<ClimateSettings>): Flow<List<PlantItem>> {
        return combine(plantDao.observeAllPlants(), climateFlow) { entities, climate ->
            val today = DateUtils.todayEpochDay()
            entities
                .map { it.toPlantItem(todayEpochDay = today, climate = climate) }
                .sortedWith(
                    compareBy<PlantItem> { it.daysUntilWatering }
                        .thenByDescending { it.entity.createdAtMillis }
                )
        }
    }

    fun observeCareLogs(plantId: Long): Flow<List<CareLogEntity>> {
        return careLogDao.observeLogsForPlant(plantId)
    }

    suspend fun getPlantsNeedingWaterToday(climate: ClimateSettings = ClimateSettings()): List<PlantItem> {
        val today = DateUtils.todayEpochDay()
        return plantDao.getAllPlantsOnce()
            .map { it.toPlantItem(todayEpochDay = today, climate = climate) }
            .filter { it.needsWaterTodayOrOverdue }
            .sortedBy { it.daysUntilWatering }
    }

    suspend fun savePlant(
        editingId: Long?,
        name: String,
        wateringIntervalDays: Int,
        fertilizingIntervalDays: Int,
        selectedPhotoUri: Uri?,
        existingPhotoPath: String?,
        removePhoto: Boolean
    ) {
        val today = DateUtils.todayEpochDay()
        val existing = if (editingId != null) plantDao.getPlantById(editingId) else null

        val finalPhotoPath: String? = when {
            selectedPhotoUri != null -> {
                val saved = photoStorage.savePhotoFromUri(selectedPhotoUri)
                if (saved != null && existingPhotoPath != null && existingPhotoPath != saved) {
                    photoStorage.deletePhoto(existingPhotoPath)
                }
                saved ?: existingPhotoPath
            }
            removePhoto -> {
                photoStorage.deletePhoto(existingPhotoPath)
                null
            }
            else -> existingPhotoPath
        }

        val entity = if (existing != null) {
            existing.copy(
                name = name.trim(),
                photoPath = finalPhotoPath,
                wateringIntervalDays = wateringIntervalDays.coerceAtLeast(1),
                fertilizingIntervalDays = fertilizingIntervalDays.coerceAtLeast(1)
            )
        } else {
            PlantEntity(
                name = name.trim(),
                photoPath = finalPhotoPath,
                wateringIntervalDays = wateringIntervalDays.coerceAtLeast(1),
                fertilizingIntervalDays = fertilizingIntervalDays.coerceAtLeast(1),
                lastWateredEpochDay = today,
                lastFertilizedEpochDay = today
            )
        }

        plantDao.upsertPlant(entity)
    }

    suspend fun addPlantFromCalendar(entry: EgyptPlantingEntry) {
        val today = DateUtils.todayEpochDay()
        plantDao.upsertPlant(
            PlantEntity(
                name = entry.name,
                photoPath = null,
                wateringIntervalDays = entry.defaultWateringDays.coerceAtLeast(1),
                fertilizingIntervalDays = entry.defaultFertilizingDays.coerceAtLeast(1),
                lastWateredEpochDay = today,
                lastFertilizedEpochDay = today
            )
        )
    }

    suspend fun markWatered(id: Long) {
        val now = System.currentTimeMillis()
        plantDao.markWatered(id = id, epochDay = DateUtils.todayEpochDay(now))
        careLogDao.insertLog(
            CareLogEntity(
                plantId = id,
                actionType = CareActionType.WATER.name,
                timestampMillis = now
            )
        )
    }

    suspend fun markFertilized(id: Long) {
        val now = System.currentTimeMillis()
        plantDao.markFertilized(id = id, epochDay = DateUtils.todayEpochDay(now))
        careLogDao.insertLog(
            CareLogEntity(
                plantId = id,
                actionType = CareActionType.FERTILIZE.name,
                timestampMillis = now
            )
        )
    }

    suspend fun saveDiagnosisToPlantLog(
        plantId: Long,
        issueTitle: String,
        probableCause: String,
        treatmentSteps: List<String>,
        preventionTip: String
    ) {
        val stepsText = treatmentSteps
            .mapIndexed { index, step -> "${index + 1}. $step" }
            .joinToString("\n")
        val combinedDetails = buildString {
            append(probableCause)
            if (stepsText.isNotBlank()) {
                append("\n\nالعلاج:\n")
                append(stepsText)
            }
            if (preventionTip.isNotBlank()) {
                append("\n\nالوقاية: ")
                append(preventionTip)
            }
        }
        careLogDao.insertLog(
            CareLogEntity(
                plantId = plantId,
                actionType = CareActionType.DIAGNOSIS.name,
                timestampMillis = System.currentTimeMillis(),
                title = issueTitle,
                details = combinedDetails
            )
        )
    }

    suspend fun deletePlant(plant: PlantEntity) {
        plantDao.deletePlantById(plant.id)
        photoStorage.deletePhoto(plant.photoPath)
    }

    companion object {
        fun PlantEntity.toPlantItem(
            todayEpochDay: Long,
            climate: ClimateSettings = ClimateSettings()
        ): PlantItem {
            val activeSeason = climate.activeSeason
            val effectiveWatering = WeatherSeasonAdvisor.adjustedWateringDays(
                baseDays = wateringIntervalDays,
                season = activeSeason,
                weather = climate.weatherCondition,
                autoAdjust = climate.autoAdjustSchedule
            )
            val effectiveFertilizing = WeatherSeasonAdvisor.adjustedFertilizingDays(
                baseDays = fertilizingIntervalDays,
                season = activeSeason,
                autoAdjust = climate.autoAdjustSchedule
            )
            val nextWaterDay = lastWateredEpochDay + effectiveWatering
            val nextFertilizeDay = lastFertilizedEpochDay + effectiveFertilizing
            return PlantItem(
                entity = this,
                daysUntilWatering = (nextWaterDay - todayEpochDay).toInt(),
                daysUntilFertilizing = (nextFertilizeDay - todayEpochDay).toInt(),
                effectiveWateringIntervalDays = effectiveWatering,
                effectiveFertilizingIntervalDays = effectiveFertilizing,
                isClimateAdjusted = effectiveWatering != wateringIntervalDays ||
                    effectiveFertilizing != fertilizingIntervalDays
            )
        }
    }
}
