package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf

data class LibraryStrings(
    val libraryTitle: String,
    val librarySubtitle: (Int) -> String,
    val librarySearchHint: String,
    val libraryCatAll: String,
    val libraryCatOrnamental: String,
    val libraryCatVegetables: String,
    val libraryCatHerbs: String,
    val libraryCatFruits: String,
    val libraryCatSucculents: String,
    val libraryCatRoses: String,
    val libraryFilterNeedsSun: String,
    val libraryFilterLowWater: String,
    val libraryAddPlantButton: String,
    val librarySeasonalWaterLabel: String,
    val libraryQuickTipLabel: String,
    val libraryEmptyResults: String
)

data class ProblemsStrings(
    val problemsTitle: String,
    val problemsSubtitle: String,
    val problemsSearchHint: String,
    val problemsOfflineNotice: String,
    val problemsGoToAiDiagnose: String,
    val problemsWizardButton: String,
    val problemsWizardTitle: String,
    val problemsWizardSubtitle: String,
    val problemsWizardStep: (Int, Int) -> String,
    val problemsWizardShowResults: String,
    val problemsWizardReset: String,
    val problemsWizardResultsTitle: String,
    val problemsCatAll: String,
    val problemsCatLeaves: String,
    val problemsCatRootsSoil: String,
    val problemsCatStems: String,
    val problemsCatPests: String,
    val problemsCatGrowth: String,
    val problemsCatEnvironment: String,
    val problemsSymptomsLabel: String,
    val problemsCausesRanked: String,
    val problemsVerifyChecklist: String,
    val problemsYes: String,
    val problemsNo: String,
    val problemsMatchedYesCount: (Int, Int) -> String,
    val problemsTreatmentSteps: String,
    val problemsPrevention: String,
    val problemsWhenSpecialist: String,
    val problemsFilteredForPlant: (String) -> String,
    val problemsShowAllLink: String,
    val diagnoseViewGuideButton: String
)

data class CalendarStrings(
    val egyptCalendarTitle: String,
    val egyptCalendarSubtitle: String,
    val currentMonthBadge: String,
    val suitableNowBadge: String,
    val alreadyInGardenBadge: String,
    val addFromCalendarButton: String,
    val addedFromCalendarSnackbar: (String) -> String,
    val calendarMonthlyGridTitle: String,
    val calendarActivityAll: String,
    val calendarActivityPlant: String,
    val calendarActivityPrune: String,
    val calendarActivityFertilize: String,
    val calendarActivityHarvest: String,
    val calendarCatAll: String,
    val calendarCatVegetables: String,
    val calendarCatFruits: String,
    val calendarCatOrnamentals: String,
    val calendarCatHerbs: String,
    val calendarSeasonAll: String,
    val calendarSeasonSpring: String,
    val calendarSeasonSummer: String,
    val calendarSeasonAutumn: String,
    val calendarSeasonWinter: String,
    val calendarLegendWater: String,
    val calendarLegendFertilize: String,
    val calendarLegendPrune: String,
    val calendarLegendPlant: String,
    val calendarDayDetailsTitle: (Int, String) -> String,
    val calendarNoTasksOnDay: String,
    val labelPlantingWindow: String,
    val labelPlantingMethod: String,
    val labelSeedDepth: String,
    val labelGerminationTime: String,
    val labelSpacing: String,
    val labelGrowthDuration: String,
    val labelCommonPests: String
)

data class ThemeAppearanceStrings(
    val settingsThemeSection: String,
    val openThemeScreenButton: String,
    val themeScreenTitle: String,
    val themeModeTitle: String,
    val themePaletteTitle: String,
    val themePreviewTitle: String,
    val themePreviewPlantName: String,
    val themePreviewWaterStatus: String,
    val themeApplyButton: String,
    val themeAppliedSnackbar: String,
    val themeDynamicPlantTitle: String,
    val themeDynamicPlantDesc: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val paletteNatureGreen: String,
    val paletteOceanBlue: String,
    val paletteRoyalPurple: String,
    val paletteSunsetOrange: String,
    val paletteBlossomPink: String,
    val paletteCalmGray: String
)

data class BackupStrings(
    val backupSectionTitle: String,
    val backupSectionDesc: String,
    val backupSaveButton: String,
    val backupShareButton: String,
    val backupRestoreButton: String,
    val backupSaveToDeviceOption: String,
    val backupLastDateLabel: (String) -> String,
    val backupNeverLabel: String,
    val backupAutoInfoLabel: (Int) -> String,
    val backupAutoRestoreButton: String,
    val backupAutoRestoreTitle: String,
    val backupReminderBanner: String,
    val backupReminderAction: String,
    val backupCreatedSnackbar: String,
    val backupFailedSnackbar: String,
    val backupInvalidFileTitle: String,
    val backupInvalidFileMessage: String,
    val backupConfirmRestoreTitle: String,
    val backupPreviewSummary: (Int, Int, Int, Int) -> String,
    val backupPhotosIncludedNote: (Int, Int) -> String,
    val backupMergeOption: String,
    val backupReplaceOption: String,
    val backupReplaceConfirmTitle: String,
    val backupReplaceConfirmMessage: String,
    val backupRestoredSnackbar: String,
    val backupChooseExportTitle: String
)

data class AiOptionalStrings(
    val settingsAiSection: String,
    val settingsAiOptionalDesc: String,
    val settingsAiConfiguredPersonal: String,
    val settingsAiConfiguredSecrets: String,
    val settingsAiNotConfigured: String,
    val settingsAiKeyHint: String,
    val settingsAiSaveKey: String,
    val settingsAiClearKey: String,
    val settingsAiKeySavedSnackbar: String,
    val settingsAiKeyClearedSnackbar: String,
    val settingsAiSecurityNote: String,
    val labelConfidenceLevel: String,
    val labelDifferentialCauses: String,
    val labelSafetyPrecaution: String,
    val labelPossibleAlternatives: String,
    val aiErrorQuotaExhausted: String,
    val aiErrorInvalidKey: String,
    val aiErrorBlurryImage: String
)

data class AppStrings(
    val language: AppLanguage,
    val appName: String,
    val homeSubtitle: String,
    val developedByFooter: String,
    val developerSectionTitle: String,
    val developerNameLine: String,
    val developerEmail: String,
    val contactDeveloper: String,
    val emailSubject: String,
    val noEmailAppMessage: String,

    // Nav tabs
    val navMyPlants: String,
    val navLibrary: String,
    val navProblems: String,
    val navIdentify: String,
    val navDiagnose: String,
    val navCalendar: String,
    val navSettings: String,

    // Home & Plant cards
    val addPlant: String,
    val editPlant: String,
    val savePlant: String,
    val saveChanges: String,
    val deletePlant: String,
    val cancel: String,
    val delete: String,
    val done: String,
    val confirmDeleteTitle: String,
    val confirmDeleteMessage: (String) -> String,
    val plantNameLabel: String,
    val plantNameHint: String,
    val plantNameError: String,
    val quickSuggestions: String,
    val wateringIntervalLabel: String,
    val fertilizingIntervalOptionalLabel: String,
    val pruningIntervalOptionalLabel: String,
    val everyXDays: (Int) -> String,
    val daysUnit: String,
    val choosePhoto: String,
    val changePhoto: String,
    val removePhoto: String,
    val wateredButton: String,
    val wateredSnackbar: (String) -> String,
    val fertilizedSnackbar: (String) -> String,
    val prunedSnackbar: (String) -> String,
    val waterAfterXDays: (Int) -> String,
    val waterToday: String,
    val waterOverdueDays: (Int) -> String,
    val emptyTitle: String,
    val emptySubtitle: String,
    val statTotalPlants: String,
    val statNeedWaterToday: String,
    val statHealthyPlants: String,

    // Optional Fertilizing Suggestion
    val fertilizingTipButton: String,
    val fertilizingTipTitle: String,
    val fertilizingTipDefaultBody: String,
    val logFertilizedOptional: String,
    val closeButton: String,

    // Climate & Detail & Care Log
    val climateSettingsTitle: String,
    val climateSeasonLabel: String,
    val climateWeatherLabel: String,
    val climateAutoAdjustLabel: String,
    val climateAdjustedBadge: String,
    val climateAutoAppliedNote: (String, String) -> String,
    val plantDetailsTitle: String,
    val careLogTitle: String,
    val careLogEmpty: String,
    val careActionWater: String,
    val careActionFertilize: String,
    val careActionPrune: String,
    val careActionDiagnosis: String,
    val filterAll: String,
    val filterWatering: String,
    val filterFertilizing: String,
    val filterDiagnosis: String,
    val scheduleSummaryWaterOnly: (Int) -> String,
    val scheduleSummary: (Int, Int) -> String,
    val careTipsTitle: String,
    val suggestedTipHeader: (String) -> String,
    val applySuggestedSchedule: (Int) -> String,
    val tipLightLabel: String,
    val tipWateringLabel: String,
    val tipExtraLabel: String,
    val genericTipMessage: String,
    val diagnoseThisPlant: String,
    val commonProblemsForPlant: String,
    val markPrunedButton: String,

    // Per-plant customizable reminders
    val customRemindersTitle: String,
    val waterReminderToggle: String,
    val fertilizeReminderToggle: String,
    val pruneReminderToggle: String,
    val reminderTimeLabel: String,
    val repeatEveryDaysLabel: String,
    val changeTimeButton: String,

    // AI Identify & Diagnose & Cache
    val identifyPlantTitle: String,
    val identifyPlantSubtitle: String,
    val diagnoseDiseaseTitle: String,
    val diagnoseDiseaseSubtitle: String,
    val takePhotoCamera: String,
    val pickPhotoGallery: String,
    val analyzingPlant: String,
    val analyzingPlantHint: String,
    val analyzingDisease: String,
    val analyzingDiseaseHint: String,
    val aiTryingLightModel: String,
    val aiFallbackStrongerModel: String,
    val aiCachedBadge: String,
    val aiMatchedOfflineLibraryBadge: String,
    val addToMyPlants: String,
    val analyzeAnotherPhoto: String,
    val cameraPermissionDenied: String,
    val identifyNotAPlant: String,
    val diagnoseNotClear: String,
    val diagnoseDisclaimer: String,
    val openOfflineProblemsBanner: String,
    val labelWateringMethod: String,
    val labelSunExposure: String,
    val labelSoilType: String,
    val labelFertilizing: String,
    val labelPruning: String,
    val labelTemperature: String,
    val labelTipsAndProblems: String,
    val labelSeasonalAdvice: String,
    val labelProbableCause: String,
    val labelTreatmentSteps: String,
    val labelPreventionTip: String,
    val saveInPlantLog: String,
    val selectPlantForDiagnosis: String,
    val noPlantsForDiagnosis: String,
    val diagnosisSavedSnackbar: (String) -> String,
    val retryButton: String,

    // Friendly AI Errors
    val aiErrorHighDemand: String,
    val aiErrorTimeout: String,
    val aiErrorNetwork: String,
    val aiErrorUnreadableImage: String,
    val aiErrorBadResponse: String,
    val aiErrorMissingKey: String,
    val aiErrorGeneric: String,

    // Diagnosis & Identification History
    val diagnosisHistoryTitle: String,
    val identificationHistoryTitle: String,
    val searchHint: String,
    val clearAll: String,
    val confirmClearAllTitle: String,
    val confirmClearDiagnosisMessage: String,
    val confirmClearIdentificationMessage: String,
    val confirmClearLogsMessage: String,
    val dateFilterAll: String,
    val dateFilterToday: String,
    val dateFilterWeek: String,
    val dateFilterMonth: String,
    val historyEmptyDiagnosis: String,
    val historyEmptyIdentification: String,
    val loadMore: String,
    val historyDeletedSnackbar: String,
    val historyClearedSnackbar: String,

    // Notifications
    val reminderSettingsTitle: String,
    val reminderTimeDesc: String,
    val reminderEnabledLabel: String,
    val weeklyCalendarReminderLabel: String,
    val weeklyCalendarReminderDesc: String,
    val testNotificationButton: String,
    val notificationPermissionBanner: String,
    val politePermissionTitle: String,
    val politePermissionBody: String,
    val enableNotifications: String,
    val laterButton: String,
    val notificationTitle: String,
    val notificationBodySingle: (String) -> String,
    val notificationBodyMultiple: (String) -> String,
    val notificationBodyNone: String,
    val weeklyNotificationTitle: String,
    val weeklyNotificationBody: (String, String) -> String,

    // Settings
    val settingsTitle: String,
    val settingsNotificationsSection: String,
    val settingsLanguageSection: String,
    val settingsHistorySection: String,
    val clearDiagnosisHistoryBtn: String,
    val clearIdentificationHistoryBtn: String,
    val clearAllLogsBtn: String,
    val settingsAboutSection: String,
    val aboutAppBody: String,
    val versionLabel: (String) -> String,

    // Accessibility
    val cdBack: String,
    val cdReminderSettings: String,
    val cdDecreaseDays: String,
    val cdIncreaseDays: String,

    // Modular string groups (keeps constructor under JVM 255-param limit)
    val libraryGroup: LibraryStrings,
    val problemsGroup: ProblemsStrings,
    val calendarGroup: CalendarStrings,
    val themeGroup: ThemeAppearanceStrings,
    val backupGroup: BackupStrings,
    val aiOptionalGroup: AiOptionalStrings
) {
    // Offline Plant Library delegations
    val libraryTitle: String get() = libraryGroup.libraryTitle
    val librarySubtitle: (Int) -> String get() = libraryGroup.librarySubtitle
    val librarySearchHint: String get() = libraryGroup.librarySearchHint
    val libraryCatAll: String get() = libraryGroup.libraryCatAll
    val libraryCatOrnamental: String get() = libraryGroup.libraryCatOrnamental
    val libraryCatVegetables: String get() = libraryGroup.libraryCatVegetables
    val libraryCatHerbs: String get() = libraryGroup.libraryCatHerbs
    val libraryCatFruits: String get() = libraryGroup.libraryCatFruits
    val libraryCatSucculents: String get() = libraryGroup.libraryCatSucculents
    val libraryCatRoses: String get() = libraryGroup.libraryCatRoses
    val libraryFilterNeedsSun: String get() = libraryGroup.libraryFilterNeedsSun
    val libraryFilterLowWater: String get() = libraryGroup.libraryFilterLowWater
    val libraryAddPlantButton: String get() = libraryGroup.libraryAddPlantButton
    val librarySeasonalWaterLabel: String get() = libraryGroup.librarySeasonalWaterLabel
    val libraryQuickTipLabel: String get() = libraryGroup.libraryQuickTipLabel
    val libraryEmptyResults: String get() = libraryGroup.libraryEmptyResults

    // Offline Problems & Wizard delegations
    val problemsTitle: String get() = problemsGroup.problemsTitle
    val problemsSubtitle: String get() = problemsGroup.problemsSubtitle
    val problemsSearchHint: String get() = problemsGroup.problemsSearchHint
    val problemsOfflineNotice: String get() = problemsGroup.problemsOfflineNotice
    val problemsGoToAiDiagnose: String get() = problemsGroup.problemsGoToAiDiagnose
    val problemsWizardButton: String get() = problemsGroup.problemsWizardButton
    val problemsWizardTitle: String get() = problemsGroup.problemsWizardTitle
    val problemsWizardSubtitle: String get() = problemsGroup.problemsWizardSubtitle
    val problemsWizardStep: (Int, Int) -> String get() = problemsGroup.problemsWizardStep
    val problemsWizardShowResults: String get() = problemsGroup.problemsWizardShowResults
    val problemsWizardReset: String get() = problemsGroup.problemsWizardReset
    val problemsWizardResultsTitle: String get() = problemsGroup.problemsWizardResultsTitle
    val problemsCatAll: String get() = problemsGroup.problemsCatAll
    val problemsCatLeaves: String get() = problemsGroup.problemsCatLeaves
    val problemsCatRootsSoil: String get() = problemsGroup.problemsCatRootsSoil
    val problemsCatStems: String get() = problemsGroup.problemsCatStems
    val problemsCatPests: String get() = problemsGroup.problemsCatPests
    val problemsCatGrowth: String get() = problemsGroup.problemsCatGrowth
    val problemsCatEnvironment: String get() = problemsGroup.problemsCatEnvironment
    val problemsSymptomsLabel: String get() = problemsGroup.problemsSymptomsLabel
    val problemsCausesRanked: String get() = problemsGroup.problemsCausesRanked
    val problemsVerifyChecklist: String get() = problemsGroup.problemsVerifyChecklist
    val problemsYes: String get() = problemsGroup.problemsYes
    val problemsNo: String get() = problemsGroup.problemsNo
    val problemsMatchedYesCount: (Int, Int) -> String get() = problemsGroup.problemsMatchedYesCount
    val problemsTreatmentSteps: String get() = problemsGroup.problemsTreatmentSteps
    val problemsPrevention: String get() = problemsGroup.problemsPrevention
    val problemsWhenSpecialist: String get() = problemsGroup.problemsWhenSpecialist
    val problemsFilteredForPlant: (String) -> String get() = problemsGroup.problemsFilteredForPlant
    val problemsShowAllLink: String get() = problemsGroup.problemsShowAllLink
    val diagnoseViewGuideButton: String get() = problemsGroup.diagnoseViewGuideButton

    // Egypt Calendar delegations
    val egyptCalendarTitle: String get() = calendarGroup.egyptCalendarTitle
    val egyptCalendarSubtitle: String get() = calendarGroup.egyptCalendarSubtitle
    val currentMonthBadge: String get() = calendarGroup.currentMonthBadge
    val suitableNowBadge: String get() = calendarGroup.suitableNowBadge
    val alreadyInGardenBadge: String get() = calendarGroup.alreadyInGardenBadge
    val addFromCalendarButton: String get() = calendarGroup.addFromCalendarButton
    val addedFromCalendarSnackbar: (String) -> String get() = calendarGroup.addedFromCalendarSnackbar
    val calendarMonthlyGridTitle: String get() = calendarGroup.calendarMonthlyGridTitle
    val calendarActivityAll: String get() = calendarGroup.calendarActivityAll
    val calendarActivityPlant: String get() = calendarGroup.calendarActivityPlant
    val calendarActivityPrune: String get() = calendarGroup.calendarActivityPrune
    val calendarActivityFertilize: String get() = calendarGroup.calendarActivityFertilize
    val calendarActivityHarvest: String get() = calendarGroup.calendarActivityHarvest
    val calendarCatAll: String get() = calendarGroup.calendarCatAll
    val calendarCatVegetables: String get() = calendarGroup.calendarCatVegetables
    val calendarCatFruits: String get() = calendarGroup.calendarCatFruits
    val calendarCatOrnamentals: String get() = calendarGroup.calendarCatOrnamentals
    val calendarCatHerbs: String get() = calendarGroup.calendarCatHerbs
    val calendarSeasonAll: String get() = calendarGroup.calendarSeasonAll
    val calendarSeasonSpring: String get() = calendarGroup.calendarSeasonSpring
    val calendarSeasonSummer: String get() = calendarGroup.calendarSeasonSummer
    val calendarSeasonAutumn: String get() = calendarGroup.calendarSeasonAutumn
    val calendarSeasonWinter: String get() = calendarGroup.calendarSeasonWinter
    val calendarLegendWater: String get() = calendarGroup.calendarLegendWater
    val calendarLegendFertilize: String get() = calendarGroup.calendarLegendFertilize
    val calendarLegendPrune: String get() = calendarGroup.calendarLegendPrune
    val calendarLegendPlant: String get() = calendarGroup.calendarLegendPlant
    val calendarDayDetailsTitle: (Int, String) -> String get() = calendarGroup.calendarDayDetailsTitle
    val calendarNoTasksOnDay: String get() = calendarGroup.calendarNoTasksOnDay
    val labelPlantingWindow: String get() = calendarGroup.labelPlantingWindow
    val labelPlantingMethod: String get() = calendarGroup.labelPlantingMethod
    val labelSeedDepth: String get() = calendarGroup.labelSeedDepth
    val labelGerminationTime: String get() = calendarGroup.labelGerminationTime
    val labelSpacing: String get() = calendarGroup.labelSpacing
    val labelGrowthDuration: String get() = calendarGroup.labelGrowthDuration
    val labelCommonPests: String get() = calendarGroup.labelCommonPests

    // Themes & Appearance delegations
    val settingsThemeSection: String get() = themeGroup.settingsThemeSection
    val openThemeScreenButton: String get() = themeGroup.openThemeScreenButton
    val themeScreenTitle: String get() = themeGroup.themeScreenTitle
    val themeModeTitle: String get() = themeGroup.themeModeTitle
    val themePaletteTitle: String get() = themeGroup.themePaletteTitle
    val themePreviewTitle: String get() = themeGroup.themePreviewTitle
    val themePreviewPlantName: String get() = themeGroup.themePreviewPlantName
    val themePreviewWaterStatus: String get() = themeGroup.themePreviewWaterStatus
    val themeApplyButton: String get() = themeGroup.themeApplyButton
    val themeAppliedSnackbar: String get() = themeGroup.themeAppliedSnackbar
    val themeDynamicPlantTitle: String get() = themeGroup.themeDynamicPlantTitle
    val themeDynamicPlantDesc: String get() = themeGroup.themeDynamicPlantDesc
    val themeSystem: String get() = themeGroup.themeSystem
    val themeLight: String get() = themeGroup.themeLight
    val themeDark: String get() = themeGroup.themeDark
    val paletteNatureGreen: String get() = themeGroup.paletteNatureGreen
    val paletteOceanBlue: String get() = themeGroup.paletteOceanBlue
    val paletteRoyalPurple: String get() = themeGroup.paletteRoyalPurple
    val paletteSunsetOrange: String get() = themeGroup.paletteSunsetOrange
    val paletteBlossomPink: String get() = themeGroup.paletteBlossomPink
    val paletteCalmGray: String get() = themeGroup.paletteCalmGray

    // Backup & Restore delegations
    val backupSectionTitle: String get() = backupGroup.backupSectionTitle
    val backupSectionDesc: String get() = backupGroup.backupSectionDesc
    val backupSaveButton: String get() = backupGroup.backupSaveButton
    val backupShareButton: String get() = backupGroup.backupShareButton
    val backupRestoreButton: String get() = backupGroup.backupRestoreButton
    val backupSaveToDeviceOption: String get() = backupGroup.backupSaveToDeviceOption
    val backupLastDateLabel: (String) -> String get() = backupGroup.backupLastDateLabel
    val backupNeverLabel: String get() = backupGroup.backupNeverLabel
    val backupAutoInfoLabel: (Int) -> String get() = backupGroup.backupAutoInfoLabel
    val backupAutoRestoreButton: String get() = backupGroup.backupAutoRestoreButton
    val backupAutoRestoreTitle: String get() = backupGroup.backupAutoRestoreTitle
    val backupReminderBanner: String get() = backupGroup.backupReminderBanner
    val backupReminderAction: String get() = backupGroup.backupReminderAction
    val backupCreatedSnackbar: String get() = backupGroup.backupCreatedSnackbar
    val backupFailedSnackbar: String get() = backupGroup.backupFailedSnackbar
    val backupInvalidFileTitle: String get() = backupGroup.backupInvalidFileTitle
    val backupInvalidFileMessage: String get() = backupGroup.backupInvalidFileMessage
    val backupConfirmRestoreTitle: String get() = backupGroup.backupConfirmRestoreTitle
    val backupPreviewSummary: (Int, Int, Int, Int) -> String get() = backupGroup.backupPreviewSummary
    val backupPhotosIncludedNote: (Int, Int) -> String get() = backupGroup.backupPhotosIncludedNote
    val backupMergeOption: String get() = backupGroup.backupMergeOption
    val backupReplaceOption: String get() = backupGroup.backupReplaceOption
    val backupReplaceConfirmTitle: String get() = backupGroup.backupReplaceConfirmTitle
    val backupReplaceConfirmMessage: String get() = backupGroup.backupReplaceConfirmMessage
    val backupRestoredSnackbar: String get() = backupGroup.backupRestoredSnackbar
    val backupChooseExportTitle: String get() = backupGroup.backupChooseExportTitle

    // Optional AI & enhanced diagnosis delegations
    val settingsAiSection: String get() = aiOptionalGroup.settingsAiSection
    val settingsAiOptionalDesc: String get() = aiOptionalGroup.settingsAiOptionalDesc
    val settingsAiConfiguredPersonal: String get() = aiOptionalGroup.settingsAiConfiguredPersonal
    val settingsAiConfiguredSecrets: String get() = aiOptionalGroup.settingsAiConfiguredSecrets
    val settingsAiNotConfigured: String get() = aiOptionalGroup.settingsAiNotConfigured
    val settingsAiKeyHint: String get() = aiOptionalGroup.settingsAiKeyHint
    val settingsAiSaveKey: String get() = aiOptionalGroup.settingsAiSaveKey
    val settingsAiClearKey: String get() = aiOptionalGroup.settingsAiClearKey
    val settingsAiKeySavedSnackbar: String get() = aiOptionalGroup.settingsAiKeySavedSnackbar
    val settingsAiKeyClearedSnackbar: String get() = aiOptionalGroup.settingsAiKeyClearedSnackbar
    val settingsAiSecurityNote: String get() = aiOptionalGroup.settingsAiSecurityNote
    val labelConfidenceLevel: String get() = aiOptionalGroup.labelConfidenceLevel
    val labelDifferentialCauses: String get() = aiOptionalGroup.labelDifferentialCauses
    val labelSafetyPrecaution: String get() = aiOptionalGroup.labelSafetyPrecaution
    val labelPossibleAlternatives: String get() = aiOptionalGroup.labelPossibleAlternatives
    val aiErrorQuotaExhausted: String get() = aiOptionalGroup.aiErrorQuotaExhausted
    val aiErrorInvalidKey: String get() = aiOptionalGroup.aiErrorInvalidKey
    val aiErrorBlurryImage: String get() = aiOptionalGroup.aiErrorBlurryImage

    companion object {
        fun forLanguage(language: AppLanguage): AppStrings = when (language) {
            AppLanguage.EGYPTIAN_ARABIC -> egyptianArabicStrings()
            AppLanguage.STANDARD_ARABIC -> standardArabicStrings()
            AppLanguage.ENGLISH -> englishStrings()
        }
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EGYPTIAN_ARABIC }
val LocalAppStrings = staticCompositionLocalOf { AppStrings.forLanguage(AppLanguage.EGYPTIAN_ARABIC) }
