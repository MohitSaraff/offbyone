package com.example.offbyone.feature.learn

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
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
import com.example.offbyone.core.ui.components.GamifiedHeroBannerCard
import com.example.offbyone.core.ui.components.MonochromePillChip
import com.example.offbyone.core.ui.components.PracticeOnlyBadge
import com.example.offbyone.core.ui.components.StatusDotPill
import com.example.offbyone.core.ui.components.TactileButton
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
                    LearnAudienceToggle(
                        selectedAudience = state.selectedAudience,
                        onSelect = viewModel::setAudience,
                        modifier = Modifier.padding(end = 12.dp)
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
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outlineVariant
                            )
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
                        AestheticCard {
                            Column(
                                modifier = Modifier.padding(20.dp),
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
                                TactileButton(onClick = viewModel::refreshCatalog) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sync Catalog", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                else -> {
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
                            item(key = "offline_banner") {
                                AestheticCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusDotPill(
                                            label = "Offline · cached roadmap",
                                            dotColor = semantics.streakAccent
                                        )
                                        TextButton(onClick = viewModel::refreshCatalog) {
                                            Text("Retry", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "roadmap_header") {
                            RoadmapHeaderCard(
                                title = roadmap.title,
                                description = roadmap.description,
                                solvedCount = state.roadmapSolvedCount,
                                totalCount = state.roadmapTotalCount
                            )
                        }

                        roadmap.modules.forEach { module ->
                            val key = module.roadmapId to module.moduleId
                            val isExpanded = key in state.expandedModuleKeys
                            val isConceptExpanded = key in state.expandedConceptKeys
                            val displaySlugs = state.moduleDisplaySlugsByKey[key] ?: module.problemSlugs
                            val stats = state.moduleStatsByKey[key] ?: ModuleProgressStats(
                                totalCount = displaySlugs.size,
                                batchSize = module.batchSize,
                                totalProblemCount = module.totalProblemCount,
                                hasMoreProblems = module.hasMoreProblems
                            )

                            item(
                                key = "mod_header_${module.roadmapId}_${module.moduleId}",
                                contentType = "module_header"
                            ) {
                                RoadmapModuleHeaderCard(
                                    module = module,
                                    stats = stats,
                                    isExpanded = isExpanded,
                                    isConceptExpanded = isConceptExpanded,
                                    downloadProgress = state.downloadsByKey[key],
                                    onToggleExpand = {
                                        viewModel.toggleModuleExpanded(module.roadmapId, module.moduleId)
                                    },
                                    onToggleConcept = {
                                        viewModel.toggleConceptExpanded(module.roadmapId, module.moduleId)
                                    },
                                    onDownloadOffline = {
                                        viewModel.downloadModuleOffline(module.roadmapId, module.moduleId)
                                    },
                                    onRetryDetails = {
                                        viewModel.retryModuleDetails(module.roadmapId, module.moduleId)
                                    },
                                    onCopyTemplate = { templateText ->
                                        val cm = context.getSystemService(ClipboardManager::class.java)
                                        cm?.setPrimaryClip(ClipData.newPlainText("Code Template", templateText))
                                        Toast.makeText(context, "Template copied to clipboard", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }

                            if (isExpanded) {
                                if (displaySlugs.isEmpty()) {
                                    item(
                                        key = "mod_empty_${module.roadmapId}_${module.moduleId}",
                                        contentType = "module_empty"
                                    ) {
                                        AestheticCard(modifier = Modifier.padding(start = 10.dp)) {
                                            Text(
                                                text = "No problems in this module yet.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                } else {
                                    itemsIndexed(
                                        items = displaySlugs,
                                        key = { idx, slug -> "mod_prob_${module.roadmapId}_${module.moduleId}_${idx}_$slug" },
                                        contentType = { _, _ -> "module_problem_row" }
                                    ) { idx, slug ->
                                        ModuleProblemRow(
                                            orderIndex = idx + 1,
                                            slug = slug,
                                            summary = state.problemsBySlug[slug],
                                            progress = state.progressBySlug[slug],
                                            isCached = slug in state.cachedSlugs,
                                            onClick = { onOpenProblem(slug) },
                                            modifier = Modifier.padding(start = 10.dp)
                                        )
                                    }
                                }

                                // Topic-Batch Footer: strictly completion-gated "Load 8 more" + error / exhausted state
                                if (stats.canLoadMore || stats.isLoadingMore || stats.loadMoreError != null || stats.isExhausted) {
                                    item(
                                        key = "mod_footer_${module.roadmapId}_${module.moduleId}",
                                        contentType = "module_batch_footer"
                                    ) {
                                        ModuleBatchFooter(
                                            stats = stats,
                                            onLoadMore = {
                                                viewModel.loadMoreForModule(module.roadmapId, module.moduleId)
                                            },
                                            modifier = Modifier.padding(start = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LearnAudienceToggle(
    selectedAudience: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf("student" to "Student", "professional" to "Pro").forEach { (value, label) ->
                val selected = selectedAudience == value
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelect(value) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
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
    val semantics = LocalSemanticColors.current
    val targetFraction = if (totalCount > 0) solvedCount.toFloat() / totalCount else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "roadmapMastery"
    )
    GamifiedHeroBannerCard {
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
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                ) {
                    Text(
                        text = "$solvedCount / $totalCount",
                        style = MonoTabularStyle.copy(
                            fontSize = MaterialTheme.typography.labelLarge.fontSize,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
            }
            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
            LinearProgressIndicator(
                progress = { animatedFraction },
                color = semantics.mintSuccess,
                trackColor = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun RoadmapModuleHeaderCard(
    module: RoadmapModule,
    stats: ModuleProgressStats,
    isExpanded: Boolean,
    isConceptExpanded: Boolean,
    downloadProgress: ModuleDownloadProgress?,
    onToggleExpand: () -> Unit,
    onToggleConcept: () -> Unit,
    onDownloadOffline: () -> Unit,
    onRetryDetails: () -> Unit,
    onCopyTemplate: (String) -> Unit
) {
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val total = stats.totalCount
    val solved = stats.solvedCount
    val cached = stats.cachedCount
    val allCached = total > 0 && cached == total
    val moduleMastered = total > 0 && solved == total && !stats.hasMoreProblems
    val batchCompleted = stats.isCurrentBatchComplete
    val progressFraction = if (total > 0) solved.toFloat() / total else 0f

    AestheticCard(
        borderColor = when {
            moduleMastered -> semantics.mintSuccess.copy(alpha = 0.55f)
            batchCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        // Milestone Header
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
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        moduleMastered -> semantics.mintSuccess
                        batchCompleted -> MaterialTheme.colorScheme.primary
                        solved > 0 -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (moduleMastered || batchCompleted) {
                        null
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    },
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (moduleMastered) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Milestone completed",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = "${module.order}",
                                style = MonoTabularStyle.copy(
                                    fontSize = MaterialTheme.typography.titleSmall.fontSize,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = when {
                                    batchCompleted -> MaterialTheme.colorScheme.onPrimary
                                    solved > 0 -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$solved/$total solved",
                            style = MonoTabularStyle.copy(
                                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (batchCompleted) semantics.easyText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (allCached) semantics.easyContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = if (allCached) "Offline ready" else "$cached/$total cached",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (allCached) semantics.easyText else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        color = semantics.mintSuccess,
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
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
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Quick-access chips: 2-Min Concept, Code Templates, & Offline Download Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonochromePillChip(
                        selected = isConceptExpanded,
                        label = if (isConceptExpanded) "Hide Concept" else "2-Min Concept",
                        leadingIcon = Icons.AutoMirrored.Outlined.MenuBook,
                        onClick = onToggleConcept,
                        modifier = Modifier.weight(1f)
                    )
                    if (module.keyTemplatesMd.isNotBlank()) {
                        MonochromePillChip(
                            selected = false,
                            label = "Templates",
                            leadingIcon = Icons.Outlined.Code,
                            onClick = {
                                if (!isConceptExpanded) onToggleConcept()
                            }
                        )
                    }
                    MonochromePillChip(
                        selected = allCached,
                        label = when {
                            downloadProgress?.isRunning == true -> "${downloadProgress.completed}/${downloadProgress.total}"
                            allCached -> "Saved"
                            else -> "Offline"
                        },
                        leadingIcon = if (allCached) Icons.Outlined.CloudDone else Icons.Outlined.CloudDownload,
                        onClick = {
                            if (downloadProgress?.isRunning != true) onDownloadOffline()
                        }
                    )
                }

                if (downloadProgress != null && (downloadProgress.isRunning || downloadProgress.error != null)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (downloadProgress.isRunning && downloadProgress.total > 0) {
                            LinearProgressIndicator(
                                progress = { downloadProgress.completed.toFloat() / downloadProgress.total },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                            )
                        }
                        downloadProgress.error?.let { err ->
                            Text(
                                text = "Download note: $err",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (stats.isPrefetchingDetails) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Fetching problem details for offline use…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (stats.detailPrefetchError != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stats.detailPrefetchError,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.hardText,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetryDetails) {
                            Text("Retry", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                AnimatedVisibility(visible = isConceptExpanded) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = semantics.codeSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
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
                                        color = MaterialTheme.colorScheme.onSurface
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (total == 1) "Core Problem" else "Session Problems ($total)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (stats.totalProblemCount > total) {
                        Text(
                            text = "${stats.totalProblemCount} in topic",
                            style = MonoTabularStyle.copy(
                                fontSize = MaterialTheme.typography.labelSmall.fontSize
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleBatchFooter(
    stats: ModuleProgressStats,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (stats.loadMoreError != null) {
            AestheticCard(
                borderColor = semantics.hardDot.copy(alpha = 0.45f),
                containerColor = semantics.hardContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stats.loadMoreError,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.hardText,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onLoadMore,
                        enabled = !stats.isLoadingMore,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, semantics.hardText.copy(alpha = 0.4f))
                    ) {
                        Text("Retry", color = semantics.hardText)
                    }
                }
            }
        }

        if (stats.canLoadMore || stats.isLoadingMore) {
            TactileButton(
                onClick = onLoadMore,
                enabled = !stats.isLoadingMore
            ) {
                if (stats.isLoadingMore) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Loading ${stats.batchSize} more…",
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Load ${stats.batchSize} more",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        } else if (stats.isExhausted) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = semantics.easyContainer,
                border = BorderStroke(1.dp, semantics.easyDot.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = semantics.easyText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "All available topic problems in this session are loaded (${stats.totalCount}).",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = semantics.easyText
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticColors.current
    val isSolved = progress?.status == ProblemStatus.SOLVED
    val isAttempted = progress?.status == ProblemStatus.ATTEMPTED
    val shape = RoundedCornerShape(16.dp)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isSolved) semantics.easyDot.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSolved) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = semantics.easyContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Solved",
                            tint = semantics.easyText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = if (isAttempted) semantics.mediumContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$orderIndex",
                            style = MonoTabularStyle.copy(
                                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isAttempted) semantics.mediumText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = summary?.title ?: slug,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                        StatusDotPill(
                            label = "Offline",
                            dotColor = semantics.easyDot,
                            textColor = semantics.easyText,
                            containerColor = semantics.easyContainer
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
