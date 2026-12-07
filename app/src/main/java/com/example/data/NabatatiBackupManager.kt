package com.example.data

import android.content.Context
import android.net.Uri
import com.example.i18n.AppColorPalette
import com.example.i18n.AppLanguage
import com.example.i18n.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BackupRestoreMode {
    MERGE,
    REPLACE_ALL
}

data class BackupSettingsSnapshot(
    val language: AppLanguage,
    val themeMode: AppThemeMode,
    val colorPalette: AppColorPalette,
    val dynamicPlantTheme: Boolean,
    val dailyReminderEnabled: Boolean,
    val weeklyCalendarReminderEnabled: Boolean,
    val climateSettings: ClimateSettings
)

data class ParsedBackupData(
    val formatVersion: Int,
    val createdAtMillis: Long,
    val settings: BackupSettingsSnapshot?,
    val plantsWithPhotos: List<Pair<PlantEntity, String?>>,
    val careLogs: List<CareLogEntity>,
    val diagnosesWithPhotos: List<Pair<DiagnosisHistoryEntity, String?>>,
    val identificationsWithPhotos: List<Pair<IdentificationHistoryEntity, String?>>,
    val totalPhotosCount: Int
)

data class BackupPreviewSummary(
    val plantCount: Int,
    val photoCount: Int,
    val careLogCount: Int,
    val historyCount: Int,
    val createdAtMillis: Long,
    val parsedData: ParsedBackupData,
    val plantsWithPhotoCount: Int = 0,
    val plantsWithoutPhotoCount: Int = 0
)

data class AutoBackupFileInfo(
    val file: File,
    val name: String,
    val createdAtMillis: Long,
    val sizeBytes: Long
)

class NabatatiBackupManager(
    private val context: Context,
    private val repository: PlantRepository,
    private val preferences: ReminderPreferences
) {

    private val autoBackupsDir: File
        get() = File(context.filesDir, "auto_backups").apply {
            if (!exists()) mkdirs()
        }

    private val exportShareDir: File
        get() = File(context.filesDir, "backup_exports").apply {
            if (!exists()) mkdirs()
        }

    suspend fun buildBackupJsonString(): String = withContext(Dispatchers.IO) {
        val plants = repository.getAllPlantsOnce()
        val careLogs = repository.getAllCareLogsOnce()
        val diagnoses = repository.getAllDiagnosisHistoryOnce()
        val identifications = repository.getAllIdentificationHistoryOnce()

        val plantPairs = plants.map { plant ->
            plant to repository.readPhotoBase64(plant.photoPath)
        }
        val diagPairs = diagnoses.map { item ->
            item to repository.readPhotoBase64(item.photoPath)
        }
        val identPairs = identifications.map { item ->
            item to repository.readPhotoBase64(item.photoPath)
        }

        val settings = BackupSettingsSnapshot(
            language = preferences.getAppLanguageOnce(),
            themeMode = preferences.getAppThemeModeOnce(),
            colorPalette = preferences.getAppColorPaletteOnce(),
            dynamicPlantTheme = preferences.isDynamicPlantThemeOnce(),
            dailyReminderEnabled = preferences.isEnabledOnce(),
            weeklyCalendarReminderEnabled = preferences.isWeeklyCalendarReminderEnabledOnce(),
            climateSettings = preferences.getClimateSettingsOnce()
        )

        serializeBackupJson(
            createdAtMillis = System.currentTimeMillis(),
            settings = settings,
            plantsWithPhotos = plantPairs,
            careLogs = careLogs,
            diagnosesWithPhotos = diagPairs,
            identificationsWithPhotos = identPairs
        )
    }

    suspend fun writeBackupToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJsonString()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Cannot open output URI")
            preferences.setLastBackupMillis(System.currentTimeMillis())
        }
    }

    suspend fun createShareableBackupFile(): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJsonString()
            // Keep export dir clean
            exportShareDir.listFiles()?.forEach { it.delete() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val outFile = File(exportShareDir, "nabatati_backup_$stamp.json")
            outFile.writeText(json, Charsets.UTF_8)
            preferences.setLastBackupMillis(System.currentTimeMillis())
            outFile
        }
    }

    suspend fun createAutoBackupNow(): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJsonString()
            val now = System.currentTimeMillis()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(now))
            val outFile = File(autoBackupsDir, "nabatati_auto_$stamp.json")
            outFile.writeText(json, Charsets.UTF_8)
            trimOldAutoBackups(maxToKeep = MAX_AUTO_BACKUPS)
            outFile
        }
    }

    suspend fun listAutoBackups(): List<AutoBackupFileInfo> = withContext(Dispatchers.IO) {
        autoBackupsDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                AutoBackupFileInfo(
                    file = file,
                    name = file.name,
                    createdAtMillis = file.lastModified(),
                    sizeBytes = file.length()
                )
            }
            ?: emptyList()
    }

    suspend fun readAndValidateUri(uri: Uri): Result<BackupPreviewSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Cannot read backup URI")
            parseAndValidateBackupJson(raw).getOrThrow()
        }
    }

    suspend fun readAndValidateFile(file: File): Result<BackupPreviewSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = file.readText(Charsets.UTF_8)
            parseAndValidateBackupJson(raw).getOrThrow()
        }
    }

    suspend fun restoreFromPreview(
        preview: BackupPreviewSummary,
        mode: BackupRestoreMode
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val data = preview.parsedData
            repository.restoreFromBackup(
                plantsWithPhotos = data.plantsWithPhotos,
                careLogs = data.careLogs,
                diagnosesWithPhotos = data.diagnosesWithPhotos,
                identificationsWithPhotos = data.identificationsWithPhotos,
                replaceAll = mode == BackupRestoreMode.REPLACE_ALL
            )
            data.settings?.let { snap ->
                preferences.setAppLanguage(snap.language)
                preferences.setAppThemeMode(snap.themeMode)
                preferences.setAppColorPalette(snap.colorPalette)
                preferences.setDynamicPlantTheme(snap.dynamicPlantTheme)
                preferences.setDailyReminderEnabled(snap.dailyReminderEnabled)
                preferences.setWeeklyCalendarReminderEnabled(snap.weeklyCalendarReminderEnabled)
                preferences.updateClimateSettings(snap.climateSettings)
            }
            Unit
        }
    }

    private fun trimOldAutoBackups(maxToKeep: Int) {
        val files = autoBackupsDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.drop(maxToKeep).forEach { it.delete() }
    }

    companion object {
        const val BACKUP_FORMAT_VERSION = 1
        const val APP_SIGNATURE = "Nabatati"
        const val MAX_AUTO_BACKUPS = 3
        private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
        private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

        fun shouldShowMonthlyBackupReminder(
            plantCount: Int,
            firstLaunchMillis: Long,
            lastBackupMillis: Long,
            dismissedAtMillis: Long,
            nowMillis: Long = System.currentTimeMillis()
        ): Boolean {
            if (plantCount <= 0) return false
            if (dismissedAtMillis > 0L && nowMillis - dismissedAtMillis < SEVEN_DAYS_MS) return false
            val reference = when {
                lastBackupMillis > 0L -> lastBackupMillis
                firstLaunchMillis > 0L -> firstLaunchMillis
                else -> return false
            }
            return nowMillis - reference >= THIRTY_DAYS_MS
        }

        fun serializeBackupJson(
            createdAtMillis: Long,
            settings: BackupSettingsSnapshot,
            plantsWithPhotos: List<Pair<PlantEntity, String?>>,
            careLogs: List<CareLogEntity>,
            diagnosesWithPhotos: List<Pair<DiagnosisHistoryEntity, String?>>,
            identificationsWithPhotos: List<Pair<IdentificationHistoryEntity, String?>>
        ): String {
            val root = JSONObject().apply {
                put("app", APP_SIGNATURE)
                put("version", BACKUP_FORMAT_VERSION)
                put("createdAtMillis", createdAtMillis)
                put("photosIncludedPolicy", "base64_when_present_or_explicitly_marked")

                put(
                    "settings",
                    JSONObject().apply {
                        put("language", settings.language.name)
                        put("themeMode", settings.themeMode.name)
                        put("colorPalette", settings.colorPalette.name)
                        put("dynamicPlantTheme", settings.dynamicPlantTheme)
                        put("dailyReminderEnabled", settings.dailyReminderEnabled)
                        put("weeklyCalendarReminderEnabled", settings.weeklyCalendarReminderEnabled)
                        put("seasonMode", settings.climateSettings.seasonMode.name)
                        put("weatherCondition", settings.climateSettings.weatherCondition.name)
                        put("autoAdjustSchedule", settings.climateSettings.autoAdjustSchedule)
                    }
                )

                put(
                    "plants",
                    JSONArray().apply {
                        plantsWithPhotos.forEach { (plant, photoBase64) ->
                            put(
                                JSONObject().apply {
                                    put("id", plant.id)
                                    put("name", plant.name)
                                    put("wateringIntervalDays", plant.wateringIntervalDays)
                                    put("fertilizingIntervalDays", plant.fertilizingIntervalDays)
                                    put("lastWateredEpochDay", plant.lastWateredEpochDay)
                                    put("lastFertilizedEpochDay", plant.lastFertilizedEpochDay)
                                    put("createdAtMillis", plant.createdAtMillis)
                                    put("pruningIntervalDays", plant.pruningIntervalDays)
                                    put("lastPrunedEpochDay", plant.lastPrunedEpochDay)
                                    put("waterReminderEnabled", plant.waterReminderEnabled)
                                    put("fertilizeReminderEnabled", plant.fertilizeReminderEnabled)
                                    put("pruneReminderEnabled", plant.pruneReminderEnabled)
                                    put("reminderHour", plant.reminderHour)
                                    put("reminderMinute", plant.reminderMinute)
                                    val hasPhoto = !photoBase64.isNullOrBlank()
                                    put("photoIncluded", hasPhoto)
                                    put("photoStatus", if (hasPhoto) "embedded_base64" else "no_photo_attached")
                                    if (hasPhoto) {
                                        put("photoBase64", photoBase64)
                                    }
                                }
                            )
                        }
                    }
                )

                put(
                    "careLogs",
                    JSONArray().apply {
                        careLogs.forEach { log ->
                            put(
                                JSONObject().apply {
                                    put("plantId", log.plantId)
                                    put("actionType", log.actionType)
                                    put("timestampMillis", log.timestampMillis)
                                    log.title?.let { put("title", it) }
                                    log.details?.let { put("details", it) }
                                }
                            )
                        }
                    }
                )

                put(
                    "diagnosisHistory",
                    JSONArray().apply {
                        diagnosesWithPhotos.forEach { (item, photoBase64) ->
                            put(
                                JSONObject().apply {
                                    put("diseaseName", item.diseaseName)
                                    put("severityLevel", item.severityLevel)
                                    put("probableCause", item.probableCause)
                                    put("treatmentStepsText", item.treatmentStepsText)
                                    put("preventionTip", item.preventionTip)
                                    put("timestampMillis", item.timestampMillis)
                                    if (!photoBase64.isNullOrBlank()) {
                                        put("photoBase64", photoBase64)
                                    }
                                }
                            )
                        }
                    }
                )

                put(
                    "identificationHistory",
                    JSONArray().apply {
                        identificationsWithPhotos.forEach { (item, photoBase64) ->
                            put(
                                JSONObject().apply {
                                    put("arabicName", item.arabicName)
                                    put("englishName", item.englishName)
                                    put("wateringMethod", item.wateringMethod)
                                    put("wateringIntervalDays", item.wateringIntervalDays)
                                    put("sunExposure", item.sunExposure)
                                    put("soilType", item.soilType)
                                    put("fertilizingInfo", item.fertilizingInfo)
                                    put("fertilizingIntervalDays", item.fertilizingIntervalDays)
                                    put("temperatureRange", item.temperatureRange)
                                    put("seasonalAdvice", item.seasonalAdvice)
                                    put("tipsText", item.tipsText)
                                    put("timestampMillis", item.timestampMillis)
                                    if (!photoBase64.isNullOrBlank()) {
                                        put("photoBase64", photoBase64)
                                    }
                                }
                            )
                        }
                    }
                )
            }
            return root.toString(2)
        }

        fun parseAndValidateBackupJson(rawJson: String): Result<BackupPreviewSummary> = runCatching {
            val root = JSONObject(rawJson)
            val app = root.optString("app", "")
            val version = root.optInt("version", 0)
            val plantsArr = root.optJSONArray("plants")
            require(
                app == APP_SIGNATURE &&
                    version in 1..BACKUP_FORMAT_VERSION &&
                    root.has("plants") &&
                    plantsArr != null
            ) {
                "Invalid Nabatati backup signature, structure, or unsupported version"
            }

            val createdAt = root.optLong("createdAtMillis", System.currentTimeMillis())

            val settingsObj = root.optJSONObject("settings")
            val settings = settingsObj?.let { s ->
                BackupSettingsSnapshot(
                    language = runCatching {
                        AppLanguage.valueOf(s.optString("language", "EGYPTIAN_ARABIC"))
                    }.getOrDefault(AppLanguage.EGYPTIAN_ARABIC),
                    themeMode = runCatching {
                        AppThemeMode.valueOf(s.optString("themeMode", "SYSTEM"))
                    }.getOrDefault(AppThemeMode.SYSTEM),
                    colorPalette = runCatching {
                        AppColorPalette.valueOf(s.optString("colorPalette", "NATURE_GREEN"))
                    }.getOrDefault(AppColorPalette.NATURE_GREEN),
                    dynamicPlantTheme = s.optBoolean("dynamicPlantTheme", false),
                    dailyReminderEnabled = s.optBoolean("dailyReminderEnabled", true),
                    weeklyCalendarReminderEnabled = s.optBoolean("weeklyCalendarReminderEnabled", true),
                    climateSettings = ClimateSettings(
                        seasonMode = runCatching {
                            SeasonSelectionMode.valueOf(s.optString("seasonMode", "AUTO"))
                        }.getOrDefault(SeasonSelectionMode.AUTO),
                        weatherCondition = runCatching {
                            WeatherCondition.valueOf(s.optString("weatherCondition", "MILD"))
                        }.getOrDefault(WeatherCondition.MILD),
                        autoAdjustSchedule = s.optBoolean("autoAdjustSchedule", true)
                    )
                )
            }

            var photoCount = 0
            var plantsWithPhoto = 0
            var plantsWithoutPhoto = 0

            val plants = buildList {
                for (i in 0 until plantsArr.length()) {
                    val obj = plantsArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isEmpty()) continue
                    val photoB64 = obj.optString("photoBase64", "").ifBlank { null }
                    if (photoB64 != null) {
                        photoCount++
                        plantsWithPhoto++
                    } else {
                        plantsWithoutPhoto++
                    }
                    add(
                        PlantEntity(
                            id = obj.optLong("id", (i + 1).toLong()),
                            name = name,
                            photoPath = null,
                            wateringIntervalDays = obj.optInt("wateringIntervalDays", 3).coerceAtLeast(1),
                            fertilizingIntervalDays = obj.optInt("fertilizingIntervalDays", 14).coerceAtLeast(1),
                            lastWateredEpochDay = obj.optLong("lastWateredEpochDay", DateUtils.todayEpochDay()),
                            lastFertilizedEpochDay = obj.optLong("lastFertilizedEpochDay", DateUtils.todayEpochDay()),
                            createdAtMillis = obj.optLong("createdAtMillis", createdAt),
                            pruningIntervalDays = obj.optInt("pruningIntervalDays", 30).coerceAtLeast(1),
                            lastPrunedEpochDay = obj.optLong("lastPrunedEpochDay", 0L),
                            waterReminderEnabled = obj.optBoolean("waterReminderEnabled", true),
                            fertilizeReminderEnabled = obj.optBoolean("fertilizeReminderEnabled", false),
                            pruneReminderEnabled = obj.optBoolean("pruneReminderEnabled", false),
                            reminderHour = obj.optInt("reminderHour", 8).coerceIn(0, 23),
                            reminderMinute = obj.optInt("reminderMinute", 0).coerceIn(0, 59)
                        ) to photoB64
                    )
                }
            }

            val logsArr = root.optJSONArray("careLogs") ?: JSONArray()
            val logs = buildList {
                for (i in 0 until logsArr.length()) {
                    val obj = logsArr.optJSONObject(i) ?: continue
                    val action = obj.optString("actionType", "").trim()
                    if (action.isEmpty()) continue
                    add(
                        CareLogEntity(
                            plantId = obj.optLong("plantId", 0L),
                            actionType = action,
                            timestampMillis = obj.optLong("timestampMillis", createdAt),
                            title = obj.optString("title", "").ifBlank { null },
                            details = obj.optString("details", "").ifBlank { null }
                        )
                    )
                }
            }

            val diagArr = root.optJSONArray("diagnosisHistory") ?: JSONArray()
            val diagnoses = buildList {
                for (i in 0 until diagArr.length()) {
                    val obj = diagArr.optJSONObject(i) ?: continue
                    val photoB64 = obj.optString("photoBase64", "").ifBlank { null }
                    if (photoB64 != null) photoCount++
                    add(
                        DiagnosisHistoryEntity(
                            photoPath = null,
                            diseaseName = obj.optString("diseaseName", ""),
                            severityLevel = obj.optString("severityLevel", ""),
                            probableCause = obj.optString("probableCause", ""),
                            treatmentStepsText = obj.optString("treatmentStepsText", ""),
                            preventionTip = obj.optString("preventionTip", ""),
                            timestampMillis = obj.optLong("timestampMillis", createdAt)
                        ) to photoB64
                    )
                }
            }

            val identArr = root.optJSONArray("identificationHistory") ?: JSONArray()
            val identifications = buildList {
                for (i in 0 until identArr.length()) {
                    val obj = identArr.optJSONObject(i) ?: continue
                    val photoB64 = obj.optString("photoBase64", "").ifBlank { null }
                    if (photoB64 != null) photoCount++
                    add(
                        IdentificationHistoryEntity(
                            photoPath = null,
                            arabicName = obj.optString("arabicName", ""),
                            englishName = obj.optString("englishName", ""),
                            wateringMethod = obj.optString("wateringMethod", ""),
                            wateringIntervalDays = obj.optInt("wateringIntervalDays", 3).coerceAtLeast(1),
                            sunExposure = obj.optString("sunExposure", ""),
                            soilType = obj.optString("soilType", ""),
                            fertilizingInfo = obj.optString("fertilizingInfo", ""),
                            fertilizingIntervalDays = obj.optInt("fertilizingIntervalDays", 14).coerceAtLeast(1),
                            temperatureRange = obj.optString("temperatureRange", ""),
                            seasonalAdvice = obj.optString("seasonalAdvice", ""),
                            tipsText = obj.optString("tipsText", ""),
                            timestampMillis = obj.optLong("timestampMillis", createdAt)
                        ) to photoB64
                    )
                }
            }

            val parsed = ParsedBackupData(
                formatVersion = version,
                createdAtMillis = createdAt,
                settings = settings,
                plantsWithPhotos = plants,
                careLogs = logs,
                diagnosesWithPhotos = diagnoses,
                identificationsWithPhotos = identifications,
                totalPhotosCount = photoCount
            )

            BackupPreviewSummary(
                plantCount = plants.size,
                photoCount = photoCount,
                careLogCount = logs.size,
                historyCount = diagnoses.size + identifications.size,
                createdAtMillis = createdAt,
                parsedData = parsed,
                plantsWithPhotoCount = plantsWithPhoto,
                plantsWithoutPhotoCount = plantsWithoutPhoto
            )
        }
    }
}
