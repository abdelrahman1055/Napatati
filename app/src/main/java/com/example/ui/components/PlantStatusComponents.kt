package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ClimateSettings
import com.example.data.PlantTipEntity
import com.example.data.Season
import com.example.data.SeasonSelectionMode
import com.example.data.WeatherCondition
import com.example.data.WeatherSeasonAdvisor
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayContainer
import com.example.ui.theme.OnDueTodayContainer
import java.io.File
import kotlin.math.abs

@Composable
fun PlantPhotoThumbnail(
    photoPath: String?,
    photoUri: Uri? = null,
    contentDescription: String,
    size: Dp,
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        when {
            photoUri != null -> {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(photoUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !photoPath.isNullOrBlank() && File(photoPath).exists() -> {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(photoPath))
                        .crossfade(true)
                        .build(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_default_plant),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun WateringStatusBadge(
    daysUntilWatering: Int,
    modifier: Modifier = Modifier
) {
    val isOverdue = daysUntilWatering < 0
    val isDueToday = daysUntilWatering == 0

    val containerColor: Color
    val contentColor: Color
    val text: String
    val icon: ImageVector

    when {
        isOverdue -> {
            containerColor = MaterialTheme.colorScheme.errorContainer
            contentColor = MaterialTheme.colorScheme.error
            text = stringResource(R.string.water_overdue_days, abs(daysUntilWatering))
            icon = Icons.Rounded.WarningAmber
        }
        isDueToday -> {
            containerColor = DueTodayContainer
            contentColor = DueTodayAmber
            text = stringResource(R.string.water_today)
            icon = Icons.Rounded.WaterDrop
        }
        else -> {
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            contentColor = MaterialTheme.colorScheme.primary
            text = stringResource(R.string.water_after_x_days, daysUntilWatering)
            icon = Icons.Rounded.WaterDrop
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FertilizingStatusText(
    daysUntilFertilizing: Int,
    modifier: Modifier = Modifier
) {
    val isOverdue = daysUntilFertilizing < 0
    val isDueToday = daysUntilFertilizing == 0

    val color = when {
        isOverdue -> MaterialTheme.colorScheme.error
        isDueToday -> DueTodayAmber
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val text = when {
        isOverdue -> stringResource(R.string.fertilize_overdue_days, abs(daysUntilFertilizing))
        isDueToday -> stringResource(R.string.fertilize_today)
        else -> stringResource(R.string.fertilize_after_x_days, daysUntilFertilizing)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Spa,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isOverdue || isDueToday) FontWeight.Bold else FontWeight.Medium,
            color = color
        )
    }
}

@Composable
fun CareTipsCard(
    tip: PlantTipEntity?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.care_tips_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (tip != null) {
                        Text(
                            text = tip.plantName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (tip != null) {
                TipRow(
                    icon = Icons.Rounded.WbSunny,
                    iconTint = DueTodayAmber,
                    label = stringResource(R.string.tip_light_label),
                    body = tip.lightTip
                )
                TipRow(
                    icon = Icons.Rounded.WaterDrop,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    label = stringResource(R.string.tip_watering_label),
                    body = tip.wateringTip
                )
                TipRow(
                    icon = Icons.Rounded.Spa,
                    iconTint = MaterialTheme.colorScheme.primary,
                    label = stringResource(R.string.tip_extra_label),
                    body = tip.careTip
                )
            } else {
                Text(
                    text = stringResource(R.string.generic_tip_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TipRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ReminderSettingsDialog(
    reminderEnabled: Boolean,
    onToggleReminder: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.reminder_settings_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.reminder_time_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.reminder_enabled_label),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = onToggleReminder,
                        modifier = Modifier.testTag("reminder_toggle_switch")
                    )
                }
                OutlinedButton(
                    onClick = onTestNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_notification_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(text = stringResource(R.string.test_notification_button))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_reminder_dialog_button")
            ) {
                Text(text = stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun DeletePlantDialog(
    plantName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.confirm_delete_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.confirm_delete_message, plantName),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(text = stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_button")
            ) {
                Text(text = stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun ClimateSettingsBar(
    climate: ClimateSettings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSeason = climate.activeSeason
    val weather = climate.weatherCondition
    val seasonIcon = when (activeSeason) {
        Season.SUMMER -> Icons.Rounded.WbSunny
        Season.WINTER -> Icons.Rounded.AcUnit
        Season.SPRING -> Icons.Rounded.Spa
        Season.AUTUMN -> Icons.Rounded.Cloud
    }
    val iconTint = when {
        weather == WeatherCondition.HOT_DRY || activeSeason == Season.SUMMER -> DueTodayAmber
        weather == WeatherCondition.COLD_RAINY || activeSeason == Season.WINTER -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("climate_settings_bar")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Icon(
                    imageVector = seasonIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${activeSeason.arabicName} • ${weather.arabicName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = WeatherSeasonAdvisor.getContextualTip(activeSeason, weather),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.climate_settings_title),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClimateSettingsDialog(
    climate: ClimateSettings,
    onUpdate: (ClimateSettings) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Thermostat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.climate_settings_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.climate_season_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SeasonSelectionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = climate.seasonMode == mode,
                            onClick = { onUpdate(climate.copy(seasonMode = mode)) },
                            label = { Text(mode.arabicName) },
                            modifier = Modifier.testTag("season_chip_${mode.name}")
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.climate_weather_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WeatherCondition.entries.forEach { condition ->
                        FilterChip(
                            selected = climate.weatherCondition == condition,
                            onClick = { onUpdate(climate.copy(weatherCondition = condition)) },
                            label = { Text(condition.arabicName) },
                            modifier = Modifier.testTag("weather_chip_${condition.name}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.climate_auto_adjust_label),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = climate.autoAdjustSchedule,
                        onCheckedChange = { enabled ->
                            onUpdate(climate.copy(autoAdjustSchedule = enabled))
                        },
                        modifier = Modifier.testTag("climate_auto_adjust_switch")
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_climate_dialog_button")
            ) {
                Text(text = stringResource(R.string.done))
            }
        }
    )
}
