package com.example.offbyone.feature.practice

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.offbyone.core.ui.components.PracticeOnlyBadge
import com.example.offbyone.core.ui.theme.LocalSemanticColors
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick-launch Bento Drill Cards
                item(key = "drills_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BentoActionTile(
                            title = "Pattern Sprint",
                            subtitle = state.manifest?.let {
                                val unit = if (it.totalPatternDrills == 1) "drill" else "drills"
                                "${it.totalPatternDrills} $unit · 60s"
                            } ?: "60s recognition",
                            icon = Icons.Outlined.Bolt,
                            tint = MaterialTheme.colorScheme.primary,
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
                            tint = semantics.accentGlow,
                            onClick = onOpenParsons,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Offline FTS4 Search Bar
                item(key = "search_bar") {
                    OutlinedTextField(
                        value = state.filter.query,
                        onValueChange = viewModel::onQueryChanged,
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
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Filter Chips
                item(key = "filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = state.filter.judgeOnly,
                            onClick = viewModel::toggleJudgeOnly,
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Code,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                val countLabel = state.manifest?.totalVerifiedPythonJudges?.let { " ($it)" } ?: ""
                                Text("Judge available$countLabel")
                            }
                        )

                        listOf("Easy", "Medium", "Hard").forEach { diff ->
                            FilterChip(
                                selected = state.filter.difficulty == diff,
                                onClick = { viewModel.setDifficulty(diff) },
                                label = { Text(diff) }
                            )
                        }

                        FilterChip(
                            selected = state.filter.bookmarkedOnly,
                            onClick = viewModel::toggleBookmarkedOnly,
                            label = { Text("Bookmarked") }
                        )

                        Box {
                            FilterChip(
                                selected = state.filter.statusFilter != null,
                                onClick = { statusMenuExpanded = true },
                                label = {
                                    Text(
                                        state.filter.statusFilter?.replaceFirstChar { it.uppercase() }
                                            ?: "Status"
                                    )
                                }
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
                                            viewModel.setStatusFilter(value)
                                            statusMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Box {
                            FilterChip(
                                selected = state.filter.pattern != null,
                                onClick = { patternMenuExpanded = true },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(state.filter.pattern ?: "Pattern") }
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
                                    }
                                )
                                state.availablePatterns.forEach { pat ->
                                    DropdownMenuItem(
                                        text = { Text(pat) },
                                        onClick = {
                                            viewModel.setPattern(pat)
                                            patternMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (state.filter.hasExtraFilters) {
                            TextButton(onClick = viewModel::clearFilters) {
                                Text("Reset")
                            }
                        }
                    }
                }

                // Count + Judge mode info bar
                item(key = "count_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val totalCatalog = state.manifest?.totalProblems ?: state.problems.size
                        Text(
                            text = if (state.filter.judgeOnly) {
                                "${state.problems.size} judged problems (of $totalCatalog total)"
                            } else {
                                "${state.problems.size} problems shown (of $totalCatalog total)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.filter.judgeOnly) {
                            TextButton(onClick = { viewModel.setJudgeOnly(false) }) {
                                Text("Show all")
                            }
                        }
                    }
                }

                when {
                    state.manifest == null && state.problems.isEmpty() && state.syncState is SyncState.Syncing -> {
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
                                    CircularProgressIndicator()
                                    Text(
                                        text = "Downloading offline catalog…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    state.manifest == null && state.problems.isEmpty() -> {
                        item(key = "offline_empty") {
                            val errMsg = (state.syncState as? SyncState.Error)?.message
                            AestheticCard {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    Button(
                                        onClick = viewModel::refreshCatalog,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Sync Catalog")
                                    }
                                }
                            }
                        }
                    }

                    state.problems.isEmpty() -> {
                        item(key = "empty_filter") {
                            AestheticCard {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Show All Problems")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = viewModel::clearFilters,
                                            shape = RoundedCornerShape(12.dp),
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
                            items = state.problems,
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

    AestheticCard(onClick = onOpen) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            tint = semantics.ac,
                            modifier = Modifier.size(18.dp)
                        )

                        ProblemStatus.ATTEMPTED -> Icon(
                            Icons.Outlined.RadioButtonChecked,
                            contentDescription = "Attempted",
                            tint = semantics.tle,
                            modifier = Modifier.size(18.dp)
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
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Python Judge",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    PracticeOnlyBadge()
                }
                if (problem.pattern.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = problem.pattern,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                problem.acceptanceRate?.let { rate ->
                    Text(
                        text = String.format(Locale.US, "%.1f%% acc", rate),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}
