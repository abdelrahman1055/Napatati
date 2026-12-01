package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.NabatatiApplication
import com.example.R
import com.example.ai.PlantDiagnosisResult
import com.example.ai.friendlyAiError
import com.example.data.DiagnosisHistoryStore
import com.example.ai.PlantDiseaseService
import com.example.ai.PlantIdentificationResult
import com.example.ai.PlantIdentifierService
import com.example.data.CareLogEntity
import com.example.data.ClimateSettings
import com.example.data.EgyptPlantingEntry
import com.example.data.PlantEntity
import com.example.data.PlantItem
import com.example.data.PlantRepository
import com.example.data.PlantTipEntity
import com.example.data.PlantTipsCatalog
import com.example.data.ReminderPreferences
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
    val climateSettings: ClimateSettings = ClimateSettings(),
    val snackbarMessage: String? = null
) {
    val totalCount: Int get() = plants.size
    val needWaterTodayCount: Int get() = plants.count { it.needsWaterTodayOrOverdue }
    val healthyCount: Int get() = plants.count { !it.needsWaterTodayOrOverdue }
}

sealed interface IdentifyUiState {
    data object Idle : IdentifyUiState
    data class Loading(val photoUri: Uri) : IdentifyUiState
    data class Success(val result: PlantIdentificationResult, val photoUri: Uri) : IdentifyUiState
    data class Error(val message: String, val photoUri: Uri?) : IdentifyUiState
}

sealed interface DiagnoseUiState {
    data object Idle : DiagnoseUiState
    data class Loading(val photoUri: Uri) : DiagnoseUiState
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

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observePlants(reminderPreferences.climateSettings),
        repository.observeAllTips(),
        reminderPreferences.isDailyReminderEnabled,
        reminderPreferences.climateSettings,
        snackbarFlow
    ) { plants, tips, reminderEnabled, climateSettings, snackbar ->
        HomeUiState(
            isLoading = false,
            plants = plants,
            tips = tips,
            reminderEnabled = reminderEnabled,
            climateSettings = climateSettings,
            snackbarMessage = snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun observeCareLogs(plantId: Long): Flow<List<CareLogEntity>> {
        return repository.observeCareLogs(plantId)
    }

    fun findMatchingTip(plantName: String, tips: List<PlantTipEntity>): PlantTipEntity? {
        return PlantTipsCatalog.findBestMatch(plantName, tips)
    }

    fun updateClimateSettings(settings: ClimateSettings) {
        viewModelScope.launch {
            reminderPreferences.updateClimateSettings(settings)
        }
    }

    fun identifyPlant(photoUri: Uri) {
        viewModelScope.launch {
            _identifyState.value = IdentifyUiState.Loading(photoUri)
            try {
                val climate = uiState.value.climateSettings
                val result = identifierService.identifyPlant(photoUri, climate)
                if (!result.isPlant || result.arabicName.isBlank()) {
                    _identifyState.value = IdentifyUiState.Error(
                        message = getApplication<Application>().getString(R.string.identify_not_a_plant),
                        photoUri = photoUri
                    )
                } else {
                    _identifyState.value = IdentifyUiState.Success(
                        result = result,
                        photoUri = photoUri
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Plant identification timed out", e)
                _identifyState.value = IdentifyUiState.Error(
                    message = getApplication<Application>().getString(R.string.identify_error_timeout),
                    photoUri = photoUri
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Plant identification failed", e)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                val fallback = getApplication<Application>().getString(R.string.identify_error_generic)
                _identifyState.value = IdentifyUiState.Error(
                    message = friendlyAiError(e),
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
            _diagnoseState.value = DiagnoseUiState.Loading(photoUri)
            try {
                val climate = uiState.value.climateSettings
                val result = diseaseService.diagnosePlant(photoUri, climate)
                if (!result.isPlantVisible || result.probableCause.isBlank()) {
                    _diagnoseState.value = DiagnoseUiState.Error(
                        message = getApplication<Application>().getString(R.string.diagnose_not_clear),
                        photoUri = photoUri
                    )
                } else {
                    runCatching { DiagnosisHistoryStore.get(getApplication()).add(photoUri, result) }
                    _diagnoseState.value = DiagnoseUiState.Success(
                        result = result,
                        photoUri = photoUri
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Disease diagnosis timed out", e)
                _diagnoseState.value = DiagnoseUiState.Error(
                    message = getApplication<Application>().getString(R.string.identify_error_timeout),
                    photoUri = photoUri
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Disease diagnosis failed", e)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                val fallback = getApplication<Application>().getString(R.string.identify_error_generic)
                _diagnoseState.value = DiagnoseUiState.Error(
                    message = friendlyAiError(e),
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
            repository.saveDiagnosisToPlantLog(
                plantId = plant.id,
                issueTitle = result.issueTitle.ifBlank { "تشخيص حالة النبتة" },
                probableCause = result.probableCause,
                treatmentSteps = result.treatmentSteps,
                preventionTip = result.preventionTip
            )
            snackbarFlow.value = getApplication<Application>().getString(
                R.string.diagnosis_saved_snackbar,
                plant.name
            )
            onSaved()
        }
    }

    fun addPlantFromCalendar(entry: EgyptPlantingEntry) {
        viewModelScope.launch {
            repository.addPlantFromCalendar(entry)
            snackbarFlow.value = getApplication<Application>().getString(
                R.string.added_from_calendar_snackbar,
                entry.name
            )
        }
    }

    fun markWatered(plant: PlantItem) {
        viewModelScope.launch {
            repository.markWatered(plant.entity.id)
            snackbarFlow.value = getApplication<Application>().getString(
                R.string.watered_snackbar,
                plant.entity.name
            )
        }
    }

    fun markFertilized(plant: PlantItem) {
        viewModelScope.launch {
            repository.markFertilized(plant.entity.id)
            snackbarFlow.value = getApplication<Application>().getString(
                R.string.fertilized_snackbar,
                plant.entity.name
            )
        }
    }

    fun savePlant(
        editingId: Long?,
        name: String,
        wateringIntervalDays: Int,
        fertilizingIntervalDays: Int,
        selectedPhotoUri: Uri?,
        existingPhotoPath: String?,
        removePhoto: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            repository.savePlant(
                editingId = editingId,
                name = name,
                wateringIntervalDays = wateringIntervalDays,
                fertilizingIntervalDays = fertilizingIntervalDays,
                selectedPhotoUri = selectedPhotoUri,
                existingPhotoPath = existingPhotoPath,
                removePhoto = removePhoto
            )
            onSaved()
        }
    }

    fun deletePlant(plant: PlantEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deletePlant(plant)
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

    fun sendTestNotification() {
        viewModelScope.launch {
            val duePlants = repository.getPlantsNeedingWaterToday(uiState.value.climateSettings)
            NotificationHelper.showWateringReminderNotification(
                context = getApplication(),
                plantsNeedingWater = duePlants,
                isPreview = true
            )
        }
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
