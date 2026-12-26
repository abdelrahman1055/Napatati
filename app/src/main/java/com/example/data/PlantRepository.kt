package com.example.data

import android.net.Uri
import com.example.ai.PlantDiagnosisResult
import com.example.ai.PlantIdentificationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class PlantItem(
    val entity: PlantEntity,
    val daysUntilWatering: Int,
    val daysUntilFertilizing: Int,
    val daysUntilPruning: Int = 30,
    val effectiveWateringIntervalDays: Int = entity.wateringIntervalDays,
    val effectiveFertilizingIntervalDays: Int = entity.fertilizingIntervalDays,
    val isClimateAdjusted: Boolean = false
) {
    val isWaterOverdue: Boolean get() = daysUntilWatering < 0
    val isWaterDueToday: Boolean get() = daysUntilWatering == 0
    val needsWaterTodayOrOverdue: Boolean get() = daysUntilWatering <= 0
    val isFertilizeOverdue: Boolean get() = daysUntilFertilizing < 0
    val isFertilizeDueToday: Boolean get() = daysUntilFertilizing == 0
    val needsPruneTodayOrOverdue: Boolean get() = daysUntilPruning <= 0
}

class PlantRepository(
    private val plantDao: PlantDao,
    private val careLogDao: CareLogDao,
    private val plantTipDao: PlantTipDao,
    private val diagnosisHistoryDao: DiagnosisHistoryDao,
    private val identificationHistoryDao: IdentificationHistoryDao,
    private val photoStorage: PlantPhotoStorage
) {

    suspend fun ensureTipsSeeded() {
        if (plantTipDao.countTips() == 0) {
            plantTipDao.insertAll(PlantTipsCatalog.defaultTips)
        }
    }

    fun observeAllTips(): Flow<List<PlantTipEntity>> = plantTipDao.observeAllTips()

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

    suspend fun getAllPlantsOnce(): List<PlantEntity> = plantDao.getAllPlantsOnce()

    suspend fun getPlantById(id: Long): PlantEntity? = plantDao.getPlantById(id)

    fun observeCareLogs(plantId: Long, limit: Int = 20): Flow<List<CareLogEntity>> =
        careLogDao.observeRecentLogsForPlant(plantId, limit)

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
        pruningIntervalDays: Int = 30,
        waterReminderEnabled: Boolean = true,
        fertilizeReminderEnabled: Boolean = false,
        pruneReminderEnabled: Boolean = false,
        reminderHour: Int = 8,
        reminderMinute: Int = 0,
        selectedPhotoUri: Uri?,
        existingPhotoPath: String?,
        removePhoto: Boolean
    ): PlantEntity {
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
                fertilizingIntervalDays = fertilizingIntervalDays.coerceAtLeast(1),
                pruningIntervalDays = pruningIntervalDays.coerceAtLeast(1),
                waterReminderEnabled = waterReminderEnabled,
                fertilizeReminderEnabled = fertilizeReminderEnabled,
                pruneReminderEnabled = pruneReminderEnabled,
                reminderHour = reminderHour.coerceIn(0, 23),
                reminderMinute = reminderMinute.coerceIn(0, 59)
            )
        } else {
            PlantEntity(
                name = name.trim(),
                photoPath = finalPhotoPath,
                wateringIntervalDays = wateringIntervalDays.coerceAtLeast(1),
                fertilizingIntervalDays = fertilizingIntervalDays.coerceAtLeast(1),
                lastWateredEpochDay = today,
                lastFertilizedEpochDay = today,
                pruningIntervalDays = pruningIntervalDays.coerceAtLeast(1),
                lastPrunedEpochDay = today,
                waterReminderEnabled = waterReminderEnabled,
                fertilizeReminderEnabled = fertilizeReminderEnabled,
                pruneReminderEnabled = pruneReminderEnabled,
                reminderHour = reminderHour.coerceIn(0, 23),
                reminderMinute = reminderMinute.coerceIn(0, 59)
            )
        }

        val insertedId = plantDao.upsertPlant(entity)
        val resolvedId = if (entity.id != 0L) entity.id else insertedId
        return entity.copy(id = resolvedId)
    }

    suspend fun addPlantFromCalendar(entry: EgyptPlantingEntry): PlantEntity {
        val today = DateUtils.todayEpochDay()
        val entity = PlantEntity(
            name = entry.name,
            photoPath = null,
            wateringIntervalDays = entry.defaultWateringDays.coerceAtLeast(1),
            fertilizingIntervalDays = entry.defaultFertilizingDays.coerceAtLeast(1),
            lastWateredEpochDay = today,
            lastFertilizedEpochDay = today,
            pruningIntervalDays = 30,
            lastPrunedEpochDay = today
        )
        val id = plantDao.upsertPlant(entity)
        return entity.copy(id = id)
    }

    suspend fun addPlantFromIdentification(
        name: String,
        wateringDays: Int,
        fertilizingDays: Int,
        photoUri: Uri?
    ): PlantEntity {
        return savePlant(
            editingId = null,
            name = name,
            wateringIntervalDays = wateringDays,
            fertilizingIntervalDays = fertilizingDays,
            selectedPhotoUri = photoUri,
            existingPhotoPath = null,
            removePhoto = false
        )
    }

    suspend fun updatePlantReminders(
        plantId: Long,
        waterReminderEnabled: Boolean,
        fertilizeReminderEnabled: Boolean,
        pruneReminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        wateringIntervalDays: Int,
        fertilizingIntervalDays: Int,
        pruningIntervalDays: Int
    ): PlantEntity? {
        val existing = plantDao.getPlantById(plantId) ?: return null
        val updated = existing.copy(
            waterReminderEnabled = waterReminderEnabled,
            fertilizeReminderEnabled = fertilizeReminderEnabled,
            pruneReminderEnabled = pruneReminderEnabled,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            wateringIntervalDays = wateringIntervalDays.coerceAtLeast(1),
            fertilizingIntervalDays = fertilizingIntervalDays.coerceAtLeast(1),
            pruningIntervalDays = pruningIntervalDays.coerceAtLeast(1)
        )
        plantDao.upsertPlant(updated)
        return updated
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

    suspend fun markPruned(id: Long) {
        val now = System.currentTimeMillis()
        plantDao.markPruned(id = id, epochDay = DateUtils.todayEpochDay(now))
        careLogDao.insertLog(
            CareLogEntity(
                plantId = id,
                actionType = CareActionType.PRUNE.name,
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
                append("\n\n")
                append(stepsText)
            }
            if (preventionTip.isNotBlank()) {
                append("\n\n")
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

    suspend fun clearAllCareLogs() {
        careLogDao.deleteAllLogs()
    }

    // --- Diagnosis History ---

    fun observeDiagnosisHistory(): Flow<List<DiagnosisHistoryEntity>> =
        diagnosisHistoryDao.observeAll()

    suspend fun saveDiagnosisHistory(
        photoUri: Uri?,
        result: PlantDiagnosisResult
    ): Long {
        val savedPhoto = if (photoUri != null) {
            photoStorage.saveHistoryPhotoFromUri(photoUri)
        } else {
            null
        }
        val entity = DiagnosisHistoryEntity(
            photoPath = savedPhoto,
            diseaseName = result.issueTitle,
            severityLevel = result.severityLevel,
            probableCause = result.probableCause,
            treatmentStepsText = result.treatmentSteps.joinToString("\n"),
            preventionTip = result.preventionTip,
            timestampMillis = System.currentTimeMillis()
        )
        return diagnosisHistoryDao.insert(entity)
    }

    suspend fun deleteDiagnosisHistory(item: DiagnosisHistoryEntity) {
        diagnosisHistoryDao.deleteById(item.id)
        photoStorage.deleteHistoryPhoto(item.photoPath)
    }

    suspend fun clearDiagnosisHistory() {
        val items = diagnosisHistoryDao.getAllOnce()
        diagnosisHistoryDao.deleteAll()
        items.forEach { photoStorage.deleteHistoryPhoto(it.photoPath) }
    }

    // --- Identification History ---

    fun observeIdentificationHistory(): Flow<List<IdentificationHistoryEntity>> =
        identificationHistoryDao.observeAll()

    suspend fun saveIdentificationHistory(
        photoUri: Uri?,
        result: PlantIdentificationResult
    ): Long {
        val savedPhoto = if (photoUri != null) {
            photoStorage.saveHistoryPhotoFromUri(photoUri)
        } else {
            null
        }
        val entity = IdentificationHistoryEntity(
            photoPath = savedPhoto,
            arabicName = result.arabicName,
            englishName = result.englishName,
            wateringMethod = result.wateringMethod,
            wateringIntervalDays = result.wateringIntervalDays,
            sunExposure = result.sunExposure,
            soilType = result.soilType,
            fertilizingInfo = result.fertilizingInfo,
            fertilizingIntervalDays = result.fertilizingIntervalDays,
            temperatureRange = result.temperatureRange,
            seasonalAdvice = result.seasonalAdvice,
            tipsText = result.tipsAndCommonProblems.joinToString("\n"),
            timestampMillis = System.currentTimeMillis()
        )
        return identificationHistoryDao.insert(entity)
    }

    suspend fun deleteIdentificationHistory(item: IdentificationHistoryEntity) {
        identificationHistoryDao.deleteById(item.id)
        photoStorage.deleteHistoryPhoto(item.photoPath)
    }

    suspend fun clearIdentificationHistory() {
        val items = identificationHistoryDao.getAllOnce()
        identificationHistoryDao.deleteAll()
        items.forEach { photoStorage.deleteHistoryPhoto(it.photoPath) }
    }

    suspend fun clearAllHistoriesAndPhotos() {
        diagnosisHistoryDao.deleteAll()
        identificationHistoryDao.deleteAll()
        photoStorage.clearAllHistoryPhotos()
    }

    suspend fun cleanupStaleTempCache() {
        photoStorage.cleanupOldCameraTempFiles()
    }

    // --- Backup Read / Restore Helpers ---

    suspend fun getAllCareLogsOnce(): List<CareLogEntity> = careLogDao.getAllLogsOnce()

    suspend fun getAllDiagnosisHistoryOnce(): List<DiagnosisHistoryEntity> =
        diagnosisHistoryDao.getAllOnce()

    suspend fun getAllIdentificationHistoryOnce(): List<IdentificationHistoryEntity> =
        identificationHistoryDao.getAllOnce()

    suspend fun readPhotoBase64(path: String?): String? =
        photoStorage.readPhotoAsBase64(path)

    suspend fun restoreFromBackup(
        plantsWithPhotos: List<Pair<PlantEntity, String?>>,
        careLogs: List<CareLogEntity>,
        diagnosesWithPhotos: List<Pair<DiagnosisHistoryEntity, String?>>,
        identificationsWithPhotos: List<Pair<IdentificationHistoryEntity, String?>>,
        replaceAll: Boolean
    ) {
        if (replaceAll) {
            careLogDao.deleteAllLogs()
            plantDao.deleteAllPlants()
            diagnosisHistoryDao.deleteAll()
            identificationHistoryDao.deleteAll()
            photoStorage.clearAllPlantPhotos()
            photoStorage.clearAllHistoryPhotos()
        }

        val existingPlants = if (replaceAll) emptyList() else plantDao.getAllPlantsOnce()
        val idMapping = mutableMapOf<Long, Long>()

        // Photos are written one by one (file IO), but the rows go in with one
        // statement per table instead of one per record.
        val newPlants = mutableListOf<PlantEntity>()
        val newPlantOriginalIds = mutableListOf<Long>()
        plantsWithPhotos.forEach { (plant, photoBase64) ->
            val existingMatch = if (!replaceAll) {
                existingPlants.firstOrNull {
                    it.name == plant.name && it.createdAtMillis == plant.createdAtMillis
                }
            } else null

            if (existingMatch != null) {
                idMapping[plant.id] = existingMatch.id
            } else {
                val restoredPath = photoStorage.savePlantPhotoFromBase64(photoBase64)
                newPlants.add(plant.copy(id = 0L, photoPath = restoredPath))
                newPlantOriginalIds.add(plant.id)
            }
        }
        if (newPlants.isNotEmpty()) {
            val insertedIds = plantDao.upsertPlants(newPlants)
            insertedIds.forEachIndexed { index, insertedId ->
                val originalId = newPlantOriginalIds.getOrNull(index)
                if (originalId != null) idMapping[originalId] = insertedId
            }
        }

        val mappedLogs = careLogs.mapNotNull { log ->
            val targetPlantId = idMapping[log.plantId] ?: return@mapNotNull null
            log.copy(id = 0L, plantId = targetPlantId)
        }
        if (mappedLogs.isNotEmpty()) {
            careLogDao.insertAll(mappedLogs)
        }

        if (diagnosesWithPhotos.isNotEmpty()) {
            val restoredDiagnoses = diagnosesWithPhotos.map { (item, photoBase64) ->
                val restoredPath = photoStorage.saveHistoryPhotoFromBase64(photoBase64)
                item.copy(id = 0L, photoPath = restoredPath)
            }
            diagnosisHistoryDao.insertAll(restoredDiagnoses)
        }

        if (identificationsWithPhotos.isNotEmpty()) {
            val restoredIdentifications = identificationsWithPhotos.map { (item, photoBase64) ->
                val restoredPath = photoStorage.saveHistoryPhotoFromBase64(photoBase64)
                item.copy(id = 0L, photoPath = restoredPath)
            }
            identificationHistoryDao.insertAll(restoredIdentifications)
        }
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
            val basePrunedDay = if (lastPrunedEpochDay > 0L) lastPrunedEpochDay else lastWateredEpochDay
            val nextPruneDay = basePrunedDay + pruningIntervalDays.coerceAtLeast(1)
            return PlantItem(
                entity = this,
                daysUntilWatering = (nextWaterDay - todayEpochDay).toInt(),
                daysUntilFertilizing = (nextFertilizeDay - todayEpochDay).toInt(),
                daysUntilPruning = (nextPruneDay - todayEpochDay).toInt(),
                effectiveWateringIntervalDays = effectiveWatering,
                effectiveFertilizingIntervalDays = effectiveFertilizing,
                isClimateAdjusted = effectiveWatering != wateringIntervalDays ||
                    effectiveFertilizing != fertilizingIntervalDays
            )
        }
    }
}
