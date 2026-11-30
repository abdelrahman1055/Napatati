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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CareActionType
import com.example.data.CareLogEntity
import com.example.data.PlantItem
import com.example.data.PlantTipEntity
import com.example.ui.components.CareTipsCard
import com.example.ui.components.DeletePlantDialog
import com.example.ui.components.FertilizingStatusText
import com.example.ui.components.PlantPhotoThumbnail
import com.example.ui.components.WateringStatusBadge
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CareLogFilter {
    ALL,
    WATER,
    FERTILIZE,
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
    onDiagnosePlant: () -> Unit,
    onSnackbarShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var showDeleteDialog by remember { mutableStateOf(false) }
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
            CareLogFilter.DIAGNOSIS -> careLogs.filter { it.actionType == CareActionType.DIAGNOSIS.name }
        }
    }

    val dateFormatter = remember {
        SimpleDateFormat("EEEE d MMMM yyyy • hh:mm a", Locale("ar"))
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
                            contentDescription = stringResource(R.string.cd_back)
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
                        onClick = onEdit,
                        modifier = Modifier.testTag("detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_plant, plant.entity.name),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.delete_plant),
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
                                    contentDescription = stringResource(
                                        R.string.cd_plant_photo,
                                        plant.entity.name
                                    ),
                                    size = 96.dp,
                                    cornerRadius = 20.dp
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
                                    FertilizingStatusText(daysUntilFertilizing = plant.daysUntilFertilizing)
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
                                    val summaryText = stringResource(
                                        R.string.schedule_summary,
                                        plant.effectiveWateringIntervalDays,
                                        plant.effectiveFertilizingIntervalDays
                                    )
                                    Text(
                                        text = if (plant.isClimateAdjusted) {
                                            "$summaryText (${stringResource(R.string.climate_adjusted_badge)})"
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
                                    Text(text = stringResource(R.string.watered_button))
                                }

                                FilledTonalButton(
                                    onClick = onFertilized,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_fertilize_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Spa,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.fertilized_button))
                                }
                            }

                            OutlinedButton(
                                onClick = onDiagnosePlant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("detail_diagnose_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MedicalServices,
                                    contentDescription = null,
                                    tint = DueTodayAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.diagnose_this_plant))
                            }
                        }
                    }
                }

                item(key = "care_tips") {
                    CareTipsCard(tip = matchedTip)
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
                                text = stringResource(R.string.care_log_title),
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
                                label = { Text(stringResource(R.string.filter_all)) },
                                modifier = Modifier.testTag("log_filter_all")
                            )
                            FilterChip(
                                selected = selectedFilter == CareLogFilter.WATER,
                                onClick = { selectedFilter = CareLogFilter.WATER },
                                label = { Text(stringResource(R.string.filter_watering)) },
                                modifier = Modifier.testTag("log_filter_water")
                            )
                            FilterChip(
                                selected = selectedFilter == CareLogFilter.FERTILIZE,
                                onClick = { selectedFilter = CareLogFilter.FERTILIZE },
                                label = { Text(stringResource(R.string.filter_fertilizing)) },
                                modifier = Modifier.testTag("log_filter_fertilize")
                            )
                            FilterChip(
                                selected = selectedFilter == CareLogFilter.DIAGNOSIS,
                                onClick = { selectedFilter = CareLogFilter.DIAGNOSIS },
                                label = { Text(stringResource(R.string.filter_diagnosis)) },
                                modifier = Modifier.testTag("log_filter_diagnosis")
                            )
                        }
                    }
                }

                if (filteredLogs.isEmpty()) {
                    item(key = "empty_logs") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.care_log_empty),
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
                            log = log,
                            formattedTimestamp = dateFormatter.format(Date(log.timestampMillis))
                        )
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
}

@Composable
private fun CareLogRow(
    log: CareLogEntity,
    formattedTimestamp: String
) {
    val actionType = runCatching { CareActionType.valueOf(log.actionType) }
        .getOrDefault(CareActionType.WATER)

    val icon = when (actionType) {
        CareActionType.WATER -> Icons.Rounded.WaterDrop
        CareActionType.FERTILIZE -> Icons.Rounded.Spa
        CareActionType.DIAGNOSIS -> Icons.Rounded.Healing
    }
    val iconTint = when (actionType) {
        CareActionType.WATER -> MaterialTheme.colorScheme.tertiary
        CareActionType.FERTILIZE -> MaterialTheme.colorScheme.primary
        CareActionType.DIAGNOSIS -> DueTodayAmber
    }
    val badgeBg = when (actionType) {
        CareActionType.WATER -> MaterialTheme.colorScheme.tertiaryContainer
        CareActionType.FERTILIZE -> MaterialTheme.colorScheme.primaryContainer
        CareActionType.DIAGNOSIS -> DueTodayContainer
    }
    val actionTitle = when (actionType) {
        CareActionType.WATER -> stringResource(R.string.care_action_water)
        CareActionType.FERTILIZE -> stringResource(R.string.care_action_fertilize)
        CareActionType.DIAGNOSIS -> log.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.diagnose_disease_title)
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
