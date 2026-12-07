package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ai.GeminiModelConfig
import com.example.data.ClimateSettings
import com.example.data.PlantEntity
import com.example.data.PlantPhotoStorage
import com.example.data.PlantTipEntity
import com.example.data.Season
import com.example.data.SeasonSelectionMode
import com.example.data.WeatherCondition
import com.example.data.WeatherSeasonAdvisor
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayContainer
import java.io.File
import java.util.Locale
import kotlin.math.abs

@Composable
fun rememberSkeletonBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_translate"
    )
    return Brush.linearGradient(
        colors = listOf(base.copy(alpha = 0.7f), highlight.copy(alpha = 0.95f), base.copy(alpha = 0.7f)),
        start = Offset(translate - 350f, translate - 350f),
        end = Offset(translate, translate)
    )
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(rememberSkeletonBrush())
    )
}

@Composable
fun PlantCardSkeleton(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("plant_card_skeleton"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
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
                SkeletonBox(modifier = Modifier.size(76.dp), cornerRadius = 18.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(20.dp), cornerRadius = 8.dp)
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.42f).height(26.dp), cornerRadius = 10.dp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SkeletonBox(modifier = Modifier.weight(1f).height(46.dp), cornerRadius = 14.dp)
                SkeletonBox(modifier = Modifier.width(108.dp).height(46.dp), cornerRadius = 14.dp)
            }
        }
    }
}

@Composable
fun PlantPhotoThumbnail(
    photoPath: String?,
    photoUri: Uri? = null,
    contentDescription: String,
    size: Dp,
    cornerRadius: Dp = 16.dp,
    useThumbnail: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedFilePath by produceState<String?>(
        initialValue = if (!useThumbnail) photoPath else null,
        key1 = photoPath,
        key2 = useThumbnail
    ) {
        value = when {
            photoPath.isNullOrBlank() -> null
            !useThumbnail -> photoPath
            else -> PlantPhotoStorage(context).getOrCreateThumbnailPath(photoPath) ?: photoPath
        }
    }
    var isImageLoading by remember(photoUri, resolvedFilePath) {
        mutableStateOf(photoUri != null || (!photoPath.isNullOrBlank() && File(photoPath).exists()))
    }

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
                        .apply {
                            if (useThumbnail) size(GeminiModelConfig.THUMBNAIL_MAX_DIMENSION_PX)
                        }
                        .crossfade(true)
                        .build(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    onLoading = { isImageLoading = true },
                    onSuccess = { isImageLoading = false },
                    onError = { isImageLoading = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
            !photoPath.isNullOrBlank() && File(photoPath).exists() -> {
                val targetPath = resolvedFilePath
                if (targetPath != null && File(targetPath).exists()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(targetPath))
                            .apply {
                                if (useThumbnail) size(GeminiModelConfig.THUMBNAIL_MAX_DIMENSION_PX)
                            }
                            .crossfade(true)
                            .build(),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        onLoading = { isImageLoading = true },
                        onSuccess = { isImageLoading = false },
                        onError = { isImageLoading = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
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

        if (isImageLoading && (photoUri != null || (!photoPath.isNullOrBlank() && File(photoPath).exists()))) {
            SkeletonBox(modifier = Modifier.fillMaxSize(), cornerRadius = cornerRadius)
        }
    }
}

@Composable
fun WateringStatusBadge(
    daysUntilWatering: Int,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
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
            text = strings.waterOverdueDays(abs(daysUntilWatering))
            icon = Icons.Rounded.WarningAmber
        }
        isDueToday -> {
            containerColor = DueTodayContainer
            contentColor = DueTodayAmber
            text = strings.waterToday
            icon = Icons.Rounded.WaterDrop
        }
        else -> {
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            contentColor = MaterialTheme.colorScheme.primary
            text = strings.waterAfterXDays(daysUntilWatering)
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
fun OptionalFertilizingTipDialog(
    plantName: String,
    matchedTip: PlantTipEntity?,
    onLogFertilized: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val body = buildString {
        if (matchedTip != null) {
            append(matchedTip.careTip)
            append("\n\n")
            append(strings.everyXDays(matchedTip.suggestedFertilizingDays))
        } else {
            append(strings.fertilizingTipDefaultBody)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Spa,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "${strings.fertilizingTipTitle} • $plantName",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    onLogFertilized()
                    onDismiss()
                },
                modifier = Modifier.testTag("optional_log_fertilize_button")
            ) {
                Text(strings.logFertilizedOptional)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_fertilizing_tip_button")
            ) {
                Text(strings.closeButton)
            }
        }
    )
}

@Composable
fun CareTipsCard(
    tip: PlantTipEntity?,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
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
                        text = strings.careTipsTitle,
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
                    label = strings.tipLightLabel,
                    body = tip.lightTip
                )
                TipRow(
                    icon = Icons.Rounded.WaterDrop,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    label = strings.tipWateringLabel,
                    body = tip.wateringTip
                )
                TipRow(
                    icon = Icons.Rounded.Spa,
                    iconTint = MaterialTheme.colorScheme.primary,
                    label = strings.tipExtraLabel,
                    body = tip.careTip
                )
            } else {
                Text(
                    text = strings.genericTipMessage,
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
    weeklyCalendarReminderEnabled: Boolean,
    onToggleReminder: (Boolean) -> Unit,
    onToggleWeeklyCalendar: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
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
                text = strings.reminderSettingsTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = strings.reminderTimeDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.reminderEnabledLabel,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.weeklyCalendarReminderLabel,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = strings.weeklyCalendarReminderDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = weeklyCalendarReminderEnabled,
                        onCheckedChange = onToggleWeeklyCalendar,
                        modifier = Modifier.testTag("weekly_reminder_toggle_switch")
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
                    Text(text = strings.testNotificationButton)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_reminder_dialog_button")
            ) {
                Text(text = strings.closeButton)
            }
        }
    )
}

@Composable
fun PoliteNotificationPermissionDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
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
                text = strings.politePermissionTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = strings.politePermissionBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onAllow,
                modifier = Modifier.testTag("polite_allow_notifications_button")
            ) {
                Text(strings.enableNotifications)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("polite_later_notifications_button")
            ) {
                Text(strings.laterButton)
            }
        }
    )
}

@Composable
fun CustomPlantRemindersDialog(
    plant: PlantEntity,
    onSave: (
        waterEnabled: Boolean,
        fertilizeEnabled: Boolean,
        pruneEnabled: Boolean,
        hour: Int,
        minute: Int,
        wateringDays: Int,
        fertilizingDays: Int,
        pruningDays: Int
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var waterEnabled by remember(plant) { mutableStateOf(plant.waterReminderEnabled) }
    var fertilizeEnabled by remember(plant) { mutableStateOf(plant.fertilizeReminderEnabled) }
    var pruneEnabled by remember(plant) { mutableStateOf(plant.pruneReminderEnabled) }
    var hour by remember(plant) { mutableIntStateOf(plant.reminderHour) }
    var minute by remember(plant) { mutableIntStateOf(plant.reminderMinute) }
    var wateringDays by remember(plant) { mutableIntStateOf(plant.wateringIntervalDays) }
    var fertilizingDays by remember(plant) { mutableIntStateOf(plant.fertilizingIntervalDays) }
    var pruningDays by remember(plant) { mutableIntStateOf(plant.pruningIntervalDays) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "${strings.customRemindersTitle} • ${plant.name}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Time stepper
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.reminderTimeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { hour = (hour + 23) % 24 },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = strings.cdDecreaseDays)
                                }
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", hour, minute),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FilledTonalIconButton(
                                    onClick = { hour = (hour + 1) % 24 },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.cdIncreaseDays)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { minute = (minute + 15) % 60 },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("+15m")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                ReminderSwitchAndDays(
                    label = strings.waterReminderToggle,
                    enabled = waterEnabled,
                    onToggle = { waterEnabled = it },
                    days = wateringDays,
                    daysLabel = strings.everyXDays(wateringDays),
                    onDaysChange = { wateringDays = it.coerceIn(1, 365) }
                )

                ReminderSwitchAndDays(
                    label = strings.fertilizeReminderToggle,
                    enabled = fertilizeEnabled,
                    onToggle = { fertilizeEnabled = it },
                    days = fertilizingDays,
                    daysLabel = strings.everyXDays(fertilizingDays),
                    onDaysChange = { fertilizingDays = it.coerceIn(1, 365) }
                )

                ReminderSwitchAndDays(
                    label = strings.pruneReminderToggle,
                    enabled = pruneEnabled,
                    onToggle = { pruneEnabled = it },
                    days = pruningDays,
                    daysLabel = strings.everyXDays(pruningDays),
                    onDaysChange = { pruningDays = it.coerceIn(1, 365) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        waterEnabled,
                        fertilizeEnabled,
                        pruneEnabled,
                        hour,
                        minute,
                        wateringDays,
                        fertilizingDays,
                        pruningDays
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("save_custom_reminders_button")
            ) {
                Text(strings.saveChanges)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun ReminderSwitchAndDays(
    label: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    days: Int,
    daysLabel: String,
    onDaysChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
        if (enabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = { if (days > 1) onDaysChange(days - 1) },
                    enabled = days > 1,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null)
                }
                Text(
                    text = daysLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FilledTonalIconButton(
                    onClick = { onDaysChange(days + 1) },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                }
            }
        }
    }
}

@Composable
fun DeletePlantDialog(
    plantName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.confirmDeleteTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = strings.confirmDeleteMessage(plantName),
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
                Text(text = strings.delete)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_button")
            ) {
                Text(text = strings.cancel)
            }
        }
    )
}

@Composable
fun ConfirmClearAllDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_clear_all_button")
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText)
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
    val strings = LocalAppStrings.current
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
                contentDescription = strings.climateSettingsTitle,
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
    val strings = LocalAppStrings.current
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
                text = strings.climateSettingsTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.climateSeasonLabel,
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
                    text = strings.climateWeatherLabel,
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
                        text = strings.climateAutoAdjustLabel,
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
                Text(text = strings.done)
            }
        }
    )
}
