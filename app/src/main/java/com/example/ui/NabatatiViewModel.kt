package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.NabatatiApplication
import com.example.ai.AiExecutionStage
import com.example.ai.AiKeySource
import com.example.ai.GeminiRetryHelper
import com.example.ai.LocalAiKeyStore
import com.example.ai.PlantDiagnosisResult
import com.example.ai.PlantDiseaseService
import com.example.ai.PlantIdentificationResult
import com.example.ai.PlantIdentifierService
import com.example.data.AutoBackupFileInfo
import com.example.data.BackupPreviewSummary
import com.example.data.BackupRestoreMode
import com.example.data.CareLogEntity
import com.example.data.ClimateSettings
import com.example.data.DiagnosisHistoryEntity
import com.example.data.EgyptPlantingEntry
import com.example.data.IdentificationHistoryEntity
import com.example.data.LibraryPlant
import com.example.data.NabatatiBackupManager
import com.example.data.PlantEntity
import com.example.data.PlantItem
import com.example.data.PlantLibraryRepository
import com.example.data.PlantProblemEntry
import com.example.data.PlantProblemsRepository
import com.example.data.PlantRepository
import com.example.data.PlantTipEntity
import com.example.data.PlantTipsCatalog
import com.example.data.ReminderPreferences
import com.example.i18n.AppColorPalette
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.AppThemeMode
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.ui.components.DEFAULT_PAGE_SIZE
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "NabatatiViewModel"

data class HomeUiState(
    val isLoading: Boolean = true,
    val plants: List<PlantItem> = emptyList(),
    val tips: List<PlantTipEntity> = emptyList(),
    val reminderEnabled: Boolean = true,
    val weeklyCalendarReminderEnabled: Boolean = true,
    val climateSettings: ClimateSettings = ClimateSettings(),
    val appLanguage: AppLanguage = AppLanguage.EGYPTIAN_ARABIC,
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appColorPalette: AppColorPalette = AppColorPalette.NATURE_GREEN,
    val dynamicPlantTheme: Boolean = false,
    val libraryPlants: List<LibraryPlant> = emptyList(),
    val libraryImageAssets: Map<String, String> = emptyMap(),
    val libraryLoading: Boolean = true,
    val problems: List<PlantProblemEntry> = emptyList(),
    val problemsLoading: Boolean = true,
    val diagnosisHistory: List<DiagnosisHistoryEntity> = emptyList(),
    val identificationHistory: List<IdentificationHistoryEntity> = emptyList(),
    val lastBackupMillis: Long = 0L,
    val firstLaunchMillis: Long = 0L,
    val backupReminderDismissedAt: Long = 0L,
    val autoBackups: List<AutoBackupFileInfo> = emptyList(),
    val aiKeySource: AiKeySource = AiKeySource.NONE,
    val snackbarMessage: String? = null
) {
    val totalCount: Int get() = plants.size
    val needWaterTodayCount: Int get() = plants.count { it.needsWaterTodayOrOverdue }
    val healthyCount: Int get() = plants.count { !it.needsWaterTodayOrOverdue }
    val shouldShowBackupReminder: Boolean
        get() = !isLoading && NabatatiBackupManager.shouldShowMonthlyBackupReminder(
            plantCount = plants.size,
            firstLaunchMillis = firstLaunchMillis,
            lastBackupMillis = lastBackupMillis,
            dismissedAtMillis = backupReminderDismissedAt
        )
}

sealed interface IdentifyUiState {
    data object Idle : IdentifyUiState
    data class Loading(val photoUri: Uri, val statusHint: String? = null) : IdentifyUiState
    data class Success(val result: PlantIdentificationResult, val photoUri: Uri) : IdentifyUiState
    data class Error(val message: String, val photoUri: Uri?) : IdentifyUiState
}

sealed interface DiagnoseUiState {
    data object Idle : DiagnoseUiState
    data class Loading(val photoUri: Uri, val statusHint: String? = null) : DiagnoseUiState
    data class Success(val result: PlantDiagnosisResult, val photoUri: Uri) : DiagnoseUiState
    data class Error(val message: String, val photoUri: Uri?) : DiagnoseUiState
}

class NabatatiViewModel(
    application: Application,
    private val repository: PlantRepository,
    private val reminderPreferences: ReminderPreferences,
    private val identifierService: PlantIdentifierService,
    private val diseaseService: PlantDiseaseService,
    private val libraryRepository: PlantLibraryRepository,
    private val problemsRepository: PlantProblemsRepository,
    private val backupManager: NabatatiBackupManager
) : AndroidViewModel(application) {

    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val libraryFlow = MutableStateFlow<List<LibraryPlant>>(emptyList())
    private val libraryImageAssetsFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    private val libraryLoadingFlow = MutableStateFlow(true)
    private val problemsFlow = MutableStateFlow<List<PlantProblemEntry>>(emptyList())
    private val problemsLoadingFlow = MutableStateFlow(true)
    private val autoBackupsFlow = MutableStateFlow<List<AutoBackupFileInfo>>(emptyList())
    private val aiKeySourceFlow = MutableStateFlow(LocalAiKeyStore.getKeySource(application))

    private var identifyJob: Job? = null
    private var diagnoseJob: Job? = null

    private val _identifyState = MutableStateFlow<IdentifyUiState>(IdentifyUiState.Idle)
    val identifyState: StateFlow<IdentifyUiState> = _identifyState.asStateFlow()

    private val _diagnoseState = MutableStateFlow<DiagnoseUiState>(DiagnoseUiState.Idle)
    val diagnoseState: StateFlow<DiagnoseUiState> = _diagnoseState.asStateFlow()

    private val appearanceFlow = combine(
        reminderPreferences.appLanguage,
        reminderPreferences.appThemeMode,
        reminderPreferences.appColorPalette,
        reminderPreferences.dynamicPlantTheme
    ) { lang, theme, palette, dynamicPlant ->
        AppearanceSnapshot(lang, theme, palette, dynamicPlant)
    }

    private val backupMetaFlow = combine(
        reminderPreferences.lastBackupMillis,
        reminderPreferences.firstLaunchMillis,
        reminderPreferences.backupReminderDismissedAt,
        autoBackupsFlow
    ) { lastBackup, firstLaunch, dismissedAt, autos ->
        BackupMetaSnapshot(lastBackup, firstLaunch, dismissedAt, autos)
    }

    private val settingsTupleFlow = combine(
        reminderPreferences.isDailyReminderEnabled,
        reminderPreferences.isWeeklyCalendarReminderEnabled,
        reminderPreferences.climateSettings,
        appearanceFlow,
        backupMetaFlow
    ) { daily, weekly, climate, appearance, backupMeta ->
        SettingsSnapshot(daily, weekly, climate, appearance, backupMeta)
    }

    private val catalogLoadingFlow = combine(
        libraryLoadingFlow,
        problemsLoadingFlow
    ) { libraryLoading, problemsLoading ->
        CatalogLoadingSnapshot(libraryLoading, problemsLoading)
    }

    private val catalogsAndSnackbarFlow = combine(
        libraryFlow,
        libraryImageAssetsFlow,
        problemsFlow,
        aiKeySourceFlow,
        snackbarFlow,
        catalogLoadingFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val lib = values[0] as List<LibraryPlant>
        @Suppress("UNCHECKED_CAST")
        val imageAssets = values[1] as Map<String, String>
        @Suppress("UNCHECKED_CAST")
        val probs = values[2] as List<PlantProblemEntry>
        val keySource = values[3] as AiKeySource
        val snack = values[4] as String?
        val loading = values[5] as CatalogLoadingSnapshot
        CatalogsSnapshot(lib, imageAssets, probs, keySource, snack, loading)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observePlants(reminderPreferences.climateSettings),
        repository.observeAllTips(),
        settingsTupleFlow,
        repository.observeDiagnosisHistory(),
        repository.observeIdentificationHistory(),
        catalogsAndSnackbarFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val plants = values[0] as List<PlantItem>
        @Suppress("UNCHECKED_CAST")
        val tips = values[1] as List<PlantTipEntity>
        val settings = values[2] as SettingsSnapshot
        @Suppress("UNCHECKED_CAST")
        val diagHistory = values[3] as List<DiagnosisHistoryEntity>
        @Suppress("UNCHECKED_CAST")
        val identHistory = values[4] as List<IdentificationHistoryEntity>
        val catalogs = values[5] as CatalogsSnapshot

        HomeUiState(
            isLoading = false,
            plants = plants,
            tips = tips,
            reminderEnabled = settings.dailyEnabled,
            weeklyCalendarReminderEnabled = settings.weeklyEnabled,
            climateSettings = settings.climate,
            appLanguage = settings.appearance.language,
            appThemeMode = settings.appearance.themeMode,
            appColorPalette = settings.appearance.palette,
            dynamicPlantTheme = settings.appearance.dynamicPlantTheme,
            libraryPlants = catalogs.libraryPlants,
            libraryImageAssets = catalogs.libraryImageAssets,
            libraryLoading = catalogs.loading.libraryLoading,
            problems = catalogs.problems,
            problemsLoading = catalogs.loading.problemsLoading,
            diagnosisHistory = diagHistory,
            identificationHistory = identHistory,
            lastBackupMillis = settings.backupMeta.lastBackupMillis,
            firstLaunchMillis = settings.backupMeta.firstLaunchMillis,
            backupReminderDismissedAt = settings.backupMeta.dismissedAt,
            autoBackups = settings.backupMeta.autoBackups,
            aiKeySource = catalogs.aiKeySource,
            snackbarMessage = catalogs.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            runCatching {
                val plants = libraryRepository.getAllPlants()
                val imageMap = libraryRepository.getPlantImageAssetMap()
                plants to imageMap
            }
                .onSuccess { (plants, imageMap) ->
                    libraryImageAssetsFlow.value = imageMap
                    libraryFlow.value = plants
                }
                .onFailure { Log.e(TAG, "Failed loading offline plant library", it) }
            libraryLoadingFlow.value = false
        }
        viewModelScope.launch {
            runCatching { problemsRepository.getAllProblems() }
                .onSuccess { problemsFlow.value = it }
                .onFailure { Log.e(TAG, "Failed loading offline problems guide", it) }
            problemsLoadingFlow.value = false
        }
        refreshAutoBackups()
    }

    private data class AppearanceSnapshot(
        val language: AppLanguage,
        val themeMode: AppThemeMode,
        val palette: AppColorPalette,
        val dynamicPlantTheme: Boolean
    )

    private data class BackupMetaSnapshot(
        val lastBackupMillis: Long,
        val firstLaunchMillis: Long,
        val dismissedAt: Long,
        val autoBackups: List<AutoBackupFileInfo>
    )

    private data class SettingsSnapshot(
        val dailyEnabled: Boolean,
        val weeklyEnabled: Boolean,
        val climate: ClimateSettings,
        val appearance: AppearanceSnapshot,
        val backupMeta: BackupMetaSnapshot
    )

    private data class CatalogLoadingSnapshot(
        val libraryLoading: Boolean,
        val problemsLoading: Boolean
    )

    private data class CatalogsSnapshot(
        val libraryPlants: List<LibraryPlant>,
        val libraryImageAssets: Map<String, String>,
        val problems: List<PlantProblemEntry>,
        val aiKeySource: AiKeySource,
        val snackbarMessage: String?,
        val loading: CatalogLoadingSnapshot = CatalogLoadingSnapshot(true, true)
    )

    private fun currentStrings(): AppStrings =
        AppStrings.forLanguage(uiState.value.appLanguage)

    fun observeCareLogs(plantId: Long, limit: Int = DEFAULT_PAGE_SIZE): Flow<List<CareLogEntity>> =
        repository.observeCareLogs(plantId, limit)

    fun findMatchingTip(plantName: String, tips: List<PlantTipEntity>): PlantTipEntity? =
        PlantTipsCatalog.findBestMatch(plantName, tips)

    fun findLibraryMatchForPlant(plantName: String, libraryPlants: List<LibraryPlant>): LibraryPlant? {
        if (plantName.isBlank() || libraryPlants.isEmpty()) return null
        return PlantLibraryRepository.findBestMatchSync(libraryPlants, arabicName = plantName)
    }

    fun updateClimateSettings(settings: ClimateSettings) {
        viewModelScope.launch {
            reminderPreferences.updateClimateSettings(settings)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            reminderPreferences.setAppLanguage(language)
        }
    }

    fun setAppThemeMode(themeMode: AppThemeMode) {
        viewModelScope.launch {
            reminderPreferences.setAppThemeMode(themeMode)
        }
    }

    fun applyThemeSettings(
        themeMode: AppThemeMode,
        palette: AppColorPalette,
        dynamicPlantTheme: Boolean
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            reminderPreferences.setAppThemeMode(themeMode)
            reminderPreferences.setAppColorPalette(palette)
            reminderPreferences.setDynamicPlantTheme(dynamicPlantTheme)
            snackbarFlow.value = strings.themeAppliedSnackbar
        }
    }

    private fun stageHintFor(strings: AppStrings, stage: AiExecutionStage): String = when (stage) {
        AiExecutionStage.TRYING_LIGHT_MODEL -> strings.aiTryingLightModel
        AiExecutionStage.FALLBACK_STRONGER_MODEL -> strings.aiFallbackStrongerModel
    }

    fun identifyPlant(photoUri: Uri) {
        // Checked synchronously: reading the state inside the coroutine left a window
        // where two quick taps both started a full analysis (and both paid quota).
        if (identifyJob?.isActive == true) return
        identifyJob = viewModelScope.launch {
            val language = uiState.value.appLanguage
            val strings = AppStrings.forLanguage(language)
            _identifyState.value = IdentifyUiState.Loading(
                photoUri = photoUri,
                statusHint = strings.aiTryingLightModel
            )
            try {
                val climate = uiState.value.climateSettings
                val result = identifierService.identifyPlant(
                    imageUri = photoUri,
                    climate = climate,
                    language = language,
                    onStageChange = { stage, _ ->
                        _identifyState.value = IdentifyUiState.Loading(
                            photoUri = photoUri,
                            statusHint = stageHintFor(strings, stage)
                        )
                    }
                )
                if (result.isImageBlurryOrUnclear) {
                    _identifyState.value = IdentifyUiState.Error(
                        message = strings.aiErrorBlurryImage,
                        photoUri = photoUri
                    )
                } else if (!result.isPlant || result.arabicName.isBlank()) {
                    _identifyState.value = IdentifyUiState.Error(
                        message = strings.identifyNotAPlant,
                        photoUri = photoUri
                    )
                } else {
                    repository.saveIdentificationHistory(photoUri, result)
                    _identifyState.value = IdentifyUiState.Success(
                        result = result,
                        photoUri = photoUri
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Plant identification timed out: ${GeminiRetryHelper.redactSecrets(e.message)}")
                _identifyState.value = IdentifyUiState.Error(
                    message = GeminiRetryHelper.toLocalizedErrorMessage(strings, e),
                    photoUri = photoUri
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Plant identification failed: ${GeminiRetryHelper.redactSecrets(e.message)}")
                _identifyState.value = IdentifyUiState.Error(
                    message = GeminiRetryHelper.toLocalizedErrorMessage(strings, e),
                    photoUri = photoUri
                )
            }
        }
    }

    fun resetIdentifyState() {
        _identifyState.value = IdentifyUiState.Idle
    }

    fun diagnosePlant(photoUri: Uri, plantName: String = "") {
        if (diagnoseJob?.isActive == true) return
        diagnoseJob = viewModelScope.launch {
            val language = uiState.value.appLanguage
            val strings = AppStrings.forLanguage(language)
            _diagnoseState.value = DiagnoseUiState.Loading(
                photoUri = photoUri,
                statusHint = strings.aiTryingLightModel
            )
            try {
                val climate = uiState.value.climateSettings
                val result = diseaseService.diagnosePlant(
                    imageUri = photoUri,
                    climate = climate,
                    language = language,
                    plantName = plantName,
                    onStageChange = { stage, _ ->
                        _diagnoseState.value = DiagnoseUiState.Loading(
                            photoUri = photoUri,
                            statusHint = stageHintFor(strings, stage)
                        )
                    }
                )
                if (result.isImageBlurryOrUnclear) {
                    _diagnoseState.value = DiagnoseUiState.Error(
                        message = strings.aiErrorBlurryImage,
                        photoUri = photoUri
                    )
                } else if (!result.isPlantVisible || result.probableCause.isBlank()) {
                    _diagnoseState.value = DiagnoseUiState.Error(
                        message = strings.diagnoseNotClear,
                        photoUri = photoUri
                    )
                } else {
                    repository.saveDiagnosisHistory(photoUri, result)
                    _diagnoseState.value = DiagnoseUiState.Success(
                        result = result,
                        photoUri = photoUri
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Disease diagnosis timed out: ${GeminiRetryHelper.redactSecrets(e.message)}")
                _diagnoseState.value = DiagnoseUiState.Error(
                    message = GeminiRetryHelper.toLocalizedErrorMessage(strings, e),
                    photoUri = photoUri
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Disease diagnosis failed: ${GeminiRetryHelper.redactSecrets(e.message)}")
                _diagnoseState.value = DiagnoseUiState.Error(
                    message = GeminiRetryHelper.toLocalizedErrorMessage(strings, e),
                    photoUri = photoUri
                )
            }
        }
    }

    fun resetDiagnoseState() {
        _diagnoseState.value = DiagnoseUiState.Idle
    }

    fun savePersonalAiKey(rawKey: String) {
        val cleaned = LocalAiKeyStore.sanitizeCandidateKey(rawKey) ?: return
        LocalAiKeyStore.setLocalApiKey(getApplication(), cleaned)
        aiKeySourceFlow.value = LocalAiKeyStore.getKeySource(getApplication())
        snackbarFlow.value = currentStrings().settingsAiKeySavedSnackbar
    }

    fun clearPersonalAiKey() {
        LocalAiKeyStore.clearLocalApiKey(getApplication())
        aiKeySourceFlow.value = LocalAiKeyStore.getKeySource(getApplication())
        snackbarFlow.value = currentStrings().settingsAiKeyClearedSnackbar
    }

    fun saveDiagnosisToPlant(
        plant: PlantEntity,
        result: PlantDiagnosisResult,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            val differentialSummary = if (result.possibleCauses.isNotEmpty()) {
                result.possibleCauses.joinToString("\n") { item ->
                    "• ${item.cause} (${item.likelihoodPercent}%): ${item.reason}"
                }
            } else {
                ""
            }
            val causeDetails = buildString {
                if (result.confidenceLevel.isNotBlank()) {
                    append("${strings.labelConfidenceLevel}: ${result.confidenceLevel}\n")
                }
                append(result.probableCause)
                if (differentialSummary.isNotBlank()) {
                    append("\n\n${strings.labelDifferentialCauses}:\n$differentialSummary")
                }
                if (result.safetyPrecaution.isNotBlank()) {
                    append("\n\n${strings.labelSafetyPrecaution}: ${result.safetyPrecaution}")
                }
            }
            repository.saveDiagnosisToPlantLog(
                plantId = plant.id,
                issueTitle = result.issueTitle.ifBlank { strings.diagnoseDiseaseTitle },
                probableCause = causeDetails,
                treatmentSteps = result.treatmentSteps,
                preventionTip = result.preventionTip
            )
            snackbarFlow.value = strings.diagnosisSavedSnackbar(plant.name)
            onSaved()
        }
    }

    fun addPlantFromCalendar(entry: EgyptPlantingEntry) {
        viewModelScope.launch {
            val added = repository.addPlantFromCalendar(entry)
            ReminderScheduler.schedulePlantReminder(getApplication(), added)
            snackbarFlow.value = currentStrings().addedFromCalendarSnackbar(entry.name)
        }
    }

    fun addPlantFromLibrary(plant: LibraryPlant) {
        viewModelScope.launch {
            val state = uiState.value
            val season = state.climateSettings.activeSeason
            val seasonWaterDays = plant.wateringDays.forSeason(season)
            val plantDisplayName = plant.name.get(state.appLanguage)
            val added = repository.savePlant(
                editingId = null,
                name = plantDisplayName,
                wateringIntervalDays = seasonWaterDays,
                fertilizingIntervalDays = plant.fertilizingDays,
                pruningIntervalDays = plant.pruningDays,
                waterReminderEnabled = true,
                fertilizeReminderEnabled = false,
                pruneReminderEnabled = false,
                reminderHour = 8,
                reminderMinute = 0,
                selectedPhotoUri = null,
                existingPhotoPath = null,
                removePhoto = false
            )
            ReminderScheduler.schedulePlantReminder(getApplication(), added)
            snackbarFlow.value = currentStrings().addedFromCalendarSnackbar(plantDisplayName)
        }
    }

    fun markWatered(plant: PlantItem) {
        viewModelScope.launch {
            repository.markWatered(plant.entity.id)
            snackbarFlow.value = currentStrings().wateredSnackbar(plant.entity.name)
        }
    }

    fun markFertilized(plant: PlantItem) {
        viewModelScope.launch {
            repository.markFertilized(plant.entity.id)
            snackbarFlow.value = currentStrings().fertilizedSnackbar(plant.entity.name)
        }
    }

    fun markPruned(plant: PlantItem) {
        viewModelScope.launch {
            repository.markPruned(plant.entity.id)
            snackbarFlow.value = currentStrings().prunedSnackbar(plant.entity.name)
        }
    }

    fun updatePlantReminders(
        plantId: Long,
        waterEnabled: Boolean,
        fertilizeEnabled: Boolean,
        pruneEnabled: Boolean,
        hour: Int,
        minute: Int,
        wateringDays: Int,
        fertilizingDays: Int,
        pruningDays: Int
    ) {
        viewModelScope.launch {
            val updated = repository.updatePlantReminders(
                plantId = plantId,
                waterReminderEnabled = waterEnabled,
                fertilizeReminderEnabled = fertilizeEnabled,
                pruneReminderEnabled = pruneEnabled,
                reminderHour = hour,
                reminderMinute = minute,
                wateringIntervalDays = wateringDays,
                fertilizingIntervalDays = fertilizingDays,
                pruningIntervalDays = pruningDays
            )
            if (updated != null) {
                ReminderScheduler.schedulePlantReminder(getApplication(), updated)
            }
        }
    }

    fun savePlant(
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
        removePhoto: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val savedPlant = repository.savePlant(
                editingId = editingId,
                name = name,
                wateringIntervalDays = wateringIntervalDays,
                fertilizingIntervalDays = fertilizingIntervalDays,
                pruningIntervalDays = pruningIntervalDays,
                waterReminderEnabled = waterReminderEnabled,
                fertilizeReminderEnabled = fertilizeReminderEnabled,
                pruneReminderEnabled = pruneReminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                selectedPhotoUri = selectedPhotoUri,
                existingPhotoPath = existingPhotoPath,
                removePhoto = removePhoto
            )
            ReminderScheduler.schedulePlantReminder(getApplication(), savedPlant)
            onSaved()
        }
    }

    fun deletePlant(plant: PlantEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deletePlant(plant)
            ReminderScheduler.cancelPlantReminder(getApplication(), plant.id)
            onDeleted()
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            reminderPreferences.setDailyReminderEnabled(enabled)
            val app = getApplication<Application>()
            if (enabled) {
                ReminderScheduler.scheduleDaily8AmReminder(app, replaceExisting = true)
            } else {
                ReminderScheduler.cancelDailyReminder(app)
            }
        }
    }

    fun setWeeklyCalendarReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            reminderPreferences.setWeeklyCalendarReminderEnabled(enabled)
            val app = getApplication<Application>()
            if (enabled) {
                ReminderScheduler.scheduleWeeklyCalendarReminder(app, replaceExisting = true)
            } else {
                ReminderScheduler.cancelWeeklyCalendarReminder(app)
            }
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val duePlants = repository.getPlantsNeedingWaterToday(uiState.value.climateSettings)
            NotificationHelper.showWateringReminderNotification(
                context = getApplication(),
                plantsNeedingWater = duePlants,
                isPreview = true,
                language = uiState.value.appLanguage
            )
        }
    }

    // Backup & Restore operations (100% offline)
    fun refreshAutoBackups() {
        viewModelScope.launch {
            runCatching { backupManager.listAutoBackups() }
                .onSuccess { autoBackupsFlow.value = it }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val strings = currentStrings()
            backupManager.writeBackupToUri(uri)
                .onSuccess {
                    refreshAutoBackups()
                    snackbarFlow.value = strings.backupCreatedSnackbar
                }
                .onFailure { err ->
                    Log.e(TAG, "Backup export to URI failed", err)
                    snackbarFlow.value = strings.backupFailedSnackbar
                }
        }
    }

    fun createShareableBackup(onReady: (File) -> Unit) {
        viewModelScope.launch {
            val strings = currentStrings()
            backupManager.createShareableBackupFile()
                .onSuccess { file ->
                    refreshAutoBackups()
                    onReady(file)
                }
                .onFailure { err ->
                    Log.e(TAG, "Shareable backup creation failed", err)
                    snackbarFlow.value = strings.backupFailedSnackbar
                }
        }
    }

    fun inspectBackupUri(
        uri: Uri,
        onPreview: (BackupPreviewSummary) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            backupManager.readAndValidateUri(uri)
                .onSuccess { preview -> onPreview(preview) }
                .onFailure { err ->
                    Log.e(TAG, "Invalid backup file", err)
                    onError(strings.backupInvalidFileMessage)
                }
        }
    }

    fun inspectAutoBackupFile(
        file: File,
        onPreview: (BackupPreviewSummary) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            backupManager.readAndValidateFile(file)
                .onSuccess { preview -> onPreview(preview) }
                .onFailure { err ->
                    Log.e(TAG, "Invalid auto backup file", err)
                    onError(strings.backupInvalidFileMessage)
                }
        }
    }

    fun confirmRestoreBackup(
        preview: BackupPreviewSummary,
        mode: BackupRestoreMode,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            backupManager.restoreFromPreview(preview, mode)
                .onSuccess {
                    PlantTipsCatalog.clearMatchCache()
                    PlantLibraryRepository.clearMatchCache()
                    ReminderScheduler.rescheduleAll(getApplication())
                    refreshAutoBackups()
                    snackbarFlow.value = strings.backupRestoredSnackbar
                    onComplete()
                }
                .onFailure { err ->
                    Log.e(TAG, "Backup restore failed", err)
                    snackbarFlow.value = strings.backupFailedSnackbar
                }
        }
    }

    fun dismissBackupReminder() {
        viewModelScope.launch {
            reminderPreferences.dismissBackupReminderNow()
        }
    }

    // History management
    fun deleteDiagnosisHistoryItem(item: DiagnosisHistoryEntity) {
        viewModelScope.launch {
            repository.deleteDiagnosisHistory(item)
            snackbarFlow.value = currentStrings().historyDeletedSnackbar
        }
    }

    fun clearAllDiagnosisHistory() {
        viewModelScope.launch {
            repository.clearDiagnosisHistory()
            snackbarFlow.value = currentStrings().historyClearedSnackbar
        }
    }

    fun deleteIdentificationHistoryItem(item: IdentificationHistoryEntity) {
        viewModelScope.launch {
            repository.deleteIdentificationHistory(item)
            snackbarFlow.value = currentStrings().historyDeletedSnackbar
        }
    }

    fun clearAllIdentificationHistory() {
        viewModelScope.launch {
            repository.clearIdentificationHistory()
            snackbarFlow.value = currentStrings().historyClearedSnackbar
        }
    }

    fun clearAllCareLogs() {
        viewModelScope.launch {
            repository.clearAllCareLogs()
            snackbarFlow.value = currentStrings().historyClearedSnackbar
        }
    }

    fun showSnackbarMessage(message: String) {
        snackbarFlow.value = message
    }

    fun clearSnackbar() {
        snackbarFlow.value = null
    }

    class Factory(private val app: NabatatiApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val cacheDao = app.database.aiAnalysisCacheDao()
            return NabatatiViewModel(
                application = app,
                repository = app.plantRepository,
                reminderPreferences = app.reminderPreferences,
                identifierService = PlantIdentifierService(app, app.plantLibraryRepository, cacheDao),
                diseaseService = PlantDiseaseService(app, cacheDao),
                libraryRepository = app.plantLibraryRepository,
                problemsRepository = app.plantProblemsRepository,
                backupManager = app.backupManager
            ) as T
        }
    }
}
