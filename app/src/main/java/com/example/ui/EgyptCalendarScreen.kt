package com.example.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CalendarActivityType
import com.example.data.CalendarCategory
import com.example.data.CalendarSeasonFilter
import com.example.data.DateUtils
import com.example.data.EgyptPlantingCalendar
import com.example.data.EgyptPlantingEntry
import com.example.data.PlantItem
import com.example.data.PlantTipsCatalog
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings

private data class DayActivitySummary(
    val dayOfMonth: Int,
    val wateringPlants: List<String>,
    val fertilizingPlants: List<String>,
    val pruningPlants: List<String>,
    val seasonalPlantCount: Int
) {
    val hasAnyUserTask: Boolean
        get() = wateringPlants.isNotEmpty() || fertilizingPlants.isNotEmpty() || pruningPlants.isNotEmpty()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EgyptCalendarScreen(
    existingPlants: List<PlantItem>,
    onAddPlantFromCalendar: (EgyptPlantingEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val currentMonth = remember { EgyptPlantingCalendar.currentMonthNumber() }
    val currentYear = remember { EgyptPlantingCalendar.currentYearNumber() }
    val todayEpoch = remember { DateUtils.todayEpochDay() }

    var selectedMonth by remember { mutableIntStateOf(currentMonth) }
    var selectedCategory by remember { mutableStateOf(CalendarCategory.ALL) }
    var selectedSeason by remember { mutableStateOf(CalendarSeasonFilter.ALL) }
    var selectedActivity by remember { mutableStateOf(CalendarActivityType.ALL) }

    var selectedPlantDetail by remember { mutableStateOf<EgyptPlantingEntry?>(null) }
    var selectedDaySummary by remember { mutableStateOf<DayActivitySummary?>(null) }

    val filteredEntries = remember(selectedMonth, selectedCategory, selectedSeason, selectedActivity) {
        EgyptPlantingCalendar.filterEntries(
            month = selectedMonth,
            category = selectedCategory,
            season = selectedSeason,
            activity = selectedActivity
        )
    }

    val existingPlantNames = remember(existingPlants) {
        existingPlants.map { PlantTipsCatalog.normalizeArabic(it.entity.name) }.toSet()
    }

    val daysInSelectedMonth = remember(currentYear, selectedMonth) {
        EgyptPlantingCalendar.daysInMonth(currentYear, selectedMonth)
    }

    val dayActivities = remember(
        currentYear,
        selectedMonth,
        daysInSelectedMonth,
        existingPlants,
        filteredEntries.size
    ) {
        val seasonalPlantableCount = EgyptPlantingCalendar.filterEntries(
            month = selectedMonth,
            activity = CalendarActivityType.PLANT
        ).size

        (1..daysInSelectedMonth).associateWith { day ->
            val dayEpoch = DateUtils.epochDayFor(currentYear, selectedMonth, day)
            val watering = mutableListOf<String>()
            val fertilizing = mutableListOf<String>()
            val pruning = mutableListOf<String>()

            existingPlants.forEach { item ->
                val e = item.entity
                val waterStep = item.effectiveWateringIntervalDays.coerceAtLeast(1)
                if (dayEpoch >= e.lastWateredEpochDay &&
                    (dayEpoch - e.lastWateredEpochDay) % waterStep == 0L
                ) {
                    watering += e.name
                }

                val fertStep = item.effectiveFertilizingIntervalDays.coerceAtLeast(1)
                if (dayEpoch >= e.lastFertilizedEpochDay &&
                    (dayEpoch - e.lastFertilizedEpochDay) % fertStep == 0L
                ) {
                    fertilizing += e.name
                }

                val pruneBase = if (e.lastPrunedEpochDay > 0L) e.lastPrunedEpochDay else e.lastWateredEpochDay
                val pruneStep = e.pruningIntervalDays.coerceAtLeast(1)
                if (dayEpoch >= pruneBase &&
                    (dayEpoch - pruneBase) % pruneStep == 0L
                ) {
                    pruning += e.name
                }
            }

            DayActivitySummary(
                dayOfMonth = day,
                wateringPlants = watering,
                fertilizingPlants = fertilizing,
                pruningPlants = pruning,
                seasonalPlantCount = seasonalPlantableCount
            )
        }
    }

    val monthScrollState = rememberLazyListState()
    LaunchedEffect(Unit) {
        monthScrollState.scrollToItem((currentMonth - 1).coerceAtLeast(0))
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                ),
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.egyptCalendarTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = strings.egyptCalendarSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 12-Month Strip
                item {
                    LazyRow(
                        state = monthScrollState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(EgyptPlantingCalendar.monthNames, key = { it.first }) { (monthNum, _) ->
                            val isSelected = monthNum == selectedMonth
                            val isCurrent = monthNum == currentMonth
                            val localizedMonth = EgyptPlantingCalendar.monthName(monthNum, language)
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedMonth = monthNum },
                                modifier = Modifier.testTag("calendar_month_$monthNum"),
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = localizedMonth,
                                            fontWeight = if (isSelected || isCurrent) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (isCurrent) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = strings.currentMonthBadge,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                // Current month callout banner
                if (selectedMonth == currentMonth) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${strings.currentMonthBadge} • ${EgyptPlantingCalendar.monthName(currentMonth, language)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // Large Interactive Monthly Grid for user's plants & seasonal tasks
                item {
                    MonthlyCareGridCard(
                        year = currentYear,
                        month = selectedMonth,
                        monthTitle = EgyptPlantingCalendar.monthName(selectedMonth, language),
                        todayEpoch = todayEpoch,
                        saturdayStart = language.isRtl,
                        dayActivities = dayActivities,
                        strings = strings,
                        onDayClick = { daySummary -> selectedDaySummary = daySummary },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // Filters: Activity + Category + Season
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Activity chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CalendarActivityType.entries.forEach { act ->
                                val label = when (act) {
                                    CalendarActivityType.ALL -> strings.calendarActivityAll
                                    CalendarActivityType.PLANT -> strings.calendarActivityPlant
                                    CalendarActivityType.PRUNE -> strings.calendarActivityPrune
                                    CalendarActivityType.FERTILIZE -> strings.calendarActivityFertilize
                                    CalendarActivityType.HARVEST -> strings.calendarActivityHarvest
                                }
                                FilterChip(
                                    selected = selectedActivity == act,
                                    onClick = { selectedActivity = act },
                                    modifier = Modifier.testTag("calendar_activity_${act.name}"),
                                    label = { Text(label) }
                                )
                            }
                        }

                        // Category chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CalendarCategory.entries.forEach { cat ->
                                val label = when (cat) {
                                    CalendarCategory.ALL -> strings.calendarCatAll
                                    CalendarCategory.VEGETABLES -> strings.calendarCatVegetables
                                    CalendarCategory.FRUITS -> strings.calendarCatFruits
                                    CalendarCategory.ORNAMENTALS -> strings.calendarCatOrnamentals
                                    CalendarCategory.HERBS -> strings.calendarCatHerbs
                                }
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    modifier = Modifier.testTag("calendar_cat_${cat.name}"),
                                    label = { Text(label) }
                                )
                            }
                        }

                        // Season chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CalendarSeasonFilter.entries.forEach { seasonFilter ->
                                val label = when (seasonFilter) {
                                    CalendarSeasonFilter.ALL -> strings.calendarSeasonAll
                                    CalendarSeasonFilter.SPRING -> strings.calendarSeasonSpring
                                    CalendarSeasonFilter.SUMMER -> strings.calendarSeasonSummer
                                    CalendarSeasonFilter.AUTUMN -> strings.calendarSeasonAutumn
                                    CalendarSeasonFilter.WINTER -> strings.calendarSeasonWinter
                                }
                                FilterChip(
                                    selected = selectedSeason == seasonFilter,
                                    onClick = {
                                        selectedSeason = seasonFilter
                                        if (seasonFilter != CalendarSeasonFilter.ALL &&
                                            selectedMonth !in seasonFilter.months
                                        ) {
                                            selectedMonth = seasonFilter.months.first()
                                        }
                                    },
                                    modifier = Modifier.testTag("calendar_season_${seasonFilter.name}"),
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                // Crop list
                if (filteredEntries.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = strings.calendarNoTasksOnDay,
                                modifier = Modifier.padding(20.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val alreadyAdded = PlantTipsCatalog.normalizeArabic(entry.name) in existingPlantNames
                        EgyptPlantCard(
                            entry = entry,
                            selectedMonth = selectedMonth,
                            alreadyAdded = alreadyAdded,
                            strings = strings,
                            onCardClick = { selectedPlantDetail = entry },
                            onAddClick = { onAddPlantFromCalendar(entry) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    // Plant Detail Modal
    selectedPlantDetail?.let { entry ->
        val alreadyAdded = PlantTipsCatalog.normalizeArabic(entry.name) in existingPlantNames
        CalendarPlantDetailDialog(
            entry = entry,
            alreadyAdded = alreadyAdded,
            strings = strings,
            onDismiss = { selectedPlantDetail = null },
            onAddToMyPlants = {
                onAddPlantFromCalendar(entry)
                selectedPlantDetail = null
            }
        )
    }

    // Day Details Modal
    selectedDaySummary?.let { daySummary ->
        val monthTitle = EgyptPlantingCalendar.monthName(selectedMonth, language)
        AlertDialog(
            onDismissRequest = { selectedDaySummary = null },
            title = {
                Text(
                    text = strings.calendarDayDetailsTitle(daySummary.dayOfMonth, monthTitle),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!daySummary.hasAnyUserTask && daySummary.seasonalPlantCount == 0) {
                        Text(strings.calendarNoTasksOnDay)
                    } else {
                        if (daySummary.wateringPlants.isNotEmpty()) {
                            DayTaskRow(
                                dotColor = Color(0xFF1976D2),
                                label = strings.calendarLegendWater,
                                value = daySummary.wateringPlants.joinToString("، ")
                            )
                        }
                        if (daySummary.fertilizingPlants.isNotEmpty()) {
                            DayTaskRow(
                                dotColor = Color(0xFFE65100),
                                label = strings.calendarLegendFertilize,
                                value = daySummary.fertilizingPlants.joinToString("، ")
                            )
                        }
                        if (daySummary.pruningPlants.isNotEmpty()) {
                            DayTaskRow(
                                dotColor = Color(0xFF7B1FA2),
                                label = strings.calendarLegendPrune,
                                value = daySummary.pruningPlants.joinToString("، ")
                            )
                        }
                        if (daySummary.seasonalPlantCount > 0) {
                            DayTaskRow(
                                dotColor = Color(0xFF2E7D32),
                                label = strings.calendarLegendPlant,
                                value = "${daySummary.seasonalPlantCount}"
                            )
                        }
                        if (!daySummary.hasAnyUserTask) {
                            Text(
                                text = strings.calendarNoTasksOnDay,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDaySummary = null }) {
                    Text(strings.closeButton)
                }
            }
        )
    }
}

@Composable
private fun MonthlyCareGridCard(
    year: Int,
    month: Int,
    monthTitle: String,
    todayEpoch: Long,
    saturdayStart: Boolean,
    dayActivities: Map<Int, DayActivitySummary>,
    strings: AppStrings,
    onDayClick: (DayActivitySummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val daysCount = EgyptPlantingCalendar.daysInMonth(year, month)
    val startOffset = EgyptPlantingCalendar.firstDayOffsetInWeek(year, month, saturdayStart)
    val dayHeaders = if (saturdayStart) {
        listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")
    } else {
        listOf("M", "T", "W", "T", "F", "S", "S")
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.calendarMonthlyGridTitle} • $monthTitle $year",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LegendChip(color = Color(0xFF1976D2), label = strings.calendarLegendWater)
                LegendChip(color = Color(0xFFE65100), label = strings.calendarLegendFertilize)
                LegendChip(color = Color(0xFF7B1FA2), label = strings.calendarLegendPrune)
                LegendChip(color = Color(0xFF2E7D32), label = strings.calendarLegendPlant)
            }

            // Day of week headers
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { header ->
                    Text(
                        text = header,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Calendar cells (7 columns)
            val totalCells = startOffset + daysCount
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (rowIdx in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (colIdx in 0 until 7) {
                            val cellIndex = rowIdx * 7 + colIdx
                            val dayNum = cellIndex - startOffset + 1
                            if (dayNum in 1..daysCount) {
                                val summary = dayActivities[dayNum] ?: DayActivitySummary(
                                    dayOfMonth = dayNum,
                                    wateringPlants = emptyList(),
                                    fertilizingPlants = emptyList(),
                                    pruningPlants = emptyList(),
                                    seasonalPlantCount = 0
                                )
                                val dayEpoch = DateUtils.epochDayFor(year, month, dayNum)
                                val isToday = dayEpoch == todayEpoch
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onDayClick(summary) }
                                        .testTag("calendar_day_$dayNum"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        summary.hasAnyUserTask -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        else -> Color.Transparent
                                    },
                                    border = if (isToday) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isToday) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            if (summary.wateringPlants.isNotEmpty()) {
                                                ColorDot(Color(0xFF1976D2))
                                            }
                                            if (summary.fertilizingPlants.isNotEmpty()) {
                                                ColorDot(Color(0xFFE65100))
                                            }
                                            if (summary.pruningPlants.isNotEmpty()) {
                                                ColorDot(Color(0xFF7B1FA2))
                                            }
                                            if (!summary.hasAnyUserTask && summary.seasonalPlantCount > 0 && dayNum % 5 == 1) {
                                                ColorDot(Color(0xFF2E7D32))
                                            }
                                        }
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.weight(1f).height(48.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DayTaskRow(dotColor: Color, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EgyptPlantCard(
    entry: EgyptPlantingEntry,
    selectedMonth: Int,
    alreadyAdded: Boolean,
    strings: AppStrings,
    onCardClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("calendar_plant_${entry.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val catLabel = when (entry.categoryType) {
                            CalendarCategory.VEGETABLES -> strings.calendarCatVegetables
                            CalendarCategory.FRUITS -> strings.calendarCatFruits
                            CalendarCategory.ORNAMENTALS -> strings.calendarCatOrnamentals
                            CalendarCategory.HERBS -> strings.calendarCatHerbs
                            CalendarCategory.ALL -> entry.category
                        }
                        ActivityBadge(catLabel, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)

                        if (selectedMonth in entry.plantMonths) {
                            ActivityBadge(strings.calendarActivityPlant, Color(0xFF2E7D32).copy(alpha = 0.14f), Color(0xFF1B5E20))
                        }
                        if (selectedMonth in entry.pruneMonths) {
                            ActivityBadge(strings.calendarActivityPrune, Color(0xFF7B1FA2).copy(alpha = 0.14f), Color(0xFF6A1B9A))
                        }
                        if (selectedMonth in entry.fertilizeMonths) {
                            ActivityBadge(strings.calendarActivityFertilize, Color(0xFFE65100).copy(alpha = 0.14f), Color(0xFFBF360C))
                        }
                        if (selectedMonth in entry.harvestMonths) {
                            ActivityBadge(strings.calendarActivityHarvest, Color(0xFFF57F17).copy(alpha = 0.16f), Color(0xFFE65100))
                        }
                    }
                }
            }

            Text(
                text = entry.plantingMethod,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalendarStatPill(
                    icon = Icons.Rounded.Height,
                    label = strings.labelSeedDepth,
                    value = entry.seedDepth,
                    modifier = Modifier.weight(1f)
                )
                CalendarStatPill(
                    icon = Icons.Rounded.HourglassBottom,
                    label = strings.labelGerminationTime,
                    value = entry.germinationDuration,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAddClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calendar_add_${entry.id}"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (alreadyAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (alreadyAdded) strings.alreadyInGardenBadge else strings.addFromCalendarButton,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityBadge(text: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CalendarStatPill(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CalendarPlantDetailDialog(
    entry: EgyptPlantingEntry,
    alreadyAdded: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onAddToMyPlants: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(entry.name, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailRow(Icons.Rounded.Schedule, strings.labelPlantingWindow, entry.plantingWindow)
                DetailRow(Icons.Rounded.Grass, strings.labelPlantingMethod, entry.plantingMethod)
                DetailRow(Icons.Rounded.WaterDrop, strings.labelWateringMethod, entry.wateringGuide)
                DetailRow(Icons.Rounded.WbSunny, strings.labelSunExposure, entry.sunRequirement)
                DetailRow(Icons.Rounded.Spa, strings.labelSoilType, entry.soilType)
                DetailRow(Icons.Rounded.Straighten, strings.labelSpacing, entry.spacing)
                DetailRow(Icons.Rounded.Height, strings.labelSeedDepth, entry.seedDepth)
                DetailRow(Icons.Rounded.HourglassBottom, strings.labelGrowthDuration, "${entry.germinationDuration} • ${entry.growthDuration}")
                DetailRow(Icons.Rounded.BugReport, strings.labelCommonPests, entry.commonPestsAndDiseases)
            }
        },
        confirmButton = {
            Button(onClick = onAddToMyPlants) {
                Icon(if (alreadyAdded) Icons.Rounded.Check else Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(strings.addFromCalendarButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeButton)
            }
        }
    )
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        HorizontalDivider(
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    }
}
