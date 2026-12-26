package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CareLogEntity
import com.example.data.PlantProblemsRepository
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.notifications.NotificationHelper
import com.example.ui.AddEditPlantScreen
import com.example.ui.DiagnoseDiseaseScreen
import com.example.ui.DiagnosisHistoryScreen
import com.example.ui.EgyptCalendarScreen
import com.example.ui.components.DEFAULT_PAGE_SIZE
import com.example.ui.components.nextPageCount
import com.example.ui.HomeScreen
import com.example.ui.HomeUiState
import com.example.ui.IdentificationHistoryScreen
import com.example.ui.IdentifyPlantScreen
import com.example.ui.NabatatiViewModel
import com.example.ui.PlantDetailScreen
import com.example.ui.PlantLibraryScreen
import com.example.ui.PlantPrefill
import com.example.ui.ProblemsGuideScreen
import com.example.ui.SettingsScreen
import com.example.ui.ThemeSettingsScreen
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
    LIBRARY(
        selectedIcon = Icons.Rounded.LocalFlorist,
        unselectedIcon = Icons.Outlined.LocalFlorist,
        testTag = "nav_tab_library"
    ),
    PROBLEMS(
        selectedIcon = Icons.AutoMirrored.Rounded.Help,
        unselectedIcon = Icons.AutoMirrored.Outlined.HelpOutline,
        testTag = "nav_tab_problems"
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
        LIBRARY -> strings.navLibrary
        PROBLEMS -> strings.navProblems
        IDENTIFY -> strings.navIdentify
        DIAGNOSE -> strings.navDiagnose
        CALENDAR -> strings.navCalendar
        SETTINGS -> strings.navSettings
    }
}

private sealed interface AppRoute {
    data class Tabs(
        val activeTab: AppTab = AppTab.MY_PLANTS,
        val initialProblemId: String? = null
    ) : AppRoute
    data class Detail(val plantId: Long) : AppRoute
    data class AddEdit(
        val editingPlantId: Long?,
        val prefill: PlantPrefill? = null
    ) : AppRoute
    data class DiagnoseForPlant(val plantId: Long) : AppRoute
    data class ProblemsForPlant(
        val plantName: String,
        val returnToPlantId: Long? = null,
        val returnToTab: AppTab = AppTab.LIBRARY,
        val initialProblemId: String? = null
    ) : AppRoute
    data class DiagnosisHistory(val returnToTab: AppTab = AppTab.DIAGNOSE) : AppRoute
    data class IdentificationHistory(val returnToTab: AppTab = AppTab.IDENTIFY) : AppRoute
    data object ThemeSettings : AppRoute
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

    var currentRoute by remember { mutableStateOf<AppRoute>(AppRoute.Tabs()) }

    val dynamicAccent = remember(
        uiState.dynamicPlantTheme,
        currentRoute,
        uiState.plants,
        uiState.libraryPlants
    ) {
        if (!uiState.dynamicPlantTheme) {
            null
        } else {
            val route = currentRoute
            val activePlantName = if (route is AppRoute.Detail) {
                uiState.plants.firstOrNull { it.entity.id == route.plantId }?.entity?.name
            } else {
                uiState.plants.firstOrNull()?.entity?.name
            }
            val match = activePlantName?.let {
                viewModel.findLibraryMatchForPlant(it, uiState.libraryPlants)
            }
            match?.let { Color(it.dominantColorHex) }
        }
    }

    NabatatiTheme(
        appLanguage = uiState.appLanguage,
        themeMode = uiState.appThemeMode,
        colorPalette = uiState.appColorPalette,
        dynamicPlantAccent = dynamicAccent
    ) {
        NabatatiAppContent(
            viewModel = viewModel,
            uiState = uiState,
            currentRoute = currentRoute,
            onNavigate = { currentRoute = it }
        )
    }
}

@Composable
private fun NabatatiAppContent(
    viewModel: NabatatiViewModel,
    uiState: HomeUiState,
    currentRoute: AppRoute,
    onNavigate: (AppRoute) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val identifyState by viewModel.identifyState.collectAsStateWithLifecycle()
    val diagnoseState by viewModel.diagnoseState.collectAsStateWithLifecycle()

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
                    onNavigate(AppRoute.Tabs(newTab))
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
                            ScrollableBottomNavBar(
                                activeTab = activeTab,
                                strings = strings,
                                onSelectTab = switchTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                modifier = Modifier.verticalScroll(rememberScrollState())
                            ) {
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
                                            onNavigate(AppRoute.AddEdit(editingPlantId = null))
                                        },
                                        onPlantClick = { plantId ->
                                            onNavigate(AppRoute.Detail(plantId))
                                        },
                                        onWateredClick = { plant -> viewModel.markWatered(plant) },
                                        onFertilizeClick = { plant -> viewModel.markFertilized(plant) },
                                        onOpenBackupSettings = { switchTab(AppTab.SETTINGS) },
                                        onDismissBackupReminder = { viewModel.dismissBackupReminder() }
                                    )
                                }

                                AppTab.LIBRARY -> {
                                    PlantLibraryScreen(
                                        plants = uiState.libraryPlants,
                                        imageAssetMap = uiState.libraryImageAssets,
                                        isLoading = uiState.libraryLoading,
                                        currentSeason = uiState.climateSettings.activeSeason,
                                        onAddPlantFromLibrary = { libPlant ->
                                            viewModel.addPlantFromLibrary(libPlant)
                                        },
                                        onOpenProblemsForPlant = { plantName ->
                                            onNavigate(
                                                AppRoute.ProblemsForPlant(
                                                    plantName = plantName,
                                                    returnToPlantId = null,
                                                    returnToTab = AppTab.LIBRARY
                                                )
                                            )
                                        },
                                        onBack = { switchTab(AppTab.MY_PLANTS) }
                                    )
                                }

                                AppTab.PROBLEMS -> {
                                    ProblemsGuideScreen(
                                        problems = uiState.problems,
                                        initialPlantFilter = null,
                                        initialProblemId = route.initialProblemId,
                                        showBackButton = false,
                                        isLoading = uiState.problemsLoading,
                                        onClearPlantFilter = {},
                                        onConsumeInitialProblem = {
                                            onNavigate(route.copy(initialProblemId = null))
                                        },
                                        onOpenAiDiagnose = { switchTab(AppTab.DIAGNOSE) },
                                        onBack = { switchTab(AppTab.MY_PLANTS) }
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
                                            onNavigate(AppRoute.IdentificationHistory(AppTab.IDENTIFY))
                                        },
                                        onAddToMyPlants = { result, photoUri ->
                                            onNavigate(
                                                AppRoute.AddEdit(
                                                    editingPlantId = null,
                                                    prefill = PlantPrefill(
                                                        name = result.arabicName,
                                                        wateringIntervalDays = result.wateringIntervalDays,
                                                        fertilizingIntervalDays = result.fertilizingIntervalDays,
                                                        photoUri = photoUri
                                                    )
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
                                            onNavigate(AppRoute.DiagnosisHistory(AppTab.DIAGNOSE))
                                        },
                                        onSaveToPlant = { chosenPlant, result ->
                                            viewModel.saveDiagnosisToPlant(chosenPlant, result) {
                                                viewModel.resetDiagnoseState()
                                                onNavigate(AppRoute.Detail(chosenPlant.id))
                                            }
                                        },
                                        onOpenOfflineProblems = { switchTab(AppTab.PROBLEMS) },
                                        onOpenMatchingGuide = { result ->
                                            val matched = PlantProblemsRepository.findBestMatchForDiagnosis(
                                                problems = uiState.problems,
                                                issueTitle = result.issueTitle,
                                                probableCause = result.probableCause,
                                                treatmentSteps = result.treatmentSteps
                                            )
                                            onNavigate(
                                                AppRoute.Tabs(
                                                    activeTab = AppTab.PROBLEMS,
                                                    initialProblemId = matched?.id
                                                )
                                            )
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
                                        onOpenThemeSettings = { onNavigate(AppRoute.ThemeSettings) },
                                        onExportBackupToUri = { uri -> viewModel.exportBackupToUri(uri) },
                                        onCreateShareBackup = { onReady -> viewModel.createShareableBackup(onReady) },
                                        onInspectBackupUri = { uri, onPreview, onError ->
                                            viewModel.inspectBackupUri(uri, onPreview, onError)
                                        },
                                        onInspectAutoBackupFile = { file, onPreview, onError ->
                                            viewModel.inspectAutoBackupFile(file, onPreview, onError)
                                        },
                                        onConfirmRestoreBackup = { preview, mode ->
                                            viewModel.confirmRestoreBackup(preview, mode)
                                        },
                                        onOpenDiagnosisHistory = {
                                            onNavigate(AppRoute.DiagnosisHistory(AppTab.SETTINGS))
                                        },
                                        onOpenIdentificationHistory = {
                                            onNavigate(AppRoute.IdentificationHistory(AppTab.SETTINGS))
                                        },
                                        onClearDiagnosisHistory = { viewModel.clearAllDiagnosisHistory() },
                                        onClearIdentificationHistory = { viewModel.clearAllIdentificationHistory() },
                                        onClearAllCareLogs = { viewModel.clearAllCareLogs() },
                                        onSavePersonalAiKey = { key -> viewModel.savePersonalAiKey(key) },
                                        onClearPersonalAiKey = { viewModel.clearPersonalAiKey() },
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
                onNavigate(AppRoute.Tabs(AppTab.MY_PLANTS))
            } else {
                // One query per (plant, page size): the previous code built a new Flow on
                // every recomposition, so the Room query restarted each time the screen
                // redrew. The limit grows only when he asks for more.
                var careLogsLimit by remember(plant.entity.id) { mutableIntStateOf(DEFAULT_PAGE_SIZE) }
                val careLogsFlow = remember(plant.entity.id, careLogsLimit) {
                    viewModel.observeCareLogs(plant.entity.id, careLogsLimit)
                }
                val careLogsState: State<List<CareLogEntity>?> = careLogsFlow
                    .collectAsStateWithLifecycle<List<CareLogEntity>?>(initialValue = null)
                val careLogs = careLogsState.value
                val matchedTip = remember(plant.entity.name, uiState.tips) {
                    viewModel.findMatchingTip(plant.entity.name, uiState.tips)
                }

                PlantDetailScreen(
                    plant = plant,
                    careLogs = careLogs ?: emptyList(),
                    matchedTip = matchedTip,
                    snackbarMessage = uiState.snackbarMessage,
                    onBack = { onNavigate(AppRoute.Tabs(AppTab.MY_PLANTS)) },
                    onEdit = { onNavigate(AppRoute.AddEdit(editingPlantId = plant.entity.id)) },
                    onDelete = {
                        viewModel.deletePlant(plant.entity) {
                            onNavigate(AppRoute.Tabs(AppTab.MY_PLANTS))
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
                        onNavigate(AppRoute.DiagnoseForPlant(plant.entity.id))
                    },
                    onOpenCommonProblems = { plantName ->
                        onNavigate(
                            AppRoute.ProblemsForPlant(
                                plantName = plantName,
                                returnToPlantId = plant.entity.id
                            )
                        )
                    },
                    onSnackbarShown = { viewModel.clearSnackbar() },
                    logsLoading = careLogs == null,
                    hasMoreLogs = (careLogs?.size ?: 0) >= careLogsLimit,
                    onLoadMoreLogs = { careLogsLimit = nextPageCount(careLogsLimit) }
                )
            }
        }

        is AppRoute.ProblemsForPlant -> {
            ProblemsGuideScreen(
                problems = uiState.problems,
                initialPlantFilter = route.plantName,
                initialProblemId = route.initialProblemId,
                showBackButton = true,
                isLoading = uiState.problemsLoading,
                onClearPlantFilter = {},
                onConsumeInitialProblem = {
                    onNavigate(route.copy(initialProblemId = null))
                },
                onOpenAiDiagnose = {
                    if (route.returnToPlantId != null) {
                        viewModel.resetDiagnoseState()
                        onNavigate(AppRoute.DiagnoseForPlant(route.returnToPlantId))
                    } else {
                        onNavigate(AppRoute.Tabs(AppTab.DIAGNOSE))
                    }
                },
                onBack = {
                    if (route.returnToPlantId != null) {
                        onNavigate(AppRoute.Detail(route.returnToPlantId))
                    } else {
                        onNavigate(AppRoute.Tabs(route.returnToTab))
                    }
                }
            )
        }

        is AppRoute.ThemeSettings -> {
            ThemeSettingsScreen(
                currentThemeMode = uiState.appThemeMode,
                currentPalette = uiState.appColorPalette,
                currentDynamicPlantTheme = uiState.dynamicPlantTheme,
                onApply = { mode, palette, dynamicPlant ->
                    viewModel.applyThemeSettings(mode, palette, dynamicPlant)
                },
                onBack = { onNavigate(AppRoute.Tabs(AppTab.SETTINGS)) }
            )
        }

        is AppRoute.DiagnoseForPlant -> {
            val targetPlant = uiState.plants.firstOrNull { it.entity.id == route.plantId }?.entity
            DiagnoseDiseaseScreen(
                diagnoseState = diagnoseState,
                plants = uiState.plants,
                targetPlant = targetPlant,
                historyCount = uiState.diagnosisHistory.size,
                showBackButton = true,
                onImageSelected = { uri -> viewModel.diagnosePlant(uri, targetPlant?.name.orEmpty()) },
                onRetry = { uri -> viewModel.diagnosePlant(uri, targetPlant?.name.orEmpty()) },
                onReset = { viewModel.resetDiagnoseState() },
                onOpenHistory = {
                    onNavigate(AppRoute.DiagnosisHistory(AppTab.DIAGNOSE))
                },
                onSaveToPlant = { chosenPlant, result ->
                    viewModel.saveDiagnosisToPlant(chosenPlant, result) {
                        viewModel.resetDiagnoseState()
                        onNavigate(AppRoute.Detail(chosenPlant.id))
                    }
                },
                onOpenOfflineProblems = {
                    onNavigate(
                        AppRoute.ProblemsForPlant(
                            plantName = targetPlant?.name.orEmpty(),
                            returnToPlantId = route.plantId
                        )
                    )
                },
                onOpenMatchingGuide = { result ->
                    val matched = PlantProblemsRepository.findBestMatchForDiagnosis(
                        problems = uiState.problems,
                        issueTitle = result.issueTitle,
                        probableCause = result.probableCause,
                        treatmentSteps = result.treatmentSteps
                    )
                    onNavigate(
                        AppRoute.ProblemsForPlant(
                            plantName = "",
                            returnToPlantId = route.plantId,
                            initialProblemId = matched?.id
                        )
                    )
                },
                onBack = {
                    viewModel.resetDiagnoseState()
                    onNavigate(AppRoute.Detail(route.plantId))
                }
            )
        }

        is AppRoute.DiagnosisHistory -> {
            DiagnosisHistoryScreen(
                items = uiState.diagnosisHistory,
                onDeleteItem = { item -> viewModel.deleteDiagnosisHistoryItem(item) },
                onClearAll = { viewModel.clearAllDiagnosisHistory() },
                onBack = { onNavigate(AppRoute.Tabs(route.returnToTab)) },
                isLoading = uiState.isLoading
            )
        }

        is AppRoute.IdentificationHistory -> {
            IdentificationHistoryScreen(
                items = uiState.identificationHistory,
                onAddToMyPlants = { prefill ->
                    onNavigate(AppRoute.AddEdit(editingPlantId = null, prefill = prefill))
                },
                onDeleteItem = { item -> viewModel.deleteIdentificationHistoryItem(item) },
                onClearAll = { viewModel.clearAllIdentificationHistory() },
                onBack = { onNavigate(AppRoute.Tabs(route.returnToTab)) },
                isLoading = uiState.isLoading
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
                    if (route.editingPlantId != null) {
                        onNavigate(AppRoute.Detail(route.editingPlantId))
                    } else {
                        onNavigate(AppRoute.Tabs(AppTab.MY_PLANTS))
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
                        if (editingId != null) {
                            onNavigate(AppRoute.Detail(editingId))
                        } else {
                            onNavigate(AppRoute.Tabs(AppTab.MY_PLANTS))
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

@Composable
private fun ScrollableBottomNavBar(
    activeTab: AppTab,
    strings: AppStrings,
    onSelectTab: (AppTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val label = tab.label(strings)
                Column(
                    modifier = Modifier
                        .widthIn(min = 66.dp)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.secondaryContainer
                                else Color.Transparent
                            )
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = label,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
