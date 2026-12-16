package com.example.offbyone.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offbyone.core.ui.components.AestheticCard
import com.example.offbyone.core.ui.components.DifficultyBadge
import com.example.offbyone.core.ui.components.HeroAccentCard
import com.example.offbyone.core.ui.components.SectionHeaderRow
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.example.offbyone.core.ui.theme.MonoTabularStyle
import com.example.offbyone.core.ui.theme.ThemeMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    contentPadding: PaddingValues,
    onStartMock: (String) -> Unit,
    onOpenMockSession: (Long) -> Unit,
    onOpenProblem: (String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantics = LocalSemanticColors.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val payload = viewModel.generateBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output stream")
                }
            }.onSuccess {
                viewModel.notifyBackupExported(success = true)
            }.onFailure { err ->
                viewModel.notifyBackupExported(success = false, errorMessage = err.message)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Unable to read selected file")
                }
            }.onSuccess { raw ->
                viewModel.importBackupJson(raw)
            }.onFailure { err ->
                viewModel.notifyBackupExported(success = false, errorMessage = err.message)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profile & Mocks",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top 3-Stat Bento Overview
            item(key = "stat_bento") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBentoCard(
                        value = "${state.totalSolvedCount}",
                        label = "Solved",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatBentoCard(
                        value = "${state.activeDaysLast365}",
                        label = "Active Days",
                        accent = semantics.ac,
                        modifier = Modifier.weight(1f)
                    )
                    StatBentoCard(
                        value = "${state.bookmarks.size}",
                        label = "Bookmarks",
                        accent = semantics.accentGlow,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Timed Mocks Section
            item(key = "mocks_section") {
                SectionHeaderRow(title = "Timed Interview Mocks", trailing = "Offline")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.activeMockSession?.let { active ->
                        HeroAccentCard(onClick = { onOpenMockSession(active.id) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "ACTIVE MOCK IN PROGRESS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = active.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Resume mock",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MockLaunchCard(
                            title = "2 Medium",
                            subtitle = "45 min · Interview",
                            onClick = { onStartMock("STANDARD_2M") },
                            modifier = Modifier.weight(1f)
                        )
                        MockLaunchCard(
                            title = "1 Med + 1 Hard",
                            subtitle = "60 min · Stretch",
                            onClick = { onStartMock("MIXED_MH") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (state.pastMockSessions.isNotEmpty()) {
                item(key = "mock_history_header") {
                    Text(
                        text = "Recent Mock Scorecards",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(
                    items = state.pastMockSessions.take(3),
                    key = { "mock_${it.id}" }
                ) { session ->
                    val dateText = Instant.ofEpochMilli(session.startedAt)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                        .format(DateTimeFormatter.ISO_LOCAL_DATE)
                    AestheticCard(onClick = { onOpenMockSession(session.id) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(session.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = dateText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${session.solvedCount} solved",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Analytics: 365-Day Heatmap
            item(key = "heatmap") {
                SectionHeaderRow(title = "365-Day Activity", trailing = "${state.activeDaysLast365}d")
                Spacer(Modifier.height(8.dp))
                ActivityHeatmapCard(
                    todayEpochDay = state.todayEpochDay,
                    dailyCounts = state.dailyActivityCounts,
                    activeDays = state.activeDaysLast365,
                    totalSolved = state.totalSolvedCount
                )
            }

            // Analytics: Difficulty Progress Rings
            item(key = "difficulty_rings") {
                SectionHeaderRow(title = "Difficulty Breakdown")
                Spacer(Modifier.height(8.dp))
                AestheticCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        state.difficultyRings.forEach { ring ->
                            val color = when (ring.difficulty) {
                                "Easy" -> semantics.easyText
                                "Medium" -> semantics.mediumText
                                else -> semantics.hardText
                            }
                            DifficultyRingItem(
                                analytics = ring,
                                ringColor = color
                            )
                        }
                    }
                }
            }

            // Analytics: Weakest Patterns
            if (state.weakestPatterns.isNotEmpty()) {
                item(key = "weakest_patterns") {
                    SectionHeaderRow(title = "Focus Areas", trailing = "Accuracy")
                    Spacer(Modifier.height(8.dp))
                    AestheticCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            state.weakestPatterns.forEach { item ->
                                val barColor = if (item.accuracyPercent < 50) semantics.wa else MaterialTheme.colorScheme.primary
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.pattern,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${item.accuracyPercent}% (${item.acCount}/${item.totalAttempts})",
                                            style = MonoTabularStyle.copy(
                                                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = barColor
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (item.accuracyPercent / 100f).coerceIn(0f, 1f) },
                                        color = barColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bookmarks
            item(key = "bookmarks") {
                SectionHeaderRow(title = "Bookmarks (${state.bookmarks.size})")
                Spacer(Modifier.height(8.dp))
                if (state.bookmarks.isEmpty()) {
                    EmptyCollectionNote("Bookmark problems in Practice or Workspace for quick offline access.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.bookmarks.take(8).forEach { entry ->
                            AestheticCard(onClick = { onOpenProblem(entry.progress.slug) }) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.Bookmark,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = entry.summary?.title ?: entry.progress.slug,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    entry.summary?.let { DifficultyBadge(difficulty = it.difficulty) }
                                }
                            }
                        }
                    }
                }
            }

            // Personal Notes
            item(key = "notes") {
                SectionHeaderRow(title = "Saved Notes (${state.notes.size})")
                Spacer(Modifier.height(8.dp))
                if (state.notes.isEmpty()) {
                    EmptyCollectionNote("Write personal approach notes on any problem in the Workspace tab.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.notes.take(8).forEach { entry ->
                            AestheticCard(onClick = { onOpenProblem(entry.progress.slug) }) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.EditNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = entry.summary?.title ?: entry.progress.slug,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Text(
                                        text = entry.progress.notesMd,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Preferences (Theme, Font Size, Daily Goal)
            item(key = "preferences") {
                SectionHeaderRow(title = "Appearance & Study Preferences")
                Spacer(Modifier.height(8.dp))
                AestheticCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Theme", style = MaterialTheme.typography.titleSmall)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    ThemeMode.DARK to "Dark",
                                    ThemeMode.LIGHT to "Light",
                                    ThemeMode.SYSTEM to "System"
                                ).forEachIndexed { idx, (mode, label) ->
                                    SegmentedButton(
                                        selected = state.themeMode == mode,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Code Font Size", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${state.codeFontSizeSp} sp",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = state.codeFontSizeSp.toFloat(),
                                onValueChange = { viewModel.setCodeFontSize(it.roundToInt()) },
                                valueRange = 11f..22f,
                                steps = 10
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "def solve(nums: list[int]) -> int:",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = state.codeFontSizeSp.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Daily Solve Goal", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${state.dailyGoal} problem(s) per day",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.setDailyGoal(state.dailyGoal - 1) },
                                    enabled = state.dailyGoal > 1
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease daily goal")
                                }
                                Text(
                                    text = "${state.dailyGoal}",
                                    style = MonoTabularStyle.copy(
                                        fontSize = MaterialTheme.typography.titleMedium.fontSize,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = { viewModel.setDailyGoal(state.dailyGoal + 1) },
                                    enabled = state.dailyGoal < 20
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Increase daily goal")
                                }
                            }
                        }
                    }
                }
            }

            // Backup & Restore (SAF JSON)
            item(key = "backup") {
                SectionHeaderRow(title = "Offline Backup & Restore")
                Spacer(Modifier.height(8.dp))
                AestheticCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Export progress, FSRS intervals, notes, drafts, attempts, and mock history to a local JSON file. Imports merge by newest timestamp.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        state.backupMessage?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (state.backupIsError) {
                                    semantics.wa.copy(alpha = 0.14f)
                                } else {
                                    semantics.ac.copy(alpha = 0.14f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (state.backupIsError) semantics.wa else semantics.ac,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = viewModel::dismissBackupBanner) {
                                        Text("OK")
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Upload, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Import JSON")
                            }
                            Button(
                                onClick = { exportLauncher.launch("offbyone-backup.json") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBentoCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    AestheticCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MonoTabularStyle.copy(
                    fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MockLaunchCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AestheticCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 78.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(text = title, style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ActivityHeatmapCard(
    todayEpochDay: Long,
    dailyCounts: Map<Long, Int>,
    activeDays: Int,
    totalSolved: Int
) {
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val accent = MaterialTheme.colorScheme.primary

    AestheticCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$activeDays active day(s) in last 365d",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$totalSolved total solved",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }

            // 53 columns x 7 rows = 371 slots covering the last 365 days
            val totalCols = 53
            val rows = 7
            val cellSizeDp = 10.dp
            val gapDp = 3.dp
            val canvasWidthDp = cellSizeDp * totalCols + gapDp * (totalCols - 1)
            val canvasHeightDp = cellSizeDp * rows + gapDp * (rows - 1)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Canvas(
                    modifier = Modifier
                        .width(canvasWidthDp)
                        .height(canvasHeightDp)
                ) {
                    val cellPx = cellSizeDp.toPx()
                    val gapPx = gapDp.toPx()
                    val radius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    val totalSlots = totalCols * rows
                    val startEpoch = todayEpochDay - (totalSlots - 1)

                    for (col in 0 until totalCols) {
                        for (row in 0 until rows) {
                            val offsetDays = col * rows + row
                            val day = startEpoch + offsetDays
                            val count = dailyCounts[day] ?: 0
                            val color = when {
                                day > todayEpochDay || day < todayEpochDay - 364 -> emptyColor.copy(alpha = 0.35f)
                                count == 0 -> emptyColor
                                count == 1 -> accent.copy(alpha = 0.35f)
                                count in 2..3 -> accent.copy(alpha = 0.65f)
                                else -> accent
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(col * (cellPx + gapPx), row * (cellPx + gapPx)),
                                size = Size(cellPx, cellPx),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }

            // Intensity Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Less",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(
                        emptyColor,
                        accent.copy(alpha = 0.35f),
                        accent.copy(alpha = 0.65f),
                        accent
                    ).forEach { swatchColor ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(swatchColor)
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "More",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DifficultyRingItem(
    analytics: DifficultyAnalytics,
    ringColor: Color
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val denom = analytics.judgedTotal.coerceAtLeast(analytics.solvedCount).coerceAtLeast(1)
    val targetFraction = (analytics.solvedCount.toFloat() / denom).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "diffRing_${analytics.difficulty}"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(66.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${analytics.solvedCount}",
                style = MonoTabularStyle.copy(
                    fontSize = MaterialTheme.typography.titleSmall.fontSize,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Text(
            text = analytics.difficulty,
            style = MaterialTheme.typography.labelMedium,
            color = ringColor
        )
        Text(
            text = "${analytics.solvedCount}/${analytics.judgedTotal} judged",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyCollectionNote(message: String) {
    AestheticCard {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}
