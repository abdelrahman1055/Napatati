package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlantItem
import com.example.data.PlantTipsCatalog
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ClimateSettingsBar
import com.example.ui.components.OptionalFertilizingTipDialog
import com.example.ui.components.PlantCardSkeleton
import com.example.ui.components.PlantPhotoThumbnail
import com.example.ui.components.WateringStatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenReminderSettings: () -> Unit,
    onOpenClimateSettings: () -> Unit,
    onIdentifyPlantClick: () -> Unit,
    onAddPlantClick: () -> Unit,
    onPlantClick: (Long) -> Unit,
    onWateredClick: (PlantItem) -> Unit,
    onFertilizeClick: (PlantItem) -> Unit,
    onOpenBackupSettings: () -> Unit = {},
    onDismissBackupReminder: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val topGlowColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    val baseBackground = MaterialTheme.colorScheme.background
    var fertilizingTipPlant by remember { mutableStateOf<PlantItem?>(null) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(baseBackground)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(topGlowColor, Color.Transparent),
                        center = Offset(size.width * 0.25f, 0f),
                        radius = size.width * 0.9f
                    )
                )
            },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Eco,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.homeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onIdentifyPlantClick,
                        modifier = Modifier.testTag("home_identify_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = strings.identifyPlantTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenReminderSettings,
                        modifier = Modifier.testTag("reminder_settings_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.reminderEnabled) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = strings.cdReminderSettings,
                            tint = if (uiState.reminderEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddPlantClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("add_plant_fab"),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = strings.addPlant,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWide = maxWidth >= 600.dp

            if (!uiState.isLoading && uiState.plants.isEmpty()) {
                EmptyPlantsState(
                    strings = strings,
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onIdentifyPlantClick = onIdentifyPlantClick,
                    onAddPlantClick = onAddPlantClick,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 540.dp)
                )
            } else if (isWide) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (!hasNotificationPermission) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            NotificationPermissionBanner(
                                strings = strings,
                                onEnableClick = onRequestNotificationPermission
                            )
                        }
                    }
                    if (uiState.shouldShowBackupReminder) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            BackupReminderBanner(
                                strings = strings,
                                onBackupClick = onOpenBackupSettings,
                                onDismissClick = onDismissBackupReminder
                            )
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SummaryStatsRow(
                            strings = strings,
                            totalCount = uiState.totalCount,
                            needWaterCount = uiState.needWaterTodayCount,
                            healthyCount = uiState.healthyCount
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ClimateSettingsBar(
                            climate = uiState.climateSettings,
                            onClick = onOpenClimateSettings
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        IdentifyPlantBanner(strings = strings, onClick = onIdentifyPlantClick)
                    }
                    if (uiState.isLoading) {
                        items(4, key = { "grid_skeleton_$it" }) {
                            PlantCardSkeleton()
                        }
                    } else {
                        items(uiState.plants, key = { it.entity.id }) { plant ->
                            PlantCard(
                                strings = strings,
                                plant = plant,
                                onCardClick = { onPlantClick(plant.entity.id) },
                                onWateredClick = { onWateredClick(plant) },
                                onFertilizingTipClick = { fertilizingTipPlant = plant }
                            )
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        DeveloperFooterText(strings.developedByFooter)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                ) {
                    if (!hasNotificationPermission) {
                        item(key = "perm_banner") {
                            NotificationPermissionBanner(
                                strings = strings,
                                onEnableClick = onRequestNotificationPermission
                            )
                        }
                    }
                    if (uiState.shouldShowBackupReminder) {
                        item(key = "backup_reminder_banner") {
                            BackupReminderBanner(
                                strings = strings,
                                onBackupClick = onOpenBackupSettings,
                                onDismissClick = onDismissBackupReminder
                            )
                        }
                    }
                    item(key = "summary_row") {
                        SummaryStatsRow(
                            strings = strings,
                            totalCount = uiState.totalCount,
                            needWaterCount = uiState.needWaterTodayCount,
                            healthyCount = uiState.healthyCount
                        )
                    }
                    item(key = "climate_bar") {
                        ClimateSettingsBar(
                            climate = uiState.climateSettings,
                            onClick = onOpenClimateSettings
                        )
                    }
                    item(key = "identify_banner") {
                        IdentifyPlantBanner(strings = strings, onClick = onIdentifyPlantClick)
                    }
                    if (uiState.isLoading) {
                        items(4, key = { "list_skeleton_$it" }) {
                            PlantCardSkeleton()
                        }
                    } else {
                        items(uiState.plants, key = { it.entity.id }) { plant ->
                            PlantCard(
                                strings = strings,
                                plant = plant,
                                onCardClick = { onPlantClick(plant.entity.id) },
                                onWateredClick = { onWateredClick(plant) },
                                onFertilizingTipClick = { fertilizingTipPlant = plant }
                            )
                        }
                    }
                    item(key = "developer_footer") {
                        DeveloperFooterText(strings.developedByFooter)
                    }
                }
            }
        }
    }

    fertilizingTipPlant?.let { plant ->
        val matchedTip = remember(plant.entity.name, uiState.tips) {
            PlantTipsCatalog.findBestMatch(plant.entity.name, uiState.tips)
        }
        OptionalFertilizingTipDialog(
            plantName = plant.entity.name,
            matchedTip = matchedTip,
            onLogFertilized = { onFertilizeClick(plant) },
            onDismiss = { fertilizingTipPlant = null }
        )
    }
}

@Composable
private fun DeveloperFooterText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp)
            .testTag("home_developer_footer")
    )
}

@Composable
private fun NotificationPermissionBanner(
    strings: AppStrings,
    onEnableClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_permission_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = strings.notificationPermissionBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onEnableClick,
                modifier = Modifier.testTag("enable_notifications_button")
            ) {
                Text(
                    text = strings.enableNotifications,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BackupReminderBanner(
    strings: AppStrings,
    onBackupClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_reminder_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Backup,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = strings.backupReminderBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onBackupClick,
                modifier = Modifier.testTag("backup_reminder_action_button")
            ) {
                Text(
                    text = strings.backupReminderAction,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onDismissClick,
                modifier = Modifier.testTag("backup_reminder_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.closeButton,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryStatsRow(
    strings: AppStrings,
    totalCount: Int,
    needWaterCount: Int,
    healthyCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatPill(
            label = strings.statTotalPlants,
            count = totalCount,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        StatPill(
            label = strings.statNeedWaterToday,
            count = needWaterCount,
            containerColor = if (needWaterCount > 0) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            contentColor = if (needWaterCount > 0) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f)
        )
        StatPill(
            label = strings.statHealthyPlants,
            count = healthyCount,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatPill(
    label: String,
    count: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlantCard(
    strings: AppStrings,
    plant: PlantItem,
    onCardClick: () -> Unit,
    onWateredClick: () -> Unit,
    onFertilizingTipClick: () -> Unit
) {
    val isOverdue = plant.isWaterOverdue
    val cardContainer = if (isOverdue) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val cardBorder = if (isOverdue) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onCardClick)
            .testTag("plant_card_${plant.entity.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardContainer),
        border = cardBorder
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlantPhotoThumbnail(
                    photoPath = plant.entity.photoPath,
                    contentDescription = plant.entity.name,
                    size = 76.dp,
                    cornerRadius = 18.dp,
                    useThumbnail = true
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = plant.entity.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    WateringStatusBadge(daysUntilWatering = plant.daysUntilWatering)

                    if (plant.isClimateAdjusted) {
                        Text(
                            text = "• ${strings.climateAdjustedBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onWateredClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOverdue) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("watered_button_${plant.entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.wateredButton,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onFertilizingTipClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("fertilize_tip_button_${plant.entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Spa,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = strings.fertilizingTipButton,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun IdentifyPlantBanner(
    strings: AppStrings,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("identify_plant_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.identifyPlantTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = strings.takePhotoCamera,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.PhotoCamera,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun EmptyPlantsState(
    strings: AppStrings,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onIdentifyPlantClick: () -> Unit,
    onAddPlantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(
            visible = !hasNotificationPermission,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column {
                NotificationPermissionBanner(
                    strings = strings,
                    onEnableClick = onRequestNotificationPermission
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        Image(
            painter = painterResource(id = R.drawable.img_empty_plants),
            contentDescription = strings.emptyTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(200.dp)
                .clip(RoundedCornerShape(26.dp))
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = strings.emptyTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = strings.emptySubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onAddPlantClick,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("empty_add_plant_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.addPlant,
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        FilledTonalButton(
            onClick = onIdentifyPlantClick,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("empty_identify_plant_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.identifyPlantTitle,
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        DeveloperFooterText(strings.developedByFooter)
    }
}
