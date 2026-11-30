package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClimateSettings
import com.example.data.PlantEntity
import com.example.data.PlantTipEntity
import com.example.data.PlantTipsCatalog
import com.example.data.WeatherSeasonAdvisor
import com.example.ui.components.PlantPhotoThumbnail

private val QUICK_PLANT_NAMES = listOf(
    "نعناع", "بوتس", "ريحان", "صبار", "لافندر", "فل", "مونستيرا", "جلد النمر"
)

data class PlantPrefill(
    val name: String,
    val wateringIntervalDays: Int,
    val fertilizingIntervalDays: Int,
    val photoUri: Uri?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPlantScreen(
    existingPlant: PlantEntity?,
    prefill: PlantPrefill? = null,
    climateSettings: ClimateSettings = ClimateSettings(),
    allTips: List<PlantTipEntity>,
    onBack: () -> Unit,
    onSave: (
        editingId: Long?,
        name: String,
        wateringDays: Int,
        fertilizingDays: Int,
        selectedPhotoUri: Uri?,
        existingPhotoPath: String?,
        removePhoto: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val isEditing = existingPlant != null
    var plantName by remember(existingPlant?.id, prefill) {
        mutableStateOf(existingPlant?.name ?: prefill?.name.orEmpty())
    }
    var nameError by remember { mutableStateOf(false) }
    var wateringDays by remember(existingPlant?.id, prefill) {
        mutableIntStateOf(existingPlant?.wateringIntervalDays ?: prefill?.wateringIntervalDays ?: 3)
    }
    var fertilizingDays by remember(existingPlant?.id, prefill) {
        mutableIntStateOf(existingPlant?.fertilizingIntervalDays ?: prefill?.fertilizingIntervalDays ?: 14)
    }
    var userCustomizedIntervals by remember(existingPlant?.id, prefill) {
        mutableStateOf(isEditing || prefill != null)
    }
    var selectedPhotoUri by remember(existingPlant?.id, prefill) {
        mutableStateOf(prefill?.photoUri)
    }
    var removePhoto by remember { mutableStateOf(false) }

    val effectivePhotoPath = if (removePhoto) null else existingPlant?.photoPath
    val hasPhoto = selectedPhotoUri != null || !effectivePhotoPath.isNullOrBlank()

    val matchedTip = remember(plantName, allTips) {
        PlantTipsCatalog.findBestMatch(plantName, allTips)
    }

    val activeSeason = climateSettings.activeSeason
    val activeWeather = climateSettings.weatherCondition

    val recommendedWaterDays = remember(matchedTip, activeSeason, activeWeather, climateSettings.autoAdjustSchedule) {
        matchedTip?.let {
            WeatherSeasonAdvisor.adjustedWateringDays(
                baseDays = it.suggestedWateringDays,
                season = activeSeason,
                weather = activeWeather,
                autoAdjust = climateSettings.autoAdjustSchedule
            )
        }
    }

    val recommendedFertilizeDays = remember(matchedTip, activeSeason, climateSettings.autoAdjustSchedule) {
        matchedTip?.let {
            WeatherSeasonAdvisor.adjustedFertilizingDays(
                baseDays = it.suggestedFertilizingDays,
                season = activeSeason,
                autoAdjust = climateSettings.autoAdjustSchedule
            )
        }
    }

    // Automatically apply recommended watering & fertilizing schedule when typing a matching plant name
    LaunchedEffect(matchedTip?.id, recommendedWaterDays, recommendedFertilizeDays) {
        if (!userCustomizedIntervals && recommendedWaterDays != null && recommendedFertilizeDays != null) {
            wateringDays = recommendedWaterDays
            fertilizingDays = recommendedFertilizeDays
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                selectedPhotoUri = uri
                removePhoto = false
            }
        }
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("add_edit_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.edit_plant else R.string.add_plant
                        ),
                        style = MaterialTheme.typography.titleLarge
                    )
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Photo Picker Section
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PlantPhotoThumbnail(
                            photoPath = effectivePhotoPath,
                            photoUri = selectedPhotoUri,
                            contentDescription = stringResource(R.string.choose_photo),
                            size = 84.dp,
                            cornerRadius = 18.dp
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pick_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (hasPhoto) R.string.change_photo else R.string.choose_photo
                                    )
                                )
                            }

                            if (hasPhoto) {
                                TextButton(
                                    onClick = {
                                        selectedPhotoUri = null
                                        removePhoto = true
                                    },
                                    modifier = Modifier.testTag("remove_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.remove_photo),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                // Plant Name Field & Suggestions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plantName,
                        onValueChange = {
                            plantName = it
                            if (it.isNotBlank()) nameError = false
                        },
                        label = { Text(stringResource(R.string.plant_name_label)) },
                        placeholder = { Text(stringResource(R.string.plant_name_hint)) },
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text(stringResource(R.string.plant_name_error)) }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plant_name_input")
                    )

                    if (!isEditing) {
                        Text(
                            text = stringResource(R.string.quick_suggestions),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QUICK_PLANT_NAMES.forEach { suggestion ->
                                FilterChip(
                                    selected = plantName.trim() == suggestion,
                                    onClick = {
                                        plantName = suggestion
                                        nameError = false
                                        userCustomizedIntervals = false
                                        val tip = PlantTipsCatalog.findBestMatch(suggestion, allTips)
                                        if (tip != null) {
                                            wateringDays = WeatherSeasonAdvisor.adjustedWateringDays(
                                                baseDays = tip.suggestedWateringDays,
                                                season = activeSeason,
                                                weather = activeWeather,
                                                autoAdjust = climateSettings.autoAdjustSchedule
                                            )
                                            fertilizingDays = WeatherSeasonAdvisor.adjustedFertilizingDays(
                                                baseDays = tip.suggestedFertilizingDays,
                                                season = activeSeason,
                                                autoAdjust = climateSettings.autoAdjustSchedule
                                            )
                                        }
                                    },
                                    label = { Text(suggestion) },
                                    modifier = Modifier.testTag("suggestion_chip_$suggestion")
                                )
                            }
                        }
                    }
                }

                // Matched Care Tip Preview Card
                AnimatedVisibility(visible = matchedTip != null) {
                    matchedTip?.let { tip ->
                        val recWater = recommendedWaterDays ?: tip.suggestedWateringDays
                        val recFert = recommendedFertilizeDays ?: tip.suggestedFertilizingDays
                        val needsApplyButton = wateringDays != recWater || fertilizingDays != recFert

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("suggested_tip_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TipsAndUpdates,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.suggested_tip_header, tip.plantName),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                Text(
                                    text = stringResource(
                                        R.string.climate_auto_applied_note,
                                        activeSeason.arabicName,
                                        activeWeather.arabicName
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Text(
                                    text = "• ${tip.lightTip}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "• ${tip.careTip}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )

                                if (needsApplyButton) {
                                    FilledTonalButton(
                                        onClick = {
                                            wateringDays = recWater
                                            fertilizingDays = recFert
                                            userCustomizedIntervals = false
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("apply_suggested_schedule_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.apply_suggested_schedule,
                                                recWater,
                                                recFert
                                            ),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Watering Interval Card
                IntervalSelectorCard(
                    title = stringResource(R.string.watering_interval_label),
                    icon = Icons.Rounded.WaterDrop,
                    days = wateringDays,
                    presets = listOf(1, 2, 3, 5, 7, 14),
                    onDaysChange = {
                        wateringDays = it.coerceIn(1, 365)
                        userCustomizedIntervals = true
                    },
                    testTagPrefix = "watering"
                )

                // Fertilizing Interval Card
                IntervalSelectorCard(
                    title = stringResource(R.string.fertilizing_interval_label),
                    icon = Icons.Rounded.Spa,
                    days = fertilizingDays,
                    presets = listOf(7, 14, 21, 30, 45, 60),
                    onDaysChange = {
                        fertilizingDays = it.coerceIn(1, 365)
                        userCustomizedIntervals = true
                    },
                    testTagPrefix = "fertilizing"
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (plantName.isBlank()) {
                            nameError = true
                        } else {
                            onSave(
                                existingPlant?.id,
                                plantName,
                                wateringDays,
                                fertilizingDays,
                                selectedPhotoUri,
                                existingPlant?.photoPath,
                                removePhoto
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_plant_button")
                ) {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.save_changes else R.string.save_plant
                        ),
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun IntervalSelectorCard(
    title: String,
    icon: ImageVector,
    days: Int,
    presets: List<Int>,
    onDaysChange: (Int) -> Unit,
    testTagPrefix: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = { if (days > 1) onDaysChange(days - 1) },
                    enabled = days > 1,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_decrease_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_decrease_days)
                    )
                }

                Text(
                    text = stringResource(R.string.every_x_days, days),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("${testTagPrefix}_value_text")
                )

                FilledTonalIconButton(
                    onClick = { onDaysChange(days + 1) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_increase_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_increase_days)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = days == preset,
                        onClick = { onDaysChange(preset) },
                        label = { Text("$preset ${stringResource(R.string.days_unit)}") }
                    )
                }
            }
        }
    }
}
