package com.example.ui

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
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
import com.example.data.DiagnosisHistoryEntity
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DEFAULT_PAGE_SIZE
import com.example.ui.components.HistoryListSkeleton
import com.example.ui.components.LoadMoreRow
import com.example.ui.components.nextPageCount
import com.example.ui.components.rememberDebouncedValue
import com.example.ui.components.ConfirmClearAllDialog
import com.example.ui.components.PlantPhotoThumbnail
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayContainer
import com.example.ui.theme.OnDueTodayContainer
import java.text.SimpleDateFormat
import java.util.Date

enum class HistoryDateFilter {
    ALL,
    TODAY,
    WEEK,
    MONTH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosisHistoryScreen(
    items: List<DiagnosisHistoryEntity>,
    onDeleteItem: (DiagnosisHistoryEntity) -> Unit,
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
    var selectedItem by remember { mutableStateOf<DiagnosisHistoryEntity?>(null) }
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
                entry.diseaseName.contains(query, ignoreCase = true) ||
                entry.probableCause.contains(query, ignoreCase = true) ||
                entry.treatmentStepsText.contains(query, ignoreCase = true)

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
                        modifier = Modifier.testTag("diagnosis_history_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cdBack
                        )
                    }
                },
                title = {
                    Text(
                        text = strings.diagnosisHistoryTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearAllConfirm = true },
                            modifier = Modifier.testTag("diagnosis_clear_all_button")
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
                // Search & date filter header
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchHint) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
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
                            .testTag("diagnosis_history_search")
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
                            text = strings.historyEmptyDiagnosis,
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
                                    .testTag("diagnosis_history_card_${item.id}"),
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
                                        contentDescription = item.diseaseName,
                                        size = 72.dp,
                                        cornerRadius = 14.dp,
                                        useThumbnail = true
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = item.diseaseName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.severityLevel.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = DueTodayContainer
                                            ) {
                                                Text(
                                                    text = item.severityLevel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OnDueTodayContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.probableCause,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = dateFormatter.format(Date(item.timestampMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteItem(item) },
                                        modifier = Modifier.testTag("delete_diagnosis_history_${item.id}")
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
                            item(key = "diagnosis_load_more") {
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
                Icon(Icons.Rounded.Healing, contentDescription = null, tint = DueTodayAmber)
            },
            title = {
                Text(item.diseaseName, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!item.photoPath.isNullOrBlank()) {
                        PlantPhotoThumbnail(
                            photoPath = item.photoPath,
                            contentDescription = item.diseaseName,
                            size = 160.dp,
                            cornerRadius = 16.dp,
                            useThumbnail = false,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                    Text(
                        text = strings.labelProbableCause,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(item.probableCause, style = MaterialTheme.typography.bodyMedium)

                    if (item.treatmentStepsText.isNotBlank()) {
                        HorizontalDivider()
                        Text(
                            text = strings.labelTreatmentSteps,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        item.treatmentStepsText.lines().forEachIndexed { idx, step ->
                            if (step.isNotBlank()) {
                                Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    if (item.preventionTip.isNotBlank()) {
                        HorizontalDivider()
                        Text(
                            text = strings.labelPreventionTip,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(item.preventionTip, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedItem = null }) {
                    Text(strings.closeButton)
                }
            }
        )
    }

    if (showClearAllConfirm) {
        ConfirmClearAllDialog(
            title = strings.confirmClearAllTitle,
            message = strings.confirmClearDiagnosisMessage,
            confirmText = strings.clearAll,
            cancelText = strings.cancel,
            onConfirm = onClearAll,
            onDismiss = { showClearAllConfirm = false }
        )
    }
}
