package com.example.offbyone.feature.practice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offbyone.core.ui.components.AestheticCard
import com.example.offbyone.core.ui.components.BentoActionTile
import com.example.offbyone.core.ui.components.DifficultyBadge
import com.example.offbyone.core.ui.components.MonochromePillChip
import com.example.offbyone.core.ui.components.PracticeOnlyBadge
import com.example.offbyone.core.ui.components.TactileButton
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.example.offbyone.core.ui.theme.MonoTabularStyle
import com.example.offbyone.domain.model.ProblemStatus
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.SyncState
import com.example.offbyone.domain.model.UserProgress
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    contentPadding: PaddingValues,
    onOpenProblem: (String) -> Unit,
    onOpenPatternSprint: () -> Unit,
    onOpenParsons: () -> Unit,
    viewModel: PracticeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantics = LocalSemanticColors.current
    val isRefreshing = state.syncState is SyncState.Syncing
    var patternMenuExpanded by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Practice",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refreshCatalog,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            val activeProblems = state.randomBatch?.problems ?: state.problems

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick-launch Bento Drill Cards
                item(key = "drills_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoActionTile(
                            title = "Pattern Sprint",
                            subtitle = state.manifest?.let {
                                val unit = if (it.totalPatternDrills == 1) "drill" else "drills"
                                "${it.totalPatternDrills} $unit · 60s"
                            } ?: "60s recognition",
                            icon = Icons.Outlined.Bolt,
                            accentColor = semantics.streakText,
                            accentContainer = semantics.streakContainer,
                            onClick = onOpenPatternSprint,
                            modifier = Modifier.weight(1f)
                        )
                        BentoActionTile(
                            title = "Parsons Puzzle",
                            subtitle = state.manifest?.let {
                                val unit = if (it.totalParsonsDrills == 1) "drill" else "drills"
                                "${it.totalParsonsDrills} $unit · Indent"
                            } ?: "Order & indent",
                            icon = Icons.Outlined.Extension,
                            accentColor = semantics.easyText,
                            accentContainer = semantics.easyContainer,
                            onClick = onOpenParsons,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Offline FTS4 Search Bar
                item(key = "search_bar") {
                    OutlinedTextField(
                        value = state.filter.query,
                        onValueChange = {
                            viewModel.clearRandomBatch()
                            viewModel.onQueryChanged(it)
                        },
                        placeholder = { Text("Search title, pattern, or topic…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.filter.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onQueryChanged("") }) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Gamified Pill Filter Chips
                item(key = "filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonochromePillChip(
                            selected = state.randomBatch != null,
                            label = if (state.isRandomLoading) "Shuffling…" else "Random 10",
                            leadingIcon = Icons.Outlined.Casino,
                            onClick = {
                                if (state.randomBatch != null) {
                                    viewModel.clearRandomBatch()
                                } else {
                                    viewModel.drawRandomBatch(10)
                                }
                            }
                        )

                        MonochromePillChip(
                            selected = state.filter.judgeOnly && state.randomBatch == null,
                            label = buildString {
                                append("Judge")
                                state.manifest?.totalVerifiedPythonJudges?.let { append(" ($it)") }
                            },
                            leadingIcon = Icons.Outlined.Code,
                            onClick = {
                                viewModel.clearRandomBatch()
                                viewModel.toggleJudgeOnly()
                            }
                        )

                        listOf("Easy", "Medium", "Hard").forEach { diff ->
                            MonochromePillChip(
                                selected = state.filter.difficulty == diff,
                                label = diff,
                                onClick = {
                                    viewModel.setDifficulty(diff)
                                    if (state.randomBatch != null) {
                                        viewModel.drawRandomBatch(10)
                                    }
                                }
                            )
                        }

                        MonochromePillChip(
                            selected = state.filter.bookmarkedOnly,
                            label = "Bookmarked",
                            onClick = {
                                viewModel.clearRandomBatch()
                                viewModel.toggleBookmarkedOnly()
                            }
                        )

                        Box {
                            MonochromePillChip(
                                selected = state.filter.statusFilter != null,
                                label = state.filter.statusFilter?.replaceFirstChar { it.uppercase() }
                                    ?: "Status",
                                onClick = { statusMenuExpanded = true }
                            )
                            DropdownMenu(
                                expanded = statusMenuExpanded,
                                onDismissRequest = { statusMenuExpanded = false }
                            ) {
                                listOf(
                                    null to "All statuses",
                                    "unseen" to "Unseen",
                                    "attempted" to "Attempted",
                                    "solved" to "Solved"
                                ).forEach { (value, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            viewModel.clearRandomBatch()
                                            viewModel.setStatusFilter(value)
                                            statusMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Box {
                            MonochromePillChip(
                                selected = state.filter.pattern != null,
                                label = state.filter.pattern ?: "Pattern",
                                leadingIcon = Icons.Outlined.FilterList,
                                onClick = { patternMenuExpanded = true }
                            )
                            DropdownMenu(
                                expanded = patternMenuExpanded,
                                onDismissRequest = { patternMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All patterns") },
                                    onClick = {
                                        viewModel.setPattern(null)
                                        patternMenuExpanded = false
                                        if (state.randomBatch != null) {
                                            viewModel.drawRandomBatch(10)
                                        }
                                    }
                                )
                                state.availablePatterns.forEach { pat ->
                                    DropdownMenuItem(
                                        text = { Text(pat) },
                                        onClick = {
                                            viewModel.setPattern(pat)
                                            patternMenuExpanded = false
                                            if (state.randomBatch != null) {
                                                viewModel.drawRandomBatch(10)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        if (state.filter.hasExtraFilters || state.randomBatch != null) {
                            TextButton(
                                onClick = {
                                    viewModel.clearRandomBatch()
                                    viewModel.clearFilters()
                                }
                            ) {
                                Text("Reset", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                if (state.isRandomLoading) {
                    item(key = "random_loading") {
                        LinearProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Random Batch Summary Banner
                state.randomBatch?.let { batch ->
                    item(key = "random_banner") {
                        AestheticCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (batch.isOfflineFallback) {
                                            "Offline Random Set · ${batch.problems.size} picked"
                                        } else {
                                            "Random Set · ${batch.problems.size} of ${batch.totalAvailable}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (state.filter.difficulty == null) {
                                            "Track: ${state.selectedAudience}"
                                        } else {
                                            "Difficulty: ${state.filter.difficulty}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { viewModel.drawRandomBatch(10) }) {
                                        Text("Shuffle", color = MaterialTheme.colorScheme.primary)
                                    }
                                    TextButton(onClick = viewModel::clearRandomBatch) {
                                        Text("Exit", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // Count + Judge mode info bar
                if (state.randomBatch == null) {
                    item(key = "count_bar") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val totalCatalog = state.manifest?.totalProblems ?: state.problems.size
                            Text(
                                text = if (state.filter.judgeOnly) {
                                    "${state.problems.size} judged · $totalCatalog total"
                                } else {
                                    "${state.problems.size} of $totalCatalog problems"
                                },
                                style = MonoTabularStyle.copy(
                                    fontSize = MaterialTheme.typography.bodySmall.fontSize
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.filter.judgeOnly) {
                                TextButton(onClick = { viewModel.setJudgeOnly(false) }) {
                                    Text("Show all", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                when {
                    state.manifest == null && activeProblems.isEmpty() && state.syncState is SyncState.Syncing -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                    Text(
                                        text = "Downloading offline catalog…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    state.manifest == null && activeProblems.isEmpty() -> {
                        item(key = "offline_empty") {
                            val errMsg = (state.syncState as? SyncState.Error)?.message
                            AestheticCard {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = if (errMsg != null) "Catalog unavailable offline" else "No problems synced",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = errMsg ?: "Sync once to enable offline full-text search across the catalog.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TactileButton(onClick = viewModel::refreshCatalog) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Sync Catalog", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    activeProblems.isEmpty() -> {
                        item(key = "empty_filter") {
                            AestheticCard {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "No matching problems",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (state.filter.judgeOnly) {
                                            "Only verified Python judge problems are shown. Try showing all problems or clearing filters."
                                        } else {
                                            "No problems match your search and active filters."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (state.filter.judgeOnly) {
                                            Button(
                                                onClick = { viewModel.setJudgeOnly(false) },
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Show All")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.clearRandomBatch()
                                                viewModel.clearFilters()
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Reset Filters")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        items(
                            items = activeProblems,
                            key = { it.slug }
                        ) { problem ->
                            ProblemListCard(
                                problem = problem,
                                progress = state.progressBySlug[problem.slug],
                                onOpen = { onOpenProblem(problem.slug) },
                                onToggleBookmark = { viewModel.toggleBookmark(problem.slug) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProblemListCard(
    problem: ProblemSummary,
    progress: UserProgress?,
    onOpen: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val status = progress?.status ?: ProblemStatus.UNSEEN
    val isBookmarked = progress?.isBookmarked == true

    AestheticCard(
        onClick = onOpen,
        borderColor = if (status == ProblemStatus.SOLVED) {
            semantics.easyDot.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (status) {
                        ProblemStatus.SOLVED -> Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = "Solved",
                            tint = semantics.easyText,
                            modifier = Modifier.size(19.dp)
                        )

                        ProblemStatus.ATTEMPTED -> Icon(
                            Icons.Outlined.RadioButtonChecked,
                            contentDescription = "Attempted",
                            tint = semantics.mediumText,
                            modifier = Modifier.size(19.dp)
                        )

                        ProblemStatus.UNSEEN -> Unit
                    }
                    Text(
                        text = "${problem.id}. ${problem.title}",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBookmark()
                    }
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark problem",
                        tint = if (isBookmarked) semantics.streakAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DifficultyBadge(difficulty = problem.difficulty)
                if (problem.hasPythonJudge) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "Python Judge",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    PracticeOnlyBadge()
                }
                if (problem.pattern.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = problem.pattern,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                problem.acceptanceRate?.let { rate ->
                    Text(
                        text = String.format(Locale.US, "%.1f%%", rate),
                        style = MonoTabularStyle.copy(
                            fontSize = MaterialTheme.typography.labelMedium.fontSize
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}
