package com.example.offbyone.feature.workspace

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offbyone.core.fsrs.FsrsRating
import com.example.offbyone.core.judge.JudgeCaseResult
import com.example.offbyone.core.judge.JudgeResult
import com.example.offbyone.core.ui.components.AestheticCard
import com.example.offbyone.core.ui.components.AsyncMarkdown
import com.example.offbyone.core.ui.components.DifficultyBadge
import com.example.offbyone.core.ui.components.HeroAccentCard
import com.example.offbyone.core.ui.components.PracticeOnlyBadge
import com.example.offbyone.core.ui.components.StatusDotPill
import com.example.offbyone.core.ui.components.VerdictBadge
import com.example.offbyone.core.ui.theme.LocalCodeFontSize
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.example.offbyone.core.ui.theme.MonoTabularStyle
import com.example.offbyone.domain.model.ProblemDetail
import com.example.offbyone.domain.model.ProblemStatus
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    slug: String,
    mockSessionId: Long?,
    onBack: () -> Unit,
    onOpenProblem: (String) -> Unit,
    viewModel: WorkspaceViewModel = hiltViewModel(
        key = "${slug}_${mockSessionId ?: -1L}",
        creationCallback = { factory: WorkspaceViewModel.Factory ->
            factory.create(slug = slug, mockSessionId = mockSessionId)
        }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val semantics = LocalSemanticColors.current

    DisposableEffect(viewModel) {
        onDispose {
            viewModel.saveDraftNow()
        }
    }

    LaunchedEffect(state.outputSwitchTick) {
        if (state.outputSwitchTick > 0 && pagerState.currentPage != 2) {
            pagerState.animateScrollToPage(2)
        }
    }

    LaunchedEffect(state.judgeResult) {
        val verdict = state.judgeResult?.verdict
        if (verdict == "AC") {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = state.detail?.title ?: slug,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.isMockMode && state.mockRemainingSeconds != null) {
                                val rem = state.mockRemainingSeconds ?: 0L
                                val mins = rem / 60
                                val secs = rem % 60
                                Text(
                                    text = String.format(Locale.US, "Mock %02d:%02d", mins, secs),
                                    style = MonoTabularStyle.copy(
                                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (rem < 300) {
                                        semantics.wa
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            } else if (state.progress.status == ProblemStatus.SOLVED) {
                                Text(
                                    text = "Solved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantics.ac
                                )
                            }
                            if (state.detail?.isStale == true) {
                                Text(
                                    text = "Cached (stale)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantics.tle
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.saveDraftNow()
                            onBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                actions = {
                    if (state.detail?.hasPythonJudge == true) {
                        when {
                            state.isRunnerReady -> StatusDotPill(
                                label = "Py Ready",
                                dotColor = semantics.ac,
                                modifier = Modifier.padding(end = 4.dp)
                            )

                            state.isRunnerWarming -> StatusDotPill(
                                label = "Warming",
                                dotColor = semantics.tle,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }
                    if (state.isMockMode) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Mock mode active, hints and editorial locked",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleBookmark()
                        }
                    ) {
                        Icon(
                            imageVector = if (state.progress.isBookmarked) {
                                Icons.Filled.Bookmark
                            } else {
                                Icons.Filled.BookmarkBorder
                            },
                            contentDescription = if (state.progress.isBookmarked) {
                                "Remove bookmark"
                            } else {
                                "Bookmark problem"
                            },
                            tint = if (state.progress.isBookmarked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                val tabs = listOf("Problem", "Code", "Output")
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = pagerState.currentPage == idx,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }
            }

            when {
                state.isLoading && state.detail == null -> {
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
                                text = "Loading problem…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                state.errorMessage != null && state.detail == null -> {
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
                                text = "Problem unavailable offline",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = state.errorMessage ?: "Check your connection and retry.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = viewModel::loadProblemAndDraft,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Retry")
                            }
                        }
                    }
                }

                else -> {
                    val detail = state.detail ?: return@Column
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        // Disable pager swipe while editing code so horizontal editor scrolling works cleanly
                        userScrollEnabled = pagerState.currentPage != 1
                    ) { page ->
                        when (page) {
                            0 -> ProblemTabContent(
                                detail = detail,
                                state = state,
                                onRevealHint = viewModel::revealNextHint,
                                onToggleEditorial = viewModel::toggleEditorial,
                                onNotesChanged = viewModel::onNotesChanged,
                                onSaveNotes = viewModel::saveNotes,
                                onMarkPracticeSolved = viewModel::markPracticeSolved,
                                onOpenProblem = onOpenProblem,
                                onJumpToCode = { scope.launch { pagerState.animateScrollToPage(1) } },
                                onTryExample = { stdinJson ->
                                    viewModel.onCustomInputChanged(stdinJson)
                                    viewModel.onUseCustomInputChanged(true)
                                    scope.launch { pagerState.animateScrollToPage(1) }
                                }
                            )

                            1 -> CodeTabContent(
                                detail = detail,
                                state = state,
                                onCodeChanged = viewModel::onCodeChanged,
                                onResetStarter = viewModel::resetToStarter,
                                onCustomInputChanged = viewModel::onCustomInputChanged,
                                onUseCustomInputChanged = viewModel::onUseCustomInputChanged,
                                onRun = viewModel::runCode,
                                onSubmit = viewModel::submitCode,
                                onMarkPracticeSolved = viewModel::markPracticeSolved
                            )

                            2 -> OutputTabContent(
                                detail = detail,
                                state = state,
                                onToggleRevealHiddenCase = viewModel::toggleRevealHiddenCase,
                                onRateFsrs = viewModel::rateFsrs,
                                onRunAgain = viewModel::runCode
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
private fun ProblemTabContent(
    detail: ProblemDetail,
    state: WorkspaceUiState,
    onRevealHint: () -> Unit,
    onToggleEditorial: () -> Unit,
    onNotesChanged: (String) -> Unit,
    onSaveNotes: () -> Unit,
    onMarkPracticeSolved: () -> Unit,
    onOpenProblem: (String) -> Unit,
    onJumpToCode: () -> Unit,
    onTryExample: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Metadata badges
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DifficultyBadge(difficulty = detail.difficulty)
            if (detail.pattern.isNotBlank()) {
                MetaChip(label = detail.pattern)
            }
            if (!detail.hasPythonJudge) {
                PracticeOnlyBadge()
            }
            detail.optimalTimeComplexity?.let { MetaChip(label = "Time: $it") }
            detail.optimalSpaceComplexity?.let { MetaChip(label = "Space: $it") }
            detail.topics.filter { !it.equals("dataset", ignoreCase = true) }.forEach { topic ->
                MetaChip(label = topic)
            }
        }

        if (!detail.hasPythonJudge) {
            PracticeOnlyBanner(
                isSolved = state.progress.status == ProblemStatus.SOLVED,
                onMarkSolved = onMarkPracticeSolved,
                onOpenScratchpad = onJumpToCode
            )
        }

        // Problem statement
        if (detail.statementMd.isNotBlank()) {
            AsyncMarkdown(content = detail.statementMd)
        }

        // Examples rendered from exampleTestCases
        if (detail.exampleTestCases.isNotEmpty()) {
            SectionHeader("Examples")
            detail.exampleTestCases.forEachIndexed { idx, tc ->
                AestheticCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Example ${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTryExample(tc.stdin)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Try Input",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Text(
                            text = "Input: ${tc.stdin}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Expected: ${tc.expectedStdout}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalSemanticColors.current.ac
                        )
                    }
                }
            }
        }

        // Constraints
        if (detail.constraintsMd.isNotBlank()) {
            SectionHeader("Constraints")
            AestheticCard {
                Box(modifier = Modifier.padding(14.dp)) {
                    AsyncMarkdown(content = detail.constraintsMd)
                }
            }
        }

        // Hints (locked in Mock mode)
        if (detail.hints.isNotEmpty()) {
            SectionHeader("Hints (${detail.hints.size})")
            if (state.isMockMode) {
                LockedMockCard("Hints are locked during timed mock interviews.")
            } else {
                detail.hints.take(state.revealedHintsCount).forEachIndexed { idx, hint ->
                    AestheticCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = hint.label.ifBlank { "Hint ${idx + 1}" },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            AsyncMarkdown(content = hint.text)
                        }
                    }
                }
                if (state.revealedHintsCount < detail.hints.size) {
                    OutlinedButton(
                        onClick = onRevealHint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Reveal Hint ${state.revealedHintsCount + 1} of ${detail.hints.size}")
                    }
                }
            }
        }

        // Editorial / Solutions (locked in Mock mode)
        if (detail.solutions.isNotEmpty()) {
            SectionHeader("Editorial")
            if (state.isMockMode) {
                LockedMockCard("Editorial and solutions are locked during timed mock interviews.")
            } else {
                OutlinedButton(
                    onClick = onToggleEditorial,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = if (state.showEditorial) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.showEditorial) "Hide Editorial" else "Show Editorial (${detail.solutions.size})")
                }
                AnimatedVisibility(visible = state.showEditorial) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        detail.solutions.forEach { sol ->
                            AestheticCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sol.approach.ifBlank { "Solution" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MetaChip(label = sol.language.uppercase())
                                            if (sol.code.isNotBlank()) {
                                                IconButton(
                                                    onClick = {
                                                        val cm = context.getSystemService(ClipboardManager::class.java)
                                                        cm?.setPrimaryClip(ClipData.newPlainText("Solution Code", sol.code))
                                                        Toast.makeText(context, "Solution copied", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.ContentCopy,
                                                        contentDescription = "Copy solution code",
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (!sol.timeComplexity.isNullOrBlank() || !sol.spaceComplexity.isNullOrBlank()) {
                                        Text(
                                            text = listOfNotNull(
                                                sol.timeComplexity?.let { "Time: $it" },
                                                sol.spaceComplexity?.let { "Space: $it" }
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (sol.explanationMd.isNotBlank()) {
                                        AsyncMarkdown(content = sol.explanationMd)
                                    }
                                    if (sol.code.isNotBlank()) {
                                        val langTag = sol.language.lowercase().ifBlank { "python" }
                                        AsyncMarkdown(content = "```$langTag\n${sol.code}\n```")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Similar problems (filtered to local catalog)
        if (state.similarProblems.isNotEmpty()) {
            SectionHeader("Similar Problems")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.similarProblems.forEach { sim ->
                    AssistChip(
                        onClick = { onOpenProblem(sim.slug) },
                        label = {
                            Text("${sim.title} (${sim.difficulty})")
                        }
                    )
                }
            }
        }

        // Personal Notes
        SectionHeader("Personal Notes")
        OutlinedTextField(
            value = state.notesInput,
            onValueChange = onNotesChanged,
            label = { Text("Approach, edge cases, reminders (Markdown)") },
            shape = RoundedCornerShape(14.dp),
            minLines = 3,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (state.notesSavedBanner) {
                    "Notes saved offline"
                } else if (state.hasEditedNotes) {
                    "Unsaved changes"
                } else {
                    ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onSaveNotes,
                enabled = state.hasEditedNotes,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save Notes")
            }
        }
    }
}

@Composable
private fun CodeTabContent(
    detail: ProblemDetail,
    state: WorkspaceUiState,
    onCodeChanged: (String) -> Unit,
    onResetStarter: () -> Unit,
    onCustomInputChanged: (String) -> Unit,
    onUseCustomInputChanged: (Boolean) -> Unit,
    onRun: () -> Unit,
    onSubmit: () -> Unit,
    onMarkPracticeSolved: () -> Unit
) {
    val semanticColors = LocalSemanticColors.current
    val codeFontSizeSp = LocalCodeFontSize.current
    val controller = rememberSoraEditorController()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
    ) {
        // Editor status header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (detail.hasPythonJudge) "Python 3.13" else "Scratchpad",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (state.isDraftSaved) "· Saved" else "· Saving…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (detail.hasPythonJudge) {
                        FilterChip(
                            selected = state.useCustomInput,
                            onClick = { onUseCustomInputChanged(!state.useCustomInput) },
                            label = { Text("Custom JSON") }
                        )
                    }
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("Python Code", state.code))
                            Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy code",
                            modifier = Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onResetStarter) {
                        Text("Reset")
                    }
                }
            }
        }

        if (!detail.hasPythonJudge) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Practice only — Run executes your code with custom JSON (no verdict).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onMarkPracticeSolved) {
                        Text(
                            if (state.progress.status == ProblemStatus.SOLVED) "Solved ✓" else "Mark Solved"
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = state.useCustomInput || !detail.hasPythonJudge) {
            OutlinedTextField(
                value = state.customInputJson,
                onValueChange = onCustomInputChanged,
                label = { Text("Custom JSON kwargs (e.g. {\"nums\": [1, 2, 3]})") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Sora Code Editor takes remaining flexible vertical space
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            SoraPythonEditor(
                code = state.code,
                onCodeChanged = onCodeChanged,
                isDarkTheme = semanticColors.isDark,
                fontSizeSp = codeFontSizeSp,
                controller = controller
            )
        }

        // Docked symbol accessory bar above keyboard
        PythonSymbolAccessoryBar(controller = controller)

        // Run & Submit action bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRun()
                        },
                        enabled = !state.isExecuting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.useCustomInput || !detail.hasPythonJudge) "Run Custom" else "Run Examples"
                        )
                    }
                    if (detail.hasPythonJudge) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSubmit()
                            },
                            enabled = !state.isExecuting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Outlined.Publish, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Submit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutputTabContent(
    detail: ProblemDetail,
    state: WorkspaceUiState,
    onToggleRevealHiddenCase: (Int) -> Unit,
    onRateFsrs: (FsrsRating) -> Unit,
    onRunAgain: () -> Unit
) {
    val result = state.judgeResult

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.isExecuting) {
            AestheticCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = state.executionProgressText.ifBlank { "Executing Python…" },
                        style = MaterialTheme.typography.titleSmall
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        if (result == null && !state.isExecuting) {
            AestheticCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No execution output yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (detail.hasPythonJudge) {
                            "Use Run Examples to test on sample cases, or Submit to judge against all ${detail.exampleTestCases.size + detail.hiddenTestCases.size} cases."
                        } else {
                            "This is a practice-only problem. Use Run Custom on the Code tab to test your scratchpad."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (result != null) {
            JudgeSummaryCard(result = result, isCustom = result.verdict == "RUN")

            if (result.error.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LocalSemanticColors.current.re.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, LocalSemanticColors.current.re.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.error,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalSemanticColors.current.re,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            result.results.forEachIndexed { idx, caseResult ->
                CaseResultCard(
                    caseIndex = idx,
                    caseInput = detail.exampleTestCases.getOrNull(idx)?.stdin
                        ?: detail.hiddenTestCases.getOrNull(idx - detail.exampleTestCases.size)?.stdin
                        ?: state.customInputJson,
                    caseResult = caseResult,
                    isCustom = result.verdict == "RUN",
                    isRevealed = idx in state.revealedHiddenCases,
                    onToggleReveal = { onToggleRevealHiddenCase(idx) }
                )
            }

            if (result.verdict == "TLE" || result.verdict == "RE") {
                OutlinedButton(
                    onClick = onRunAgain,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Run Again")
                }
            }
        }

        // FSRS Rating Bar after Submit or when problem is Solved
        val showFsrs = (state.lastRunWasSubmit && result != null) ||
            state.progress.status == ProblemStatus.SOLVED
        if (showFsrs) {
            FsrsReviewBar(
                previewDays = state.fsrsPreviewDays,
                ratedMessage = state.fsrsRatedLabel,
                onRate = onRateFsrs
            )
        }

        // Recent attempt history
        if (state.recentAttempts.isNotEmpty()) {
            SectionHeader("Recent Attempts")
            state.recentAttempts.take(5).forEach { attempt ->
                AestheticCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerdictBadge(verdict = attempt.verdict)
                            Text(
                                text = attempt.mode.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (attempt.total > 0) {
                                "${attempt.passed}/${attempt.total} · ${attempt.runtimeMs}ms"
                            } else {
                                "${attempt.runtimeMs}ms"
                            },
                            style = MonoTabularStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JudgeSummaryCard(
    result: JudgeResult,
    isCustom: Boolean
) {
    val isAc = !isCustom && result.verdict == "AC"
    if (isAc) {
        HeroAccentCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VerdictBadge(verdict = result.verdict)
                    Text(
                        text = "All test cases passed",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (result.total > 0) {
                        Text(
                            text = "${result.passed} / ${result.total}",
                            style = MonoTabularStyle.copy(
                                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                                fontWeight = FontWeight.Bold
                            ),
                            color = LocalSemanticColors.current.ac
                        )
                    }
                    Text(
                        text = "${result.runtimeMs} ms",
                        style = MonoTabularStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        AestheticCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCustom) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Custom Run (No Verdict)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    VerdictBadge(verdict = result.verdict)
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (!isCustom && result.total > 0) {
                        Text(
                            text = "${result.passed} / ${result.total} passed",
                            style = MonoTabularStyle.copy(
                                fontSize = MaterialTheme.typography.titleSmall.fontSize,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    Text(
                        text = "${result.runtimeMs} ms",
                        style = MonoTabularStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CaseResultCard(
    caseIndex: Int,
    caseInput: String,
    caseResult: JudgeCaseResult,
    isCustom: Boolean,
    isRevealed: Boolean,
    onToggleReveal: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val isHiddenFailing = caseResult.hidden && !caseResult.passed
    val shouldMaskDetails = caseResult.hidden && !isRevealed

    AestheticCard(
        borderColor = when {
            isCustom -> MaterialTheme.colorScheme.outlineVariant
            caseResult.passed -> semantics.ac.copy(alpha = 0.42f)
            else -> semantics.wa.copy(alpha = 0.48f)
        }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isCustom -> "Custom Case"
                        caseResult.hidden -> "Hidden Case #${caseIndex + 1}"
                        else -> "Example Case #${caseIndex + 1}"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isCustom) {
                        VerdictBadge(verdict = caseResult.verdict.ifBlank { if (caseResult.passed) "AC" else "WA" })
                    }
                    Text(
                        text = "${caseResult.runtimeMs}ms",
                        style = MonoTabularStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (shouldMaskDetails) {
                Text(
                    text = if (caseResult.passed) {
                        "Hidden test passed (input kept hidden)."
                    } else {
                        "Hidden test failed. Input and expected output are hidden by default."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isHiddenFailing) {
                    TextButton(onClick = onToggleReveal) {
                        Icon(Icons.Outlined.Visibility, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Reveal failing input")
                    }
                }
            } else {
                if (caseResult.hidden && isRevealed) {
                    TextButton(onClick = onToggleReveal) {
                        Icon(Icons.Outlined.VisibilityOff, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Hide input")
                    }
                }
                if (caseInput.isNotBlank()) {
                    MonoDetailLine(label = "Input", value = caseInput)
                }
                if (caseResult.actualOutput.isNotBlank() || !isCustom) {
                    MonoDetailLine(label = "Output", value = caseResult.actualOutput.ifBlank { "(empty)" })
                }
                if (!isCustom && caseResult.expectedOutput.isNotBlank()) {
                    MonoDetailLine(label = "Expected", value = caseResult.expectedOutput)
                }
                if (caseResult.stdout.isNotBlank()) {
                    MonoDetailLine(label = "Stdout", value = caseResult.stdout)
                }
                if (caseResult.error.isNotBlank()) {
                    MonoDetailLine(
                        label = "Error",
                        value = caseResult.error,
                        isError = true
                    )
                }
            }
        }
    }
}

@Composable
private fun FsrsReviewBar(
    previewDays: Map<FsrsRating, Int>,
    ratedMessage: String?,
    onRate: (FsrsRating) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    AestheticCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Schedule Spaced Repetition (FSRS-5)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (ratedMessage != null) {
                Text(
                    text = ratedMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalSemanticColors.current.ac
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FsrsRating.entries.forEach { rating ->
                    val days = previewDays[rating] ?: 1
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRate(rating)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = rating.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "${days}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeOnlyBanner(
    isSolved: Boolean,
    onMarkSolved: () -> Unit,
    onOpenScratchpad: () -> Unit
) {
    AestheticCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = MaterialTheme.colorScheme.outline
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Practice-only problem",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Automated Python test verification is unavailable for this problem. Use the scratchpad for custom tests or mark it solved after reviewing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenScratchpad,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Open Scratchpad")
                }
                Button(
                    onClick = onMarkSolved,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSolved) "Solved" else "Mark Solved")
                }
            }
        }
    }
}

@Composable
private fun LockedMockCard(message: String) {
    AestheticCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonoDetailLine(
    label: String,
    value: String,
    isError: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) LocalSemanticColors.current.re else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun MetaChip(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
