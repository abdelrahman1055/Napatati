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
import com.example.ai.GeminiRetryHelper
import com.example.ai.PlantDiagnosisResult
import com.example.ai.PlantDiseaseService
import com.example.ai.PlantIdentificationResult
import com.example.ai.PlantIdentifierService
import com.example.data.CareLogEntity
import com.example.data.ClimateSettings
import com.example.data.DiagnosisHistoryEntity
import com.example.data.EgyptPlantingEntry
import com.example.data.IdentificationHistoryEntity
import com.example.data.PlantEntity
import com.example.data.PlantItem
import com.example.data.PlantRepository
import com.example.data.PlantTipEntity
import com.example.data.PlantTipsCatalog
import com.example.data.ReminderPreferences
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.AppThemeMode
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val diagnosisHistory: List<DiagnosisHistoryEntity> = emptyList(),
    val identificationHistory: List<IdentificationHistoryEntity> = emptyList(),
    val snackbarMessage: String? = null
) {
    val totalCount: Int get() = plants.size
    val needWaterTodayCount: Int get() = plants.count { it.needsWaterTodayOrOverdue }
    val healthyCount: Int get() = plants.count { !it.needsWaterTodayOrOverdue }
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
    private val diseaseService: PlantDiseaseService
) : AndroidViewModel(application) {

    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val _identifyState = MutableStateFlow<IdentifyUiState>(IdentifyUiState.Idle)
    val identifyState: StateFlow<IdentifyUiState> = _identifyState.asStateFlow()

    private val _diagnoseState = MutableStateFlow<DiagnoseUiState>(DiagnoseUiState.Idle)
    val diagnoseState: StateFlow<DiagnoseUiState> = _diagnoseState.asStateFlow()

    private val settingsTupleFlow = combine(
        reminderPreferences.isDailyReminderEnabled,
        reminderPreferences.isWeeklyCalendarReminderEnabled,
        reminderPreferences.climateSettings,
        reminderPreferences.appLanguage,
        reminderPreferences.appThemeMode
    ) { daily, weekly, climate, lang, theme ->
        SettingsSnapshot(daily, weekly, climate, lang, theme)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observePlants(reminderPreferences.climateSettings),
        repository.observeAllTips(),
        settingsTupleFlow,
        repository.observeDiagnosisHistory(),
        repository.observeIdentificationHistory(),
        snackbarFlow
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
        val snackbar = values[5] as String?

        HomeUiState(
            isLoading = false,
            plants = plants,
            tips = tips,
            reminderEnabled = settings.dailyEnabled,
            weeklyCalendarReminderEnabled = settings.weeklyEnabled,
            climateSettings = settings.climate,
            appLanguage = settings.language,
            appThemeMode = settings.theme,
            diagnosisHistory = diagHistory,
            identificationHistory = identHistory,
            snackbarMessage = snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    private data class SettingsSnapshot(
        val dailyEnabled: Boolean,
        val weeklyEnabled: Boolean,
        val climate: ClimateSettings,
        val language: AppLanguage,
        val theme: AppThemeMode
    )

    private fun currentStrings(): AppStrings =
        AppStrings.forLanguage(uiState.value.appLanguage)

    fun observeCareLogs(plantId: Long): Flow<List<CareLogEntity>> =
        repository.observeCareLogs(plantId)

    fun findMatchingTip(plantName: String, tips: List<PlantTipEntity>): PlantTipEntity? =
        PlantTipsCatalog.findBestMatch(plantName, tips)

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

    private fun stageHintFor(strings: AppStrings, stage: AiExecutionStage, attempt: Int): String? {
        return when (stage) {
            AiExecutionStage.PRIMARY_INITIAL -> null
            AiExecutionStage.RETRYING_HIGH_DEMAND -> strings.aiRetryingHighDemand(attempt)
            AiExecutionStage.FALLBACK_LIGHTER_MODEL -> strings.aiFallbackLighterModel
        }
    }

    fun identifyPlant(photoUri: Uri) {
        viewModelScope.launch {
            val language = uiState.value.appLanguage
            val strings = AppStrings.forLanguage(language)
            _identifyState.value = IdentifyUiState.Loading(photoUri)
            try {
                val climate = uiState.value.climateSettings
                val result = identifierService.identifyPlant(
                    imageUri = photoUri,
                    climate = climate,
                    language = language,
                    onStageChange = { stage, attempt ->
                        _identifyState.value = IdentifyUiState.Loading(
                            photoUri = photoUri,
                            statusHint = stageHintFor(strings, stage, attempt)
                        )
                    }
                )
                if (!result.isPlant || result.arabicName.isBlank()) {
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
                Log.e(TAG, "Plant identification timed out", e)
                _identifyState.value = IdentifyUiState.Error(
                    message = GeminiRetryHelper.toLocalizedErrorMessage(strings, e),
                    photoUri = photoUri
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Plant identification failed", e)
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

    fun diagnosePlant(photoUri: Uri) {
        viewModelScope.launch {
            val language = uiState.value.appLanguage
            val strings = AppStrings.forLanguage(language)
            _diagnoseState.value = DiagnoseUiState.Loading(photoUri)
            try {
                val climate = uiState.value.climateSettings
                val result = diseaseService.diagnosePlant(
                    imageUri = photoUri,
                    climate = climate,
                    language = language,
                    onStageChange = { stage, attempt ->
                        _diagnoseState.value = DiagnoseUiState.Loading(
                            photoUri = photoUri,
                            statusHint = stageHintFor(strings, stage, attempt)
                        )
                    }
                )
                if (!result.isPlantVisible || result.probableCause.isBlank()) {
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
                Log.e(TAG, "Disease diagnosis timed out", e)
                _diagnoseState.value = DiagnoseUiState.Error(
                    message = GeminiRetryHelper.toLocalizedErrorMessage(strings, e),
                    photoUri = photoUri
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Disease diagnosis failed", e)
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

    fun saveDiagnosisToPlant(
        plant: PlantEntity,
        result: PlantDiagnosisResult,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            repository.saveDiagnosisToPlantLog(
                plantId = plant.id,
                issueTitle = result.issueTitle.ifBlank { strings.diagnoseDiseaseTitle },
                probableCause = result.probableCause,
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
            return NabatatiViewModel(
                application = app,
                repository = app.plantRepository,
                reminderPreferences = app.reminderPreferences,
                identifierService = PlantIdentifierService(app),
                diseaseService = PlantDiseaseService(app)
            ) as T
        }
    }
}
