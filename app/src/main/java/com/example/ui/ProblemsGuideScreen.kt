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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OfflineDiagnosisWizardCatalog
import com.example.data.PlantProblemEntry
import com.example.data.PlantProblemsRepository
import com.example.data.PlantTipsCatalog
import com.example.data.ProblemCategory
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.LibraryRowSkeleton
import com.example.ui.components.rememberDebouncedValue
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayContainer
import com.example.ui.theme.OnDueTodayContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProblemsGuideScreen(
    problems: List<PlantProblemEntry>,
    initialPlantFilter: String? = null,
    initialProblemId: String? = null,
    showBackButton: Boolean,
    onClearPlantFilter: () -> Unit,
    onConsumeInitialProblem: () -> Unit = {},
    onOpenAiDiagnose: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    if (showBackButton) {
        BackHandler { onBack() }
    } else {
        BackHandler { onBack() }
    }

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ProblemCategory?>(null) }
    var activePlantFilter by remember(initialPlantFilter) { mutableStateOf(initialPlantFilter) }
    var selectedProblem by remember { mutableStateOf<PlantProblemEntry?>(null) }
    var showWizard by remember { mutableStateOf(false) }

    LaunchedEffect(initialPlantFilter) {
        activePlantFilter = initialPlantFilter
    }

    LaunchedEffect(initialProblemId, problems) {
        if (!initialProblemId.isNullOrBlank() && problems.isNotEmpty()) {
            val matched = problems.firstOrNull { it.id == initialProblemId }
            if (matched != null) {
                selectedProblem = matched
                selectedCategory = matched.category
            }
            onConsumeInitialProblem()
        }
    }

    // The normalised search text for every problem is built once per guide load.
    // Rebuilding it on each keystroke meant hundreds of normalisation passes per letter.
    val normalizedSearchIndex = remember(problems) {
        problems.associate { entry ->
            entry.id to buildList {
                add(entry.title.arEg)
                add(entry.title.arStd)
                add(entry.title.en)
                add(entry.summary.arEg)
                add(entry.summary.arStd)
                add(entry.summary.en)
                addAll(entry.keywords)
                entry.probableCauses.forEach {
                    add(it.arEg)
                    add(it.arStd)
                    add(it.en)
                }
            }.joinToString("\u0001") { PlantTipsCatalog.normalizeArabic(it) }
        }
    }

    val debouncedQuery = rememberDebouncedValue(searchQuery)

    val filteredProblems = remember(
        problems,
        normalizedSearchIndex,
        debouncedQuery,
        selectedCategory,
        activePlantFilter
    ) {
        val normQuery = PlantTipsCatalog.normalizeArabic(debouncedQuery)
        problems.filter { entry ->
            val catMatch = selectedCategory == null || entry.category == selectedCategory
            val plantMatch = activePlantFilter.isNullOrBlank() ||
                PlantProblemsRepository.matchesPlantName(entry, activePlantFilter!!)
            val queryMatch = if (normQuery.isBlank()) {
                true
            } else {
                normalizedSearchIndex[entry.id]?.contains(normQuery) == true
            }
            catMatch && plantMatch && queryMatch
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = if (showBackButton) WindowInsets.safeDrawing else WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("problems_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.cdBack
                            )
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = strings.problemsTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = strings.problemsSubtitle,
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
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Diagnosis Assistant Hero Card (100% offline 5-question wizard)
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Psychology,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.problemsWizardTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = strings.problemsWizardSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Button(
                                onClick = { showWizard = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("problems_wizard_button")
                            ) {
                                Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.problemsWizardButton)
                            }
                        }
                    }
                }

                // Offline disclaimer + AI option link
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DueTodayContainer,
                        border = BorderStroke(1.dp, DueTodayAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = DueTodayAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.problemsOfflineNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnDueTodayContainer
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenAiDiagnose,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("problems_open_ai_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(strings.problemsGoToAiDiagnose, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Active plant filter notice if navigated from Plant Detail or Library
                if (!activePlantFilter.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.problemsFilteredForPlant(activePlantFilter!!),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    activePlantFilter = null
                                    onClearPlantFilter()
                                }) {
                                    Text(strings.problemsShowAllLink)
                                }
                            }
                        }
                    }
                }

                // Search bar & category chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(strings.problemsSearchHint) },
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
                                .testTag("problems_search_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("${strings.problemsCatAll} (${problems.size})") },
                                modifier = Modifier.testTag("problem_cat_all")
                            )
                            ProblemCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = if (selectedCategory == cat) null else cat
                                    },
                                    label = { Text(problemCategoryLabel(strings, cat)) },
                                    modifier = Modifier.testTag("problem_cat_${cat.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (isLoading) {
                    items(6, key = { "problem_skeleton_$it" }) {
                        LibraryRowSkeleton()
                    }
                } else {
                    items(filteredProblems, key = { it.id }) { problem ->
                        ProblemListCard(
                            problem = problem,
                            language = language,
                            strings = strings,
                            onClick = { selectedProblem = problem }
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    selectedProblem?.let { problem ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedProblem = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ProblemDetailSheet(
                problem = problem,
                language = language,
                strings = strings,
                onOpenAiDiagnose = {
                    selectedProblem = null
                    onOpenAiDiagnose()
                }
            )
        }
    }

    if (showWizard) {
        val wizardSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWizard = false },
            sheetState = wizardSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            OfflineDiagnosisWizardSheet(
                problems = problems,
                language = language,
                strings = strings,
                onSelectMatchedProblem = { matched ->
                    showWizard = false
                    selectedProblem = matched
                },
                onOpenAiDiagnose = {
                    showWizard = false
                    onOpenAiDiagnose()
                }
            )
        }
    }
}

@Composable
private fun ProblemListCard(
    problem: PlantProblemEntry,
    language: AppLanguage,
    strings: AppStrings,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("problem_card_${problem.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = problem.icon, fontSize = 24.sp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = problemCategoryLabel(strings, problem.category),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = problem.title.get(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = problem.summary.get(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProblemDetailSheet(
    problem: PlantProblemEntry,
    language: AppLanguage,
    strings: AppStrings,
    onOpenAiDiagnose: () -> Unit
) {
    val answers = remember(problem.id) { mutableStateMapOf<String, Boolean>() }
    val yesCount = answers.values.count { it }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(text = problem.icon, fontSize = 28.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = problem.title.get(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = problemCategoryLabel(strings, problem.category),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Symptoms card (الأعراض)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("problem_detail_symptoms_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.problemsSymptomsLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = problem.summary.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Probable causes ranked
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.problemsCausesRanked,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                problem.probableCauses.forEach { cause ->
                    Text(
                        text = cause.get(language),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Interactive Yes/No confirmation checklist
        if (problem.verificationChecks.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.problemsVerifyChecklist,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = strings.problemsMatchedYesCount(yesCount, problem.verificationChecks.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    problem.verificationChecks.forEach { check ->
                        val choice = answers[check.id]
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "• ${check.question.get(language)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = choice == true,
                                    onClick = { answers[check.id] = true },
                                    label = { Text(strings.problemsYes) },
                                    modifier = Modifier.testTag("check_yes_${check.id}")
                                )
                                FilterChip(
                                    selected = choice == false,
                                    onClick = { answers[check.id] = false },
                                    label = { Text(strings.problemsNo) },
                                    modifier = Modifier.testTag("check_no_${check.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Step-by-step treatment
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Healing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.problemsTreatmentSteps,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                problem.treatmentSteps.forEachIndexed { idx, step ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = step.get(language),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Prevention & When specialist
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.problemsPrevention,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = problem.prevention.get(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DueTodayContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = DueTodayAmber)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.problemsWhenSpecialist,
                        style = MaterialTheme.typography.labelLarge,
                        color = OnDueTodayContainer
                    )
                    Text(
                        text = problem.whenSpecialist.get(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnDueTodayContainer
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenAiDiagnose,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.problemsGoToAiDiagnose)
        }
    }
}

@Composable
private fun OfflineDiagnosisWizardSheet(
    problems: List<PlantProblemEntry>,
    language: AppLanguage,
    strings: AppStrings,
    onSelectMatchedProblem: (PlantProblemEntry) -> Unit,
    onOpenAiDiagnose: () -> Unit
) {
    val questions = OfflineDiagnosisWizardCatalog.questions
    var currentIndex by remember { mutableIntStateOf(0) }
    val selectedSignals = remember { mutableStateMapOf<String, String>() }
    var showResults by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!showResults) {
            val q = questions[currentIndex]
            val currentChoice = selectedSignals[q.id]

            Text(
                text = strings.problemsWizardTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.problemsWizardStep(currentIndex + 1, questions.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = q.prompt.get(language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            q.options.forEach { option ->
                val isSelected = currentChoice == option.signal
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    },
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedSignals[q.id] = option.signal
                            if (currentIndex < questions.lastIndex) {
                                currentIndex++
                            } else {
                                showResults = true
                            }
                        }
                        .testTag("wizard_option_${option.signal}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = option.label.get(language),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (currentIndex > 0) {
                    OutlinedButton(
                        onClick = { currentIndex-- },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.cdBack)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                Button(
                    onClick = {
                        if (currentIndex < questions.lastIndex) {
                            currentIndex++
                        } else {
                            showResults = true
                        }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("wizard_next_button")
                ) {
                    Text(strings.problemsWizardShowResults)
                }
            }
        } else {
            val matches = remember(problems, selectedSignals.values.toSet()) {
                OfflineDiagnosisWizardCatalog.diagnose(problems, selectedSignals.values.toSet())
            }
            Text(
                text = strings.problemsWizardResultsTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            matches.forEach { scored ->
                ProblemListCard(
                    problem = scored.problem,
                    language = language,
                    strings = strings,
                    onClick = { onSelectMatchedProblem(scored.problem) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        selectedSignals.clear()
                        currentIndex = 0
                        showResults = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.problemsWizardReset)
                }
                Button(
                    onClick = onOpenAiDiagnose,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.navDiagnose)
                }
            }
        }
    }
}

private fun problemCategoryLabel(strings: AppStrings, category: ProblemCategory): String = when (category) {
    ProblemCategory.LEAVES -> strings.problemsCatLeaves
    ProblemCategory.ROOTS_SOIL -> strings.problemsCatRootsSoil
    ProblemCategory.STEMS -> strings.problemsCatStems
    ProblemCategory.PESTS -> strings.problemsCatPests
    ProblemCategory.GROWTH -> strings.problemsCatGrowth
    ProblemCategory.ENVIRONMENT -> strings.problemsCatEnvironment
}
