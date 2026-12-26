package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.IdentificationHistoryEntity
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DEFAULT_PAGE_SIZE
import com.example.ui.components.HistoryListSkeleton
import com.example.ui.components.LoadMoreRow
import com.example.ui.components.nextPageCount
import com.example.ui.components.rememberDebouncedValue
import com.example.ui.components.ConfirmClearAllDialog
import com.example.ui.components.PlantPhotoThumbnail
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdentificationHistoryScreen(
    items: List<IdentificationHistoryEntity>,
    onAddToMyPlants: (PlantPrefill) -> Unit,
    onDeleteItem: (IdentificationHistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(HistoryDateFilter.ALL) }
    var selectedItem by remember { mutableStateOf<IdentificationHistoryEntity?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var visibleCount by remember { mutableIntStateOf(DEFAULT_PAGE_SIZE) }
    val debouncedQuery = rememberDebouncedValue(searchQuery)

    // A new search or filter starts again from the first page.
    LaunchedEffect(debouncedQuery, dateFilter) {
        visibleCount = DEFAULT_PAGE_SIZE
    }

    val dateFormatter = remember(language) {
        SimpleDateFormat("d MMM yyyy • hh:mm a", language.toLocale())
    }

    val filteredItems = remember(items, debouncedQuery, dateFilter) {
        val today = DateUtils.todayEpochDay()
        val query = debouncedQuery.trim()
        items.filter { entry ->
            val matchesQuery = query.isEmpty() ||
                entry.arabicName.contains(query, ignoreCase = true) ||
                entry.englishName.contains(query, ignoreCase = true) ||
                entry.wateringMethod.contains(query, ignoreCase = true)

            val entryEpoch = DateUtils.todayEpochDay(entry.timestampMillis)
            val diffDays = (today - entryEpoch).coerceAtLeast(0L)
            val matchesDate = when (dateFilter) {
                HistoryDateFilter.ALL -> true
                HistoryDateFilter.TODAY -> diffDays == 0L
                HistoryDateFilter.WEEK -> diffDays <= 7L
                HistoryDateFilter.MONTH -> diffDays <= 30L
            }
            matchesQuery && matchesDate
        }
    }

    val visibleItems = remember(filteredItems, visibleCount) {
        filteredItems.take(visibleCount)
    }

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
                        modifier = Modifier.testTag("identification_history_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cdBack
                        )
                    }
                },
                title = {
                    Text(
                        text = strings.identificationHistoryTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearAllConfirm = true },
                            modifier = Modifier.testTag("identification_clear_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.clearAll,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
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
                    .widthIn(max = 640.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("identification_history_search")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryDateFilter.entries.forEach { filter ->
                            val label = when (filter) {
                                HistoryDateFilter.ALL -> strings.dateFilterAll
                                HistoryDateFilter.TODAY -> strings.dateFilterToday
                                HistoryDateFilter.WEEK -> strings.dateFilterWeek
                                HistoryDateFilter.MONTH -> strings.dateFilterMonth
                            }
                            FilterChip(
                                selected = dateFilter == filter,
                                onClick = { dateFilter = filter },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (isLoading) {
                    HistoryListSkeleton(rows = 6)
                } else if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.historyEmptyIdentification,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(visibleItems, key = { it.id }) { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { selectedItem = item }
                                    .testTag("identification_history_card_${item.id}"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PlantPhotoThumbnail(
                                        photoPath = item.photoPath,
                                        contentDescription = item.arabicName,
                                        size = 72.dp,
                                        cornerRadius = 14.dp,
                                        useThumbnail = true
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = item.arabicName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.englishName.isNotBlank()) {
                                            Text(
                                                text = item.englishName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = strings.everyXDays(item.wateringIntervalDays),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = dateFormatter.format(Date(item.timestampMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteItem(item) },
                                        modifier = Modifier.testTag("delete_identification_history_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                        if (visibleItems.size < filteredItems.size) {
                            item(key = "identification_load_more") {
                                LoadMoreRow(
                                    label = strings.loadMore,
                                    onClick = { visibleCount = nextPageCount(visibleCount) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedItem = null },
            icon = {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            title = {
                Column {
                    Text(item.arabicName, fontWeight = FontWeight.Bold)
                    if (item.englishName.isNotBlank()) {
                        Text(
                            text = item.englishName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!item.photoPath.isNullOrBlank()) {
                        PlantPhotoThumbnail(
                            photoPath = item.photoPath,
                            contentDescription = item.arabicName,
                            size = 150.dp,
                            cornerRadius = 16.dp,
                            useThumbnail = false,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                    HistoryField(strings.labelWateringMethod, "${item.wateringMethod} (${strings.everyXDays(item.wateringIntervalDays)})")
                    HistoryField(strings.labelSunExposure, item.sunExposure)
                    HistoryField(strings.labelSoilType, item.soilType)
                    HistoryField(strings.labelFertilizing, item.fertilizingInfo)
                    HistoryField(strings.labelTemperature, item.temperatureRange)
                    HistoryField(strings.labelSeasonalAdvice, item.seasonalAdvice)
                    if (item.tipsText.isNotBlank()) {
                        HistoryField(strings.labelTipsAndProblems, item.tipsText)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val photoUri = item.photoPath?.takeIf { File(it).exists() }?.let { Uri.fromFile(File(it)) }
                        onAddToMyPlants(
                            PlantPrefill(
                                name = item.arabicName,
                                wateringIntervalDays = item.wateringIntervalDays,
                                fertilizingIntervalDays = item.fertilizingIntervalDays,
                                photoUri = photoUri
                            )
                        )
                        selectedItem = null
                    },
                    modifier = Modifier.testTag("identification_history_add_plant")
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.addToMyPlants)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedItem = null }) {
                    Text(strings.closeButton)
                }
            }
        )
    }

    if (showClearAllConfirm) {
        ConfirmClearAllDialog(
            title = strings.confirmClearAllTitle,
            message = strings.confirmClearIdentificationMessage,
            confirmText = strings.clearAll,
            cancelText = strings.cancel,
            onConfirm = onClearAll,
            onDismiss = { showClearAllConfirm = false }
        )
    }
}

@Composable
private fun HistoryField(label: String, value: String) {
    if (value.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
        HorizontalDivider(
            modifier = Modifier.padding(top = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    }
}
