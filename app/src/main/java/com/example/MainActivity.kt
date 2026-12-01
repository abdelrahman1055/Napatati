package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.i18n.AppStrings
import com.example.notifications.NotificationHelper
import com.example.ui.AddEditPlantScreen
import com.example.ui.DiagnoseDiseaseScreen
import com.example.ui.DiagnosisHistoryScreen
import com.example.ui.EgyptCalendarScreen
import com.example.ui.HomeScreen
import com.example.ui.IdentificationHistoryScreen
import com.example.ui.IdentifyPlantScreen
import com.example.ui.NabatatiViewModel
import com.example.ui.PlantDetailScreen
import com.example.ui.PlantPrefill
import com.example.ui.SettingsScreen
import com.example.ui.components.ClimateSettingsDialog
import com.example.ui.components.PoliteNotificationPermissionDialog
import com.example.ui.components.ReminderSettingsDialog
import com.example.ui.theme.NabatatiTheme

private enum class AppTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    MY_PLANTS(
        selectedIcon = Icons.Rounded.Eco,
        unselectedIcon = Icons.Outlined.Eco,
        testTag = "nav_tab_my_plants"
    ),
    IDENTIFY(
        selectedIcon = Icons.Rounded.PhotoCamera,
        unselectedIcon = Icons.Outlined.PhotoCamera,
        testTag = "nav_tab_identify"
    ),
    DIAGNOSE(
        selectedIcon = Icons.Rounded.MedicalServices,
        unselectedIcon = Icons.Outlined.MedicalServices,
        testTag = "nav_tab_diagnose"
    ),
    CALENDAR(
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_calendar"
    ),
    SETTINGS(
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    );

    fun label(strings: AppStrings): String = when (this) {
        MY_PLANTS -> strings.navMyPlants
        IDENTIFY -> strings.navIdentify
        DIAGNOSE -> strings.navDiagnose
        CALENDAR -> strings.navCalendar
        SETTINGS -> strings.navSettings
    }
}

private sealed interface AppRoute {
    data class Tabs(val activeTab: AppTab = AppTab.MY_PLANTS) : AppRoute
    data class Detail(val plantId: Long) : AppRoute
    data class AddEdit(
        val editingPlantId: Long?,
        val prefill: PlantPrefill? = null
    ) : AppRoute
    data class DiagnoseForPlant(val plantId: Long) : AppRoute
    data class DiagnosisHistory(val returnToTab: AppTab = AppTab.DIAGNOSE) : AppRoute
    data class IdentificationHistory(val returnToTab: AppTab = AppTab.IDENTIFY) : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NabatatiAppRoot()
        }
    }
}

@Composable
private fun NabatatiAppRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as NabatatiApplication
    val viewModel: NabatatiViewModel = viewModel(factory = NabatatiViewModel.Factory(app))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NabatatiTheme(
        appLanguage = uiState.appLanguage,
        themeMode = uiState.appThemeMode
    ) {
        NabatatiAppContent(viewModel = viewModel, uiState = uiState)
    }
}

@Composable
private fun NabatatiAppContent(
    viewModel: NabatatiViewModel,
    uiState: com.example.ui.HomeUiState
) {
    val context = LocalContext.current
    val strings = com.example.i18n.LocalAppStrings.current
    val identifyState by viewModel.identifyState.collectAsStateWithLifecycle()
    val diagnoseState by viewModel.diagnoseState.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf<AppRoute>(AppRoute.Tabs()) }
    var showReminderDialog by rememberSaveable { mutableStateOf(false) }
    var showClimateDialog by rememberSaveable { mutableStateOf(false) }
    var showPolitePermissionDialog by rememberSaveable { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasNotificationPermission = granted
        }
    )

    val launchNativeNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = true
        }
    }

    val requestNotificationPermissionPolitely = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            showPolitePermissionDialog = true
        } else {
            hasNotificationPermission = true
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage, currentRoute) {
        val message = uiState.snackbarMessage
        if (message != null && currentRoute is AppRoute.Tabs) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    when (val route = currentRoute) {
        is AppRoute.Tabs -> {
            val activeTab = route.activeTab
            val switchTab: (AppTab) -> Unit = { newTab ->
                if (newTab != activeTab) {
                    if (newTab == AppTab.IDENTIFY) viewModel.resetIdentifyState()
                    if (newTab == AppTab.DIAGNOSE) viewModel.resetDiagnoseState()
                    currentRoute = AppRoute.Tabs(newTab)
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar {
                                AppTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val label = tab.label(strings)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { switchTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail {
                                AppTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val label = tab.label(strings)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { switchTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(text = label, maxLines = 1)
                                        },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (activeTab) {
                                AppTab.MY_PLANTS -> {
                                    HomeScreen(
                                        uiState = uiState,
                                        hasNotificationPermission = hasNotificationPermission,
                                        onRequestNotificationPermission = requestNotificationPermissionPolitely,
                                        onOpenReminderSettings = { showReminderDialog = true },
                                        onOpenClimateSettings = { showClimateDialog = true },
                                        onIdentifyPlantClick = { switchTab(AppTab.IDENTIFY) },
                                        onAddPlantClick = {
                                            currentRoute = AppRoute.AddEdit(editingPlantId = null)
                                        },
                                        onPlantClick = { plantId ->
                                            currentRoute = AppRoute.Detail(plantId)
                                        },
                                        onWateredClick = { plant -> viewModel.markWatered(plant) },
                                        onFertilizeClick = { plant -> viewModel.markFertilized(plant) }
                                    )
                                }

                                AppTab.IDENTIFY -> {
                                    IdentifyPlantScreen(
                                        identifyState = identifyState,
                                        historyCount = uiState.identificationHistory.size,
                                        showBackButton = false,
                                        onImageSelected = { uri -> viewModel.identifyPlant(uri) },
                                        onRetry = { uri -> viewModel.identifyPlant(uri) },
                                        onReset = { viewModel.resetIdentifyState() },
                                        onOpenHistory = {
                                            currentRoute = AppRoute.IdentificationHistory(AppTab.IDENTIFY)
                                        },
                                        onAddToMyPlants = { result, photoUri ->
                                            currentRoute = AppRoute.AddEdit(
                                                editingPlantId = null,
                                                prefill = PlantPrefill(
                                                    name = result.arabicName,
                                                    wateringIntervalDays = result.wateringIntervalDays,
                                                    fertilizingIntervalDays = result.fertilizingIntervalDays,
                                                    photoUri = photoUri
                                                )
                                            )
                                        },
                                        onBack = { switchTab(AppTab.MY_PLANTS) }
                                    )
                                }

                                AppTab.DIAGNOSE -> {
                                    DiagnoseDiseaseScreen(
                                        diagnoseState = diagnoseState,
                                        plants = uiState.plants,
                                        targetPlant = null,
                                        historyCount = uiState.diagnosisHistory.size,
                                        showBackButton = false,
                                        onImageSelected = { uri -> viewModel.diagnosePlant(uri) },
                                        onRetry = { uri -> viewModel.diagnosePlant(uri) },
                                        onReset = { viewModel.resetDiagnoseState() },
                                        onOpenHistory = {
                                            currentRoute = AppRoute.DiagnosisHistory(AppTab.DIAGNOSE)
                                        },
                                        onSaveToPlant = { chosenPlant, result ->
                                            viewModel.saveDiagnosisToPlant(chosenPlant, result) {
                                                viewModel.resetDiagnoseState()
                                                currentRoute = AppRoute.Detail(chosenPlant.id)
                                            }
                                        },
                                        onBack = { switchTab(AppTab.MY_PLANTS) }
                                    )
                                }

                                AppTab.CALENDAR -> {
                                    EgyptCalendarScreen(
                                        existingPlants = uiState.plants,
                                        onAddPlantFromCalendar = { entry ->
                                            viewModel.addPlantFromCalendar(entry)
                                        }
                                    )
                                }

                                AppTab.SETTINGS -> {
                                    SettingsScreen(
                                        uiState = uiState,
                                        hasNotificationPermission = hasNotificationPermission,
                                        onRequestNotificationPermission = requestNotificationPermissionPolitely,
                                        onToggleDailyReminder = { enabled ->
                                            if (enabled && !hasNotificationPermission) {
                                                requestNotificationPermissionPolitely()
                                            }
                                            viewModel.setReminderEnabled(enabled)
                                        },
                                        onToggleWeeklyCalendarReminder = { enabled ->
                                            if (enabled && !hasNotificationPermission) {
                                                requestNotificationPermissionPolitely()
                                            }
                                            viewModel.setWeeklyCalendarReminderEnabled(enabled)
                                        },
                                        onTestNotification = {
                                            if (!hasNotificationPermission) {
                                                requestNotificationPermissionPolitely()
                                            } else {
                                                viewModel.sendTestNotification()
                                            }
                                        },
                                        onSelectLanguage = { lang -> viewModel.setAppLanguage(lang) },
                                        onSelectTheme = { mode -> viewModel.setAppThemeMode(mode) },
                                        onOpenDiagnosisHistory = {
                                            currentRoute = AppRoute.DiagnosisHistory(AppTab.SETTINGS)
                                        },
                                        onOpenIdentificationHistory = {
                                            currentRoute = AppRoute.IdentificationHistory(AppTab.SETTINGS)
                                        },
                                        onClearDiagnosisHistory = { viewModel.clearAllDiagnosisHistory() },
                                        onClearIdentificationHistory = { viewModel.clearAllIdentificationHistory() },
                                        onClearAllCareLogs = { viewModel.clearAllCareLogs() },
                                        onShowMessage = { msg -> viewModel.showSnackbarMessage(msg) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        is AppRoute.Detail -> {
            val plant = uiState.plants.firstOrNull { it.entity.id == route.plantId }
            if (plant == null) {
                currentRoute = AppRoute.Tabs(AppTab.MY_PLANTS)
            } else {
                val careLogs by viewModel.observeCareLogs(plant.entity.id)
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val matchedTip = remember(plant.entity.name, uiState.tips) {
                    viewModel.findMatchingTip(plant.entity.name, uiState.tips)
                }

                PlantDetailScreen(
                    plant = plant,
                    careLogs = careLogs,
                    matchedTip = matchedTip,
                    snackbarMessage = uiState.snackbarMessage,
                    onBack = { currentRoute = AppRoute.Tabs(AppTab.MY_PLANTS) },
                    onEdit = { currentRoute = AppRoute.AddEdit(editingPlantId = plant.entity.id) },
                    onDelete = {
                        viewModel.deletePlant(plant.entity) {
                            currentRoute = AppRoute.Tabs(AppTab.MY_PLANTS)
                        }
                    },
                    onWatered = { viewModel.markWatered(plant) },
                    onFertilized = { viewModel.markFertilized(plant) },
                    onPruned = { viewModel.markPruned(plant) },
                    onUpdateReminders = { wEn, fEn, pEn, hr, min, wDays, fDays, pDays ->
                        viewModel.updatePlantReminders(
                            plantId = plant.entity.id,
                            waterEnabled = wEn,
                            fertilizeEnabled = fEn,
                            pruneEnabled = pEn,
                            hour = hr,
                            minute = min,
                            wateringDays = wDays,
                            fertilizingDays = fDays,
                            pruningDays = pDays
                        )
                    },
                    onDiagnosePlant = {
                        viewModel.resetDiagnoseState()
                        currentRoute = AppRoute.DiagnoseForPlant(plant.entity.id)
                    },
                    onSnackbarShown = { viewModel.clearSnackbar() }
                )
            }
        }

        is AppRoute.DiagnoseForPlant -> {
            val targetPlant = uiState.plants.firstOrNull { it.entity.id == route.plantId }?.entity
            DiagnoseDiseaseScreen(
                diagnoseState = diagnoseState,
                plants = uiState.plants,
                targetPlant = targetPlant,
                historyCount = uiState.diagnosisHistory.size,
                showBackButton = true,
                onImageSelected = { uri -> viewModel.diagnosePlant(uri) },
                onRetry = { uri -> viewModel.diagnosePlant(uri) },
                onReset = { viewModel.resetDiagnoseState() },
                onOpenHistory = {
                    currentRoute = AppRoute.DiagnosisHistory(AppTab.DIAGNOSE)
                },
                onSaveToPlant = { chosenPlant, result ->
                    viewModel.saveDiagnosisToPlant(chosenPlant, result) {
                        viewModel.resetDiagnoseState()
                        currentRoute = AppRoute.Detail(chosenPlant.id)
                    }
                },
                onBack = {
                    viewModel.resetDiagnoseState()
                    currentRoute = AppRoute.Detail(route.plantId)
                }
            )
        }

        is AppRoute.DiagnosisHistory -> {
            DiagnosisHistoryScreen(
                items = uiState.diagnosisHistory,
                onDeleteItem = { item -> viewModel.deleteDiagnosisHistoryItem(item) },
                onClearAll = { viewModel.clearAllDiagnosisHistory() },
                onBack = { currentRoute = AppRoute.Tabs(route.returnToTab) }
            )
        }

        is AppRoute.IdentificationHistory -> {
            IdentificationHistoryScreen(
                items = uiState.identificationHistory,
                onAddToMyPlants = { prefill ->
                    currentRoute = AppRoute.AddEdit(editingPlantId = null, prefill = prefill)
                },
                onDeleteItem = { item -> viewModel.deleteIdentificationHistoryItem(item) },
                onClearAll = { viewModel.clearAllIdentificationHistory() },
                onBack = { currentRoute = AppRoute.Tabs(route.returnToTab) }
            )
        }

        is AppRoute.AddEdit -> {
            val editingPlant = route.editingPlantId?.let { id ->
                uiState.plants.firstOrNull { it.entity.id == id }?.entity
            }
            AddEditPlantScreen(
                existingPlant = editingPlant,
                prefill = route.prefill,
                climateSettings = uiState.climateSettings,
                allTips = uiState.tips,
                onBack = {
                    currentRoute = if (route.editingPlantId != null) {
                        AppRoute.Detail(route.editingPlantId)
                    } else {
                        AppRoute.Tabs(AppTab.MY_PLANTS)
                    }
                },
                onSave = { editingId, name, wateringDays, fertilizingDays, pruningDays, wEn, fEn, pEn, hour, min, photoUri, existingPath, removePhoto ->
                    viewModel.savePlant(
                        editingId = editingId,
                        name = name,
                        wateringIntervalDays = wateringDays,
                        fertilizingIntervalDays = fertilizingDays,
                        pruningIntervalDays = pruningDays,
                        waterReminderEnabled = wEn,
                        fertilizeReminderEnabled = fEn,
                        pruneReminderEnabled = pEn,
                        reminderHour = hour,
                        reminderMinute = min,
                        selectedPhotoUri = photoUri,
                        existingPhotoPath = existingPath,
                        removePhoto = removePhoto
                    ) {
                        currentRoute = if (editingId != null) {
                            AppRoute.Detail(editingId)
                        } else {
                            AppRoute.Tabs(AppTab.MY_PLANTS)
                        }
                    }
                }
            )
        }
    }

    if (showReminderDialog) {
        ReminderSettingsDialog(
            reminderEnabled = uiState.reminderEnabled,
            weeklyCalendarReminderEnabled = uiState.weeklyCalendarReminderEnabled,
            onToggleReminder = { enabled ->
                if (enabled && !hasNotificationPermission) {
                    requestNotificationPermissionPolitely()
                }
                viewModel.setReminderEnabled(enabled)
            },
            onToggleWeeklyCalendar = { enabled ->
                if (enabled && !hasNotificationPermission) {
                    requestNotificationPermissionPolitely()
                }
                viewModel.setWeeklyCalendarReminderEnabled(enabled)
            },
            onTestNotification = {
                if (!hasNotificationPermission) {
                    requestNotificationPermissionPolitely()
                } else {
                    viewModel.sendTestNotification()
                }
            },
            onDismiss = { showReminderDialog = false }
        )
    }

    if (showClimateDialog) {
        ClimateSettingsDialog(
            climate = uiState.climateSettings,
            onUpdate = { updated -> viewModel.updateClimateSettings(updated) },
            onDismiss = { showClimateDialog = false }
        )
    }

    if (showPolitePermissionDialog) {
        PoliteNotificationPermissionDialog(
            onAllow = {
                showPolitePermissionDialog = false
                launchNativeNotificationPermission()
            },
            onDismiss = { showPolitePermissionDialog = false }
        )
    }
}
