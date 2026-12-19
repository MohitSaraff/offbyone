package com.example.offbyone.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offbyone.core.ui.components.AestheticCard
import com.example.offbyone.core.ui.components.AppIcons
import com.example.offbyone.core.ui.components.BentoActionTile
import com.example.offbyone.core.ui.components.DashedHairlineDivider
import com.example.offbyone.core.ui.components.DifficultyBadge
import com.example.offbyone.core.ui.components.GamifiedHeroBannerCard
import com.example.offbyone.core.ui.components.HeuristicDisclaimerRow
import com.example.offbyone.core.ui.components.SectionHeaderRow
import com.example.offbyone.core.ui.components.StaggeredEntrance
import com.example.offbyone.core.ui.components.StatusDotPill
import com.example.offbyone.core.ui.components.TactileButton
import com.example.offbyone.core.ui.theme.EditorialOverlineStyle
import com.example.offbyone.core.ui.theme.EditorialStatStyle
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.example.offbyone.core.ui.theme.MonoTabularStyle
import com.example.offbyone.domain.model.DailyBonusProblem
import com.example.offbyone.domain.model.DailyChallenge
import com.example.offbyone.domain.model.ProblemStatus
import com.example.offbyone.domain.model.SmartAnalysis
import com.example.offbyone.domain.model.SmartRecommendation
import com.example.offbyone.domain.model.SyncState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpenProblem: (String, Int?) -> Unit,
    onOpenLearn: () -> Unit,
    onOpenPatternSprint: () -> Unit,
    onOpenParsons: () -> Unit,
    onStartMock: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantics = LocalSemanticColors.current
    val isRefreshing = state.syncState is SyncState.Syncing || state.isDailyLoading || state.isSmartLoading

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                append("OffByOne")
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                    append(".")
                                }
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        val totalProblems = state.apiManifest?.totalProblems ?: state.manifest?.totalProblems
                        val tier = state.smartAnalysis?.currentReadinessTier
                        if (totalProblems != null || !tier.isNullOrBlank()) {
                            Text(
                                text = buildString {
                                    if (totalProblems != null) {
                                        append("$totalProblems problems")
                                    }
                                    state.manifest?.totalVerifiedPythonJudges?.let { judged ->
                                        if (isNotEmpty()) append(" · ")
                                        append("$judged judged")
                                    }
                                    if (!tier.isNullOrBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(tier)
                                    }
                                },
                                style = MonoTabularStyle.copy(
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier.padding(end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StreakFlameBadge(streakDays = state.streakDays)
                        CompactAudienceToggle(
                            selectedAudience = state.selectedAudience,
                            onSelect = viewModel::setAudience
                        )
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
            val syncErr = state.syncState as? SyncState.Error
            when {
                state.manifest == null && state.apiManifest == null && state.dailyChallenge == null && state.syncState is SyncState.Syncing -> {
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
                                text = (state.syncState as? SyncState.Syncing)?.message ?: "Syncing catalog…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                state.manifest == null && state.apiManifest == null && state.dailyChallenge == null && syncErr != null && !syncErr.hasCachedCatalog -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AestheticCard {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.CloudOff,
                                    contentDescription = "Offline",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "First Sync Needed",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = "Connect once to download the offline DSA catalog (${syncErr.message}).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TactileButton(onClick = viewModel::refreshCatalog) {
                                    Icon(AppIcons.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Retry Sync", style = MaterialTheme.typography.labelLarge)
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
                            top = 10.dp,
                            bottom = contentPadding.calculateBottomPadding() + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (syncErr != null) {
                            item(key = "offline_banner", contentType = "status_banner") {
                                AestheticCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusDotPill(
                                            label = "Offline · cached catalog",
                                            dotColor = semantics.streakAccent
                                        )
                                        TextButton(onClick = viewModel::refreshCatalog) {
                                            Text("Retry", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        state.dailyError?.let { err ->
                            item(key = "daily_error", contentType = "error_banner") {
                                AestheticCard(borderColor = semantics.hardDot.copy(alpha = 0.45f)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Daily API: $err",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantics.hardText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = viewModel::retryDaily) {
                                            Text("Retry", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        // Hero Daily Challenge Banner
                        state.dailyChallenge?.let { daily ->
                            item(key = "daily_challenge", contentType = "daily_hero") {
                                StaggeredEntrance(index = 0) {
                                    DailyChallengeHeroCard(
                                        daily = daily,
                                        onClick = { onOpenProblem(daily.problemSlug, daily.apiId) }
                                    )
                                }
                            }

                            daily.hardBonus?.let { bonus ->
                                item(key = "daily_hard_bonus", contentType = "hard_bonus") {
                                    StaggeredEntrance(index = 1) {
                                        HardBonusCard(
                                            bonus = bonus,
                                            onClick = { onOpenProblem(bonus.slug, bonus.apiId) }
                                        )
                                    }
                                }
                            }
                        }

                        // Asymmetric Bento Row: Streak & Goal Ring + Solved & Track Summary
                        item(key = "streak_goal", contentType = "streak_goal") {
                            StaggeredEntrance(index = 2) {
                                AsymmetricStreakBento(
                                    streakDays = state.streakDays,
                                    todaySolved = state.todaySolvedCount,
                                    dailyGoal = state.dailyGoal,
                                    solvedTotal = state.solvedTotalCount,
                                    audience = state.selectedAudience,
                                    readinessTier = state.smartAnalysis?.currentReadinessTier,
                                    onOpenLearn = onOpenLearn
                                )
                            }
                        }

                        // Active Study Plan Card (Student / Pro)
                        item(key = "study_plan_launch", contentType = "study_plan") {
                            StaggeredEntrance(index = 3) {
                                StudyPlanLaunchCard(
                                    audience = state.selectedAudience,
                                    onOpenLearn = onOpenLearn
                                )
                            }
                        }

                        // Smart Readiness & Top Recommendations
                        item(key = "smart_recs_header", contentType = "section_header") {
                            StaggeredEntrance(index = 4) {
                                SectionHeaderRow(
                                    indexLabel = "01",
                                    title = "Smart Picks",
                                    trailing = state.smartAnalysis?.currentReadinessTier ?: "Adaptive"
                                )
                            }
                        }

                        when {
                            state.isSmartLoading && state.smartAnalysis == null -> {
                                item(key = "smart_loading", contentType = "loading_card") {
                                    AestheticCard {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Analyzing solved progress…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            LinearProgressIndicator(
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            state.smartError != null && state.smartAnalysis == null -> {
                                item(key = "smart_error", contentType = "error_banner") {
                                    AestheticCard(borderColor = semantics.hardDot.copy(alpha = 0.4f)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = state.smartError ?: "Unable to load recommendations.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = semantics.hardText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = viewModel::retrySmartAnalysis) {
                                                Text("Retry", color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }

                            state.smartAnalysis != null -> {
                                val analysis = state.smartAnalysis!!
                                if (analysis.topRecommendations.isNotEmpty()) {
                                    item(key = "smart_recs_list", contentType = "smart_recs") {
                                        StaggeredEntrance(index = 5) {
                                            SmartRecommendationsBlock(
                                                analysis = analysis,
                                                onOpenRecommendation = { rec ->
                                                    onOpenProblem(rec.slug, rec.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Quick Study Launch Grid
                        item(key = "quick_launch", contentType = "quick_launch") {
                            StaggeredEntrance(index = 6) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    SectionHeaderRow(
                                        indexLabel = "02",
                                        title = "Quick Launch",
                                        trailing = "Offline ready"
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        BentoActionTile(
                                            title = "Pattern Sprint",
                                            subtitle = "Timed · Pattern ID",
                                            icon = AppIcons.Bolt,
                                            accentColor = semantics.streakText,
                                            accentContainer = semantics.streakContainer,
                                            indexLabel = "01",
                                            onClick = onOpenPatternSprint,
                                            modifier = Modifier.weight(1f)
                                        )
                                        BentoActionTile(
                                            title = "Timed Mock",
                                            subtitle = "2 Med · 45 min",
                                            icon = AppIcons.Timer,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            accentContainer = MaterialTheme.colorScheme.primaryContainer,
                                            indexLabel = "02",
                                            onClick = onStartMock,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        BentoActionTile(
                                            title = "Parsons Puzzle",
                                            subtitle = "Order & indent",
                                            icon = AppIcons.Extension,
                                            accentColor = semantics.easyText,
                                            accentContainer = semantics.easyContainer,
                                            indexLabel = "03",
                                            onClick = onOpenParsons,
                                            modifier = Modifier.weight(1f)
                                        )
                                        BentoActionTile(
                                            title = "Random Pick",
                                            subtitle = if (state.hasJudgedProblems) {
                                                "Fresh judged"
                                            } else {
                                                "Sync needed"
                                            },
                                            icon = AppIcons.Casino,
                                            accentColor = semantics.mediumText,
                                            accentContainer = semantics.mediumContainer,
                                            indexLabel = "04",
                                            onClick = {
                                                viewModel.openRandomJudgedProblem { slug ->
                                                    onOpenProblem(slug, null)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Continue Last Problem Card
                        state.continueProblem?.let { problem ->
                            item(key = "continue_last", contentType = "continue_card") {
                                StaggeredEntrance(index = 7) {
                                    AestheticCard(
                                        onClick = { onOpenProblem(problem.slug, problem.effectiveApiId) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "CONTINUE LAST",
                                                    style = EditorialOverlineStyle,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = problem.title,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    DifficultyBadge(difficulty = problem.difficulty)
                                                    val statusText = when (state.continueProgress?.status) {
                                                        ProblemStatus.SOLVED -> "Solved"
                                                        ProblemStatus.ATTEMPTED -> "In progress"
                                                        else -> problem.pattern
                                                    }
                                                    if (statusText.isNotBlank()) {
                                                        Text(
                                                            text = statusText,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Surface(
                                                modifier = Modifier.size(44.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                                                ),
                                                tonalElevation = 0.dp,
                                                shadowElevation = 0.dp
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = AppIcons.PlayArrow,
                                                        contentDescription = "Resume problem",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // FSRS-5 Review Queue
                        item(key = "due_header", contentType = "section_header") {
                            SectionHeaderRow(
                                indexLabel = "03",
                                title = "FSRS Queue (${state.dueReviews.size})",
                                trailing = "Spaced rep"
                            )
                        }

                        if (state.dueReviews.isEmpty()) {
                            item(key = "due_empty", contentType = "empty_card") {
                                AestheticCard {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(38.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            color = semantics.easyContainer,
                                            border = BorderStroke(1.dp, semantics.easyDot.copy(alpha = 0.28f))
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = AppIcons.Schedule,
                                                    contentDescription = null,
                                                    tint = semantics.easyText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "All caught up. Rate a solved problem to schedule its next FSRS-5 review.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            item(key = "due_carousel", contentType = "due_carousel") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(end = 4.dp)
                                ) {
                                    items(
                                        items = state.dueReviews,
                                        key = { it.progress.slug },
                                        contentType = { "due_review_card" }
                                    ) { item ->
                                        DueReviewCarouselCard(
                                            item = item,
                                            onClick = {
                                                onOpenProblem(
                                                    item.progress.slug,
                                                    item.progress.apiId ?: item.summary?.effectiveApiId
                                                )
                                            }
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
private fun AsymmetricStreakBento(
    streakDays: Int,
    todaySolved: Int,
    dailyGoal: Int,
    solvedTotal: Int,
    audience: String,
    readinessTier: String?,
    onOpenLearn: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val targetProgress = (todaySolved.toFloat() / dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "goalRing"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = semantics.mintSuccess

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left wider bento: Streak & Daily Goal Ring
        AestheticCard(
            modifier = Modifier
                .weight(1.35f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "DAILY CADENCE",
                            style = EditorialOverlineStyle,
                            color = semantics.streakText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$streakDays",
                                style = EditorialStatStyle.copy(fontSize = 32.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "day streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 6.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = activeColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$todaySolved/$dailyGoal",
                            style = MonoTabularStyle.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                DashedHairlineDivider()
                Spacer(Modifier.height(8.dp))

                Text(
                    text = if (todaySolved >= dailyGoal) {
                        "Goal complete · $todaySolved/$dailyGoal today"
                    } else {
                        "${dailyGoal - todaySolved} more solve for today's goal"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (todaySolved >= dailyGoal) {
                        semantics.easyText
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right narrower bento: Total Solved + Track Pill
        AestheticCard(
            onClick = onOpenLearn,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "SOLVED",
                    style = EditorialOverlineStyle,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "$solvedTotal",
                    style = EditorialStatStyle.copy(fontSize = 36.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = if (audience == "professional") "Pro Track" else "Student",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    readinessTier?.takeIf { it.isNotBlank() }?.let { tier ->
                        Text(
                            text = tier,
                            style = MonoTabularStyle.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HardBonusCard(
    bonus: DailyBonusProblem,
    onClick: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    AestheticCard(
        onClick = onClick,
        borderColor = semantics.hardDot.copy(alpha = 0.40f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Whatshot,
                        contentDescription = null,
                        tint = semantics.hardText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "DAILY HARD BONUS",
                        style = EditorialOverlineStyle,
                        color = semantics.hardText
                    )
                }
                Text(
                    text = bonus.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DifficultyBadge(difficulty = bonus.difficulty)
                    if (bonus.primaryPattern.isNotBlank()) {
                        Text(
                            text = bonus.primaryPattern,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (bonus.estimatedMinutes != null) {
                        Text(
                            text = "~${bonus.estimatedMinutes}m",
                            style = MonoTabularStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = AppIcons.ArrowForward,
                contentDescription = "Open hard bonus",
                tint = semantics.hardText
            )
        }
    }
}

@Composable
private fun SmartRecommendationsBlock(
    analysis: SmartAnalysis,
    onOpenRecommendation: (SmartRecommendation) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        analysis.topRecommendations.take(3).forEachIndexed { idx, rec ->
            AestheticCard(onClick = { onOpenRecommendation(rec) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "0${idx + 1}",
                                style = MonoTabularStyle.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = rec.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        DifficultyBadge(difficulty = rec.difficulty)
                    }

                    Text(
                        text = rec.whyRecommended,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (rec.primaryPattern.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = rec.primaryPattern,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        rec.difficultyScore?.let { score ->
                            Text(
                                text = "Score $score",
                                style = MonoTabularStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        rec.estimatedMinutes?.let { mins ->
                            Text(
                                text = "~${mins}m",
                                style = MonoTabularStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        HeuristicDisclaimerRow(
            text = "Readiness tier, difficulty scores, time estimates, and recommendations are build-time heuristics."
        )
    }
}

@Composable
private fun StreakFlameBadge(streakDays: Int) {
    val semantics = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = semantics.streakContainer,
        border = BorderStroke(1.dp, semantics.streakAccent.copy(alpha = 0.42f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = AppIcons.LocalFireDepartment,
                contentDescription = "Streak",
                tint = semantics.streakAccent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${streakDays}d",
                style = MonoTabularStyle.copy(
                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                    fontWeight = FontWeight.Bold
                ),
                color = semantics.streakText
            )
        }
    }
}

@Composable
private fun CompactAudienceToggle(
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
            listOf("student" to "Stu", "professional" to "Pro").forEach { (value, label) ->
                val selected = selectedAudience == value
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(durationMillis = 160),
                    label = "audienceBg"
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = bg,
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
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyChallengeHeroCard(
    daily: DailyChallenge,
    onClick: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    GamifiedHeroBannerCard(onClick = onClick) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(semantics.heroGlow)
                    )
                    Text(
                        text = if (daily.isOfflineFallback) {
                            "OFFLINE EDITION · ${daily.date}"
                        } else {
                            "DAILY EDITION · ${daily.date}"
                        },
                        style = EditorialOverlineStyle,
                        color = semantics.heroOnSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DifficultyBadge(difficulty = daily.difficulty)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = daily.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = semantics.heroOnSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (daily.pattern.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Text(
                                text = daily.pattern,
                                style = MaterialTheme.typography.labelMedium,
                                color = semantics.heroOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (daily.estimatedMinutes != null || daily.difficultyScore != null) {
                        val meta = listOfNotNull(
                            daily.difficultyScore?.let { "Score $it" },
                            daily.estimatedMinutes?.let { "~${it}m" }
                        ).joinToString(" · ")
                        Text(
                            text = "$meta (est.)",
                            style = MonoTabularStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                            color = semantics.heroOnSurfaceMuted,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }

            DashedHairlineDivider(color = Color.White.copy(alpha = 0.16f))

            TactileButton(
                onClick = onClick,
                containerColor = semantics.heroGlow,
                lipColor = Color(0xFF149B8C),
                contentColor = Color(0xFF081C19)
            ) {
                Text(
                    text = "Solve Daily Challenge",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = AppIcons.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun DueReviewCarouselCard(
    item: DueReviewItem,
    onClick: () -> Unit
) {
    val dueDateStr = item.progress.nextReviewAt?.let { millis ->
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ISO_LOCAL_DATE)
    } ?: "Now"

    AestheticCard(
        onClick = onClick,
        modifier = Modifier.width(264.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = item.summary?.title ?: item.progress.slug,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item.summary?.let { DifficultyBadge(difficulty = it.difficulty) }
                Text(
                    text = "${item.progress.fsrsReps} reps · $dueDateStr",
                    style = MonoTabularStyle.copy(
                        fontSize = MaterialTheme.typography.bodySmall.fontSize
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TactileButton(
                onClick = onClick,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                lipColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Review Now",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun StudyPlanLaunchCard(
    audience: String,
    onOpenLearn: () -> Unit
) {
    val isPro = audience == "professional"
    AestheticCard(onClick = onOpenLearn) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(13.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.AccountTree,
                            contentDescription = "Open study plan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isPro) "PRO TRACK · STUDY PLAN" else "STUDENT TRACK · STUDY PLAN",
                        style = EditorialOverlineStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isPro) "Pro Interview Sprint" else "DSA Foundations",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isPro) {
                            "Curated high-yield patterns"
                        } else {
                            "Step-by-step core concepts"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = AppIcons.ArrowForward,
                contentDescription = "Open Study Plan",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
