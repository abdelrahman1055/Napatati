package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.LibraryPlant
import com.example.data.PlantLibraryCategory
import com.example.data.PlantTipsCatalog
import com.example.data.Season
import com.example.data.SunRequirement
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.LibraryListSkeleton
import com.example.ui.components.rememberDebouncedValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantLibraryScreen(
    plants: List<LibraryPlant>,
    currentSeason: Season,
    onAddPlantFromLibrary: (LibraryPlant) -> Unit,
    onOpenProblemsForPlant: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    imageAssetMap: Map<String, String> = emptyMap(),
    isLoading: Boolean = false
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PlantLibraryCategory?>(null) }
    var filterNeedsSun by remember { mutableStateOf(false) }
    var filterLowWater by remember { mutableStateOf(false) }
    var selectedPlant by remember { mutableStateOf<LibraryPlant?>(null) }

    // Normalising 150 plants' names and keywords on every keystroke was the most
    // expensive thing this screen did while typing. The index is built once per
    // library load, and the query itself waits 300 ms for typing to settle.
    val normalizedSearchIndex = remember(plants) {
        plants.associate { plant ->
            plant.id to buildList {
                add(plant.name.arEg)
                add(plant.name.arStd)
                add(plant.name.en)
                add(plant.scientificName)
                addAll(plant.keywords)
            }.joinToString("\u0001") { PlantTipsCatalog.normalizeArabic(it) }
        }
    }

    val debouncedQuery = rememberDebouncedValue(searchQuery)

    val filteredPlants = remember(
        plants,
        normalizedSearchIndex,
        debouncedQuery,
        selectedCategory,
        filterNeedsSun,
        filterLowWater,
        language
    ) {
        val normQuery = PlantTipsCatalog.normalizeArabic(debouncedQuery)
        plants.filter { plant ->
            val catMatch = selectedCategory == null || plant.category == selectedCategory
            val sunMatch = !filterNeedsSun || plant.needsDirectSun
            val waterMatch = !filterLowWater || plant.lowWater
            val queryMatch = if (normQuery.isBlank()) {
                true
            } else {
                normalizedSearchIndex[plant.id]?.contains(normQuery) == true
            }
            catMatch && sunMatch && waterMatch && queryMatch
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text(
                            text = strings.libraryTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = strings.librarySubtitle(filteredPlants.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.librarySearchHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = strings.cancel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )

                Spacer(Modifier.height(10.dp))

                // Category chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(strings.libraryCatAll) },
                        modifier = Modifier.testTag("library_cat_all")
                    )
                    PlantLibraryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) null else cat
                            },
                            label = { Text(categoryLabel(strings, cat)) },
                            modifier = Modifier.testTag("library_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                // Attribute chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterNeedsSun,
                        onClick = { filterNeedsSun = !filterNeedsSun },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.WbSunny,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(strings.libraryFilterNeedsSun) },
                        modifier = Modifier.testTag("library_filter_sun")
                    )
                    FilterChip(
                        selected = filterLowWater,
                        onClick = { filterLowWater = !filterLowWater },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(strings.libraryFilterLowWater) },
                        modifier = Modifier.testTag("library_filter_low_water")
                    )
                }

                Spacer(Modifier.height(8.dp))

                if (isLoading) {
                    LibraryListSkeleton(
                        rows = 8,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 8.dp)
                    )
                } else if (filteredPlants.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFlorist,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = strings.libraryEmptyResults,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("library_plants_list")
                    ) {
                        items(filteredPlants, key = { it.id }) { plant ->
                            LibraryPlantCard(
                                plant = plant,
                                imageFilename = imageAssetMap[plant.id] ?: plant.imageAsset,
                                language = language,
                                strings = strings,
                                currentSeason = currentSeason,
                                onClick = { selectedPlant = plant },
                                onQuickAdd = { onAddPlantFromLibrary(plant) }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedPlant?.let { plant ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedPlant = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            LibraryPlantDetailSheet(
                plant = plant,
                imageFilename = imageAssetMap[plant.id] ?: plant.imageAsset,
                language = language,
                strings = strings,
                currentSeason = currentSeason,
                onAddToMyPlants = {
                    selectedPlant = null
                    onAddPlantFromLibrary(plant)
                },
                onOpenProblems = {
                    val name = plant.name.get(language)
                    selectedPlant = null
                    onOpenProblemsForPlant(name)
                }
            )
        }
    }
}

@Composable
private fun LibraryPlantCard(
    plant: LibraryPlant,
    imageFilename: String?,
    language: AppLanguage,
    strings: AppStrings,
    currentSeason: Season,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit
) {
    val accentColor = Color(plant.dominantColorHex)
    val seasonWaterDays = plant.wateringDays.forSeason(currentSeason)
    val sunLabel = when (plant.sunRequirement) {
        SunRequirement.FULL_SUN -> "☀️ ${strings.libraryFilterNeedsSun}"
        SunRequirement.PARTIAL_SUN -> "⛅"
        SunRequirement.INDIRECT_SHADE -> "🌤️"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("library_plant_card_${plant.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LibraryPlantAvatar(
                plant = plant,
                imageFilename = imageFilename,
                plantName = plant.name.get(language),
                accentColor = accentColor,
                backgroundAlpha = 0.14f,
                emojiSize = 28.sp,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = plant.name.get(language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = plant.scientificName,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "💧 ${strings.everyXDays(seasonWaterDays)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = sunLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onQuickAdd,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("library_quick_add_${plant.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.libraryAddPlantButton,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun LibraryPlantDetailSheet(
    plant: LibraryPlant,
    imageFilename: String?,
    language: AppLanguage,
    strings: AppStrings,
    currentSeason: Season,
    onAddToMyPlants: () -> Unit,
    onOpenProblems: () -> Unit
) {
    val accentColor = Color(plant.dominantColorHex)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LibraryPlantAvatar(
                plant = plant,
                imageFilename = imageFilename,
                plantName = plant.name.get(language),
                accentColor = accentColor,
                backgroundAlpha = 0.16f,
                emojiSize = 32.sp,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plant.name.get(language),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${plant.name.en} • ${plant.scientificName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = categoryLabel(strings, plant.category),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Seasonal watering breakdown
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.librarySeasonalWaterLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SeasonWaterBadge(strings.calendarSeasonSpring, plant.wateringDays.spring, currentSeason == Season.SPRING, strings)
                    SeasonWaterBadge(strings.calendarSeasonSummer, plant.wateringDays.summer, currentSeason == Season.SUMMER, strings)
                    SeasonWaterBadge(strings.calendarSeasonAutumn, plant.wateringDays.autumn, currentSeason == Season.AUTUMN, strings)
                    SeasonWaterBadge(strings.calendarSeasonWinter, plant.wateringDays.winter, currentSeason == Season.WINTER, strings)
                }
            }
        }

        LibraryInfoTile(Icons.Rounded.WaterDrop, strings.labelWateringMethod, plant.wateringGuide.get(language))
        LibraryInfoTile(Icons.Rounded.WbSunny, strings.labelSunExposure, plant.sunGuide.get(language))
        LibraryInfoTile(Icons.Rounded.Grass, strings.labelSoilType, plant.soil.get(language))
        LibraryInfoTile(Icons.Rounded.Spa, strings.labelFertilizing, plant.fertilizing.get(language))
        LibraryInfoTile(Icons.Rounded.ContentCut, strings.labelPruning, plant.pruning.get(language))
        LibraryInfoTile(Icons.Rounded.CalendarMonth, strings.labelPlantingWindow, plant.bestPlantingTime.get(language))
        LibraryInfoTile(Icons.Rounded.BugReport, strings.labelCommonPests, plant.pestsAndTreatment.get(language))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.libraryQuickTipLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = plant.quickTip.get(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        Button(
            onClick = onAddToMyPlants,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("library_add_plant_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.libraryAddPlantButton)
        }

        OutlinedButton(
            onClick = onOpenProblems,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("library_common_problems_button")
        ) {
            Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.commonProblemsForPlant)
        }
    }
}

@Composable
private fun SeasonWaterBadge(
    seasonName: String,
    days: Int,
    isCurrent: Boolean,
    strings: AppStrings
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (isCurrent) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = seasonName,
                style = MaterialTheme.typography.labelSmall,
                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = strings.everyXDays(days),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun LibraryInfoTile(
    icon: ImageVector,
    label: String,
    value: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun categoryLabel(strings: AppStrings, category: PlantLibraryCategory): String = when (category) {
    PlantLibraryCategory.ORNAMENTAL -> strings.libraryCatOrnamental
    PlantLibraryCategory.VEGETABLES -> strings.libraryCatVegetables
    PlantLibraryCategory.HERBS -> strings.libraryCatHerbs
    PlantLibraryCategory.FRUITS -> strings.libraryCatFruits
    PlantLibraryCategory.SUCCULENTS -> strings.libraryCatSucculents
    PlantLibraryCategory.ROSES -> strings.libraryCatRoses
}

@Composable
private fun LibraryPlantAvatar(
    plant: LibraryPlant,
    imageFilename: String?,
    plantName: String,
    accentColor: Color,
    backgroundAlpha: Float,
    emojiSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolvedAssetFile = remember(imageFilename) {
        imageFilename?.trim()?.takeIf { it.isNotEmpty() }
    }
    var loadState by remember(plant.id, resolvedAssetFile) { mutableStateOf(0) } // 0=idle/loading, 1=loaded, -1=failed
    val canAttemptAssetLoad = resolvedAssetFile != null && loadState != -1

    Box(
        modifier = modifier.background(accentColor.copy(alpha = backgroundAlpha)),
        contentAlignment = Alignment.Center
    ) {
        if (!canAttemptAssetLoad || loadState != 1) {
            Text(text = plant.icon, fontSize = emojiSize)
        }
        if (canAttemptAssetLoad && resolvedAssetFile != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data("file:///android_asset/$resolvedAssetFile")
                    .size(256)
                    .crossfade(true)
                    .build(),
                contentDescription = plantName,
                contentScale = ContentScale.Crop,
                onSuccess = { loadState = 1 },
                onError = { loadState = -1 },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
