package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CareActionType
import com.example.data.CareLogEntity
import com.example.data.PlantItem
import com.example.data.PlantTipEntity
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.CareLogListSkeleton
import com.example.ui.components.CareTipsCard
import com.example.ui.components.CustomPlantRemindersDialog
import com.example.ui.components.DeletePlantDialog
import com.example.ui.components.LoadMoreRow
import com.example.ui.components.OptionalFertilizingTipDialog
import com.example.ui.components.PlantPhotoThumbnail
import com.example.ui.components.WateringStatusBadge
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayContainer
import java.text.SimpleDateFormat
import java.util.Date

private enum class CareLogFilter {
    ALL,
    WATER,
    FERTILIZE,
    PRUNE,
    DIAGNOSIS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantDetailScreen(
    plant: PlantItem,
    careLogs: List<CareLogEntity>,
    matchedTip: PlantTipEntity?,
    snackbarMessage: String?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWatered: () -> Unit,
    onFertilized: () -> Unit,
    onPruned: () -> Unit,
    onUpdateReminders: (
        waterEnabled: Boolean,
        fertilizeEnabled: Boolean,
        pruneEnabled: Boolean,
        hour: Int,
        minute: Int,
        wateringDays: Int,
        fertilizingDays: Int,
        pruningDays: Int
    ) -> Unit,
    onDiagnosePlant: () -> Unit,
    onOpenCommonProblems: (String) -> Unit = {},
    onSnackbarShown: () -> Unit,
    modifier: Modifier = Modifier,
    logsLoading: Boolean = false,
    hasMoreLogs: Boolean = false,
    onLoadMoreLogs: () -> Unit = {}
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showFertilizingTipDialog by remember { mutableStateOf(false) }
    var showCustomRemindersDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(CareLogFilter.ALL) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onSnackbarShown()
        }
    }

    val filteredLogs = remember(careLogs, selectedFilter) {
        when (selectedFilter) {
            CareLogFilter.ALL -> careLogs
            CareLogFilter.WATER -> careLogs.filter { it.actionType == CareActionType.WATER.name }
            CareLogFilter.FERTILIZE -> careLogs.filter { it.actionType == CareActionType.FERTILIZE.name }
            CareLogFilter.PRUNE -> careLogs.filter { it.actionType == CareActionType.PRUNE.name }
            CareLogFilter.DIAGNOSIS -> careLogs.filter { it.actionType == CareActionType.DIAGNOSIS.name }
        }
    }

    val dateFormatter = remember(language) {
        SimpleDateFormat("EEEE d MMMM yyyy • hh:mm a", language.toLocale())
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cdBack
                        )
                    }
                },
                title = {
                    Text(
                        text = plant.entity.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showCustomRemindersDialog = true },
                        modifier = Modifier.testTag("detail_custom_reminders_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = strings.customRemindersTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.editPlant,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deletePlant,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) {
                item(key = "hero_card") {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (plant.isWaterOverdue) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlantPhotoThumbnail(
                                    photoPath = plant.entity.photoPath,
                                    contentDescription = plant.entity.name,
                                    size = 96.dp,
                                    cornerRadius = 20.dp,
                                    useThumbnail = false
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = plant.entity.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    WateringStatusBadge(daysUntilWatering = plant.daysUntilWatering)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    val summaryText = strings.scheduleSummaryWaterOnly(
                                        plant.effectiveWateringIntervalDays
                                    )
                                    Text(
                                        text = if (plant.isClimateAdjusted) {
                                            "$summaryText (${strings.climateAdjustedBadge})"
                                        } else {
                                            summaryText
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onWatered,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (plant.isWaterOverdue) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_water_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = strings.wateredButton)
                                }

                                OutlinedButton(
                                    onClick = { showFertilizingTipDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_fertilize_tip_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Spa,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = strings.fertilizingTipButton)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onPruned,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_prune_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCut,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = strings.markPrunedButton)
                                }

                                OutlinedButton(
                                    onClick = onDiagnosePlant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_diagnose_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MedicalServices,
                                        contentDescription = null,
                                        tint = DueTodayAmber,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = strings.diagnoseThisPlant)
                                }
                            }
                        }
                    }
                }

                item(key = "care_tips") {
                    CareTipsCard(tip = matchedTip)
                }

                item(key = "common_problems_button") {
                    OutlinedButton(
                        onClick = { onOpenCommonProblems(plant.entity.name) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_common_problems_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = strings.commonProblemsForPlant)
                    }
                }

                item(key = "care_log_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.careLogTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedFilter == CareLogFilter.ALL,
                                onClick = { selectedFilter = CareLogFilter.ALL },
                                label = { Text(strings.filterAll) },
                                modifier = Modifier.testTag("log_filter_all")
                            )
                            FilterChip(
                                selected = selectedFilter == CareLogFilter.WATER,
                                onClick = { selectedFilter = CareLogFilter.WATER },
                                label = { Text(strings.filterWatering) },
                                modifier = Modifier.testTag("log_filter_water")
                            )
                            FilterChip(
                                selected = selectedFilter == CareLogFilter.FERTILIZE,
                                onClick = { selectedFilter = CareLogFilter.FERTILIZE },
                                label = { Text(strings.filterFertilizing) },
                                modifier = Modifier.testTag("log_filter_fertilize")
                            )
                            FilterChip(
                                selected = selectedFilter == CareLogFilter.PRUNE,
                                onClick = { selectedFilter = CareLogFilter.PRUNE },
                                label = { Text(strings.careActionPrune) },
                                modifier = Modifier.testTag("log_filter_prune")
                            )
                            FilterChip(
                                selected = selectedFilter == CareLogFilter.DIAGNOSIS,
                                onClick = { selectedFilter = CareLogFilter.DIAGNOSIS },
                                label = { Text(strings.filterDiagnosis) },
                                modifier = Modifier.testTag("log_filter_diagnosis")
                            )
                        }
                    }
                }

                if (logsLoading) {
                    item(key = "logs_skeleton") {
                        CareLogListSkeleton(rows = 4)
                    }
                } else if (filteredLogs.isEmpty()) {
                    item(key = "empty_logs") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.careLogEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { log ->
                        CareLogRow(
                            strings = strings,
                            log = log,
                            formattedTimestamp = dateFormatter.format(Date(log.timestampMillis))
                        )
                    }
                    if (hasMoreLogs) {
                        item(key = "care_logs_load_more") {
                            LoadMoreRow(label = strings.loadMore, onClick = onLoadMoreLogs)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        DeletePlantDialog(
            plantName = plant.entity.name,
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showFertilizingTipDialog) {
        OptionalFertilizingTipDialog(
            plantName = plant.entity.name,
            matchedTip = matchedTip,
            onLogFertilized = onFertilized,
            onDismiss = { showFertilizingTipDialog = false }
        )
    }

    if (showCustomRemindersDialog) {
        CustomPlantRemindersDialog(
            plant = plant.entity,
            onSave = onUpdateReminders,
            onDismiss = { showCustomRemindersDialog = false }
        )
    }
}

@Composable
private fun CareLogRow(
    strings: AppStrings,
    log: CareLogEntity,
    formattedTimestamp: String
) {
    val actionType = runCatching { CareActionType.valueOf(log.actionType) }
        .getOrDefault(CareActionType.WATER)

    val icon = when (actionType) {
        CareActionType.WATER -> Icons.Rounded.WaterDrop
        CareActionType.FERTILIZE -> Icons.Rounded.Spa
        CareActionType.PRUNE -> Icons.Rounded.ContentCut
        CareActionType.DIAGNOSIS -> Icons.Rounded.Healing
    }
    val iconTint = when (actionType) {
        CareActionType.WATER -> MaterialTheme.colorScheme.tertiary
        CareActionType.FERTILIZE -> MaterialTheme.colorScheme.primary
        CareActionType.PRUNE -> Color(0xFF7B1FA2)
        CareActionType.DIAGNOSIS -> DueTodayAmber
    }
    val badgeBg = when (actionType) {
        CareActionType.WATER -> MaterialTheme.colorScheme.tertiaryContainer
        CareActionType.FERTILIZE -> MaterialTheme.colorScheme.primaryContainer
        CareActionType.PRUNE -> Color(0xFF7B1FA2).copy(alpha = 0.14f)
        CareActionType.DIAGNOSIS -> DueTodayContainer
    }
    val actionTitle = when (actionType) {
        CareActionType.WATER -> strings.careActionWater
        CareActionType.FERTILIZE -> strings.careActionFertilize
        CareActionType.PRUNE -> strings.careActionPrune
        CareActionType.DIAGNOSIS -> log.title?.takeIf { it.isNotBlank() } ?: strings.careActionDiagnosis
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (actionType == CareActionType.DIAGNOSIS) {
                DueTodayAmber.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("care_log_item_${log.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = actionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formattedTimestamp,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!log.details.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = log.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
