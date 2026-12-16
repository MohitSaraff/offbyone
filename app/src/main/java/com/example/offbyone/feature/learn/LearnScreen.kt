package com.example.offbyone.feature.learn

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offbyone.core.ui.components.AestheticCard
import com.example.offbyone.core.ui.components.AsyncMarkdown
import com.example.offbyone.core.ui.components.DifficultyBadge
import com.example.offbyone.core.ui.components.HeroAccentCard
import com.example.offbyone.core.ui.components.PracticeOnlyBadge
import com.example.offbyone.core.ui.components.StatusDotPill
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.example.offbyone.core.ui.theme.MonoTabularStyle
import com.example.offbyone.domain.model.ModuleDownloadProgress
import com.example.offbyone.domain.model.ProblemStatus
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.RoadmapModule
import com.example.offbyone.domain.model.SyncState
import com.example.offbyone.domain.model.UserProgress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    contentPadding: PaddingValues,
    onOpenProblem: (String) -> Unit,
    viewModel: LearnViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val semantics = LocalSemanticColors.current
    val isRefreshing = state.syncState is SyncState.Syncing

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Learn",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                actions = {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        listOf("student" to "Student", "professional" to "Pro").forEachIndexed { idx, (value, label) ->
                            SegmentedButton(
                                selected = state.selectedAudience == value,
                                onClick = { viewModel.setAudience(value) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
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
            val roadmap = state.activeRoadmap
            when {
                roadmap == null && state.syncState is SyncState.Syncing -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Syncing learning roadmaps…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                roadmap == null -> {
                    val errorMsg = (state.syncState as? SyncState.Error)?.message
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (errorMsg != null) "Offline — No Roadmaps Cached" else "No roadmaps available",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = errorMsg ?: "Sync with the catalog to download structured pattern roadmaps.",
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

                else -> {
                    val totalProblems = roadmap.modules.sumOf { it.problemSlugs.size }
                    val solvedCount = roadmap.modules.sumOf { mod ->
                        mod.problemSlugs.count { slug ->
                            state.progressBySlug[slug]?.status == ProblemStatus.SOLVED
                        }
                    }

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
                        if (state.syncState is SyncState.Error) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusDotPill(
                                            label = "Offline · cached roadmap",
                                            dotColor = semantics.tle
                                        )
                                        TextButton(onClick = viewModel::refreshCatalog) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            RoadmapHeaderCard(
                                title = roadmap.title,
                                description = roadmap.description,
                                solvedCount = solvedCount,
                                totalCount = totalProblems
                            )
                        }

                        items(
                            items = roadmap.modules,
                            key = { "${it.roadmapId}_${it.moduleId}" }
                        ) { module ->
                            val key = module.roadmapId to module.moduleId
                            RoadmapModuleCard(
                                module = module,
                                isExpanded = key in state.expandedModuleKeys,
                                isConceptExpanded = key in state.expandedConceptKeys,
                                downloadProgress = state.downloadsByKey[key],
                                problemsBySlug = state.problemsBySlug,
                                progressBySlug = state.progressBySlug,
                                cachedSlugs = state.cachedSlugs,
                                onToggleExpand = {
                                    viewModel.toggleModuleExpanded(module.roadmapId, module.moduleId)
                                },
                                onToggleConcept = {
                                    viewModel.toggleConceptExpanded(module.roadmapId, module.moduleId)
                                },
                                onDownloadOffline = {
                                    viewModel.downloadModuleOffline(module.roadmapId, module.moduleId)
                                },
                                onCopyTemplate = { templateText ->
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(ClipData.newPlainText("Code Template", templateText))
                                    Toast.makeText(context, "Template copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                onOpenProblem = onOpenProblem
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadmapHeaderCard(
    title: String,
    description: String,
    solvedCount: Int,
    totalCount: Int
) {
    val targetFraction = if (totalCount > 0) solvedCount.toFloat() / totalCount else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "roadmapMastery"
    )
    HeroAccentCard {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$solvedCount / $totalCount",
                        style = MonoTabularStyle.copy(
                            fontSize = MaterialTheme.typography.labelLarge.fontSize,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { animatedFraction },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun RoadmapModuleCard(
    module: RoadmapModule,
    isExpanded: Boolean,
    isConceptExpanded: Boolean,
    downloadProgress: ModuleDownloadProgress?,
    problemsBySlug: Map<String, ProblemSummary>,
    progressBySlug: Map<String, UserProgress>,
    cachedSlugs: Set<String>,
    onToggleExpand: () -> Unit,
    onToggleConcept: () -> Unit,
    onDownloadOffline: () -> Unit,
    onCopyTemplate: (String) -> Unit,
    onOpenProblem: (String) -> Unit
) {
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val total = module.problemSlugs.size
    val solved = module.problemSlugs.count { progressBySlug[it]?.status == ProblemStatus.SOLVED }
    val cached = module.problemSlugs.count { it in cachedSlugs }
    val allCached = total > 0 && cached == total
    val moduleMastered = total > 0 && solved == total

    AestheticCard(
        borderColor = if (moduleMastered) {
            semantics.ac.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        // Module Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleExpand()
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (moduleMastered) {
                                semantics.ac.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (moduleMastered) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Module completed",
                            tint = semantics.ac,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "${module.order}",
                            style = MonoTabularStyle.copy(
                                fontSize = MaterialTheme.typography.labelLarge.fontSize,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$solved/$total solved",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (moduleMastered) semantics.ac else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (allCached) "· Offline ready" else "· $cached/$total cached",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (allCached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Icon(
                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (isExpanded) "Collapse module" else "Expand module",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Action row: 2-Min Concept Sheet + Download Offline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onToggleConcept,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isConceptExpanded) "Hide Concept" else "Concept Sheet",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onDownloadOffline,
                        enabled = downloadProgress?.isRunning != true,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (allCached) Icons.Outlined.CloudDone else Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                downloadProgress?.isRunning == true -> "${downloadProgress.completed}/${downloadProgress.total}"
                                allCached -> "Downloaded"
                                else -> "Download"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (downloadProgress != null && (downloadProgress.isRunning || downloadProgress.error != null)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (downloadProgress.isRunning && downloadProgress.total > 0) {
                            LinearProgressIndicator(
                                progress = { downloadProgress.completed.toFloat() / downloadProgress.total },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        downloadProgress.error?.let { err ->
                            Text(
                                text = "Download note: $err",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.wa
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isConceptExpanded) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (module.conceptCardMd.isNotBlank()) {
                                AsyncMarkdown(content = module.conceptCardMd)
                            }
                            if (module.keyTemplatesMd.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Key Template",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(
                                        onClick = { onCopyTemplate(stripMarkdownFences(module.keyTemplatesMd)) }
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy template",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                }
                                AsyncMarkdown(content = module.keyTemplatesMd)
                            }
                        }
                    }
                }

                // Ordered Problems (styled intentionally even when total == 1)
                Text(
                    text = if (total == 1) "Core Problem" else "Ordered Problems ($total)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                module.problemSlugs.forEachIndexed { idx, slug ->
                    val summary = problemsBySlug[slug]
                    val progress = progressBySlug[slug]
                    val isCached = slug in cachedSlugs
                    ModuleProblemRow(
                        orderIndex = idx + 1,
                        slug = slug,
                        summary = summary,
                        progress = progress,
                        isCached = isCached,
                        onClick = { onOpenProblem(slug) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleProblemRow(
    orderIndex: Int,
    slug: String,
    summary: ProblemSummary?,
    progress: UserProgress?,
    isCached: Boolean,
    onClick: () -> Unit
) {
    val isSolved = progress?.status == ProblemStatus.SOLVED
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isSolved) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Solved",
                    tint = LocalSemanticColors.current.ac,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = "$orderIndex.",
                    style = MonoTabularStyle.copy(
                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = summary?.title ?: slug,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (summary != null) {
                        DifficultyBadge(difficulty = summary.difficulty)
                        if (!summary.hasPythonJudge) {
                            PracticeOnlyBadge()
                        }
                    }
                    if (isCached) {
                        Text(
                            text = "Offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

private fun stripMarkdownFences(md: String): String {
    return md.lines()
        .filterNot { it.trim().startsWith("```") }
        .joinToString("\n")
        .trim()
}
