package com.example.offbyone.feature.workspace

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.offbyone.core.ui.components.MonochromePillChip
import com.example.offbyone.core.ui.components.MonochromeSegmentedControl
import com.example.offbyone.core.ui.components.PracticeOnlyBadge
import com.example.offbyone.core.ui.components.StatusDotPill
import com.example.offbyone.core.ui.components.TactileButton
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
                                    text = String.format(Locale.US, "MOCK %02d:%02d", mins, secs),
                                    style = MonoTabularStyle.copy(
                                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (rem < 300) {
                                        semantics.wa
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            } else if (state.progress.status == ProblemStatus.SOLVED) {
                                Text(
                                    text = "Solved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (state.detail?.isStale == true) {
                                Text(
                                    text = "Cached",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                label = "Py 3.13",
                                dotColor = semantics.easyDot,
                                textColor = semantics.easyText,
                                containerColor = semantics.easyContainer,
                                modifier = Modifier.padding(end = 4.dp)
                            )

                            state.isRunnerWarming -> StatusDotPill(
                                label = "Warming",
                                dotColor = semantics.streakAccent,
                                textColor = semantics.streakText,
                                containerColor = semantics.streakContainer,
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
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                MonochromeSegmentedControl(
                    options = listOf("Problem", "Code", "Output"),
                    selectedIndex = pagerState.currentPage,
                    onSelect = { idx ->
                        scope.launch { pagerState.animateScrollToPage(idx) }
                    }
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onSurface,
                                trackColor = MaterialTheme.colorScheme.outlineVariant
                            )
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
                        AestheticCard {
                            Column(
                                modifier = Modifier.padding(20.dp),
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
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Retry")
                                }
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
    val semantics = LocalSemanticColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
            detail.optimalTimeComplexity?.let { MetaChip(label = "Time $it", monospace = true) }
            detail.optimalSpaceComplexity?.let { MetaChip(label = "Space $it", monospace = true) }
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
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Example ${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTryExample(tc.stdin)
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                tonalElevation = 0.dp,
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Try Input",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        MonoCodeBox(label = "INPUT", value = tc.stdin, background = semantics.codeSurface)
                        MonoCodeBox(label = "EXPECTED", value = tc.expectedStdout, background = semantics.codeSurface)
                    }
                }
            }
        }

        // Constraints
        if (detail.constraintsMd.isNotBlank()) {
            SectionHeader("Constraints")
            AestheticCard {
                Box(modifier = Modifier.padding(16.dp)) {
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
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = hint.label.ifBlank { "Hint ${idx + 1}" },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            AsyncMarkdown(content = hint.text)
                        }
                    }
                }
                if (state.revealedHintsCount < detail.hints.size) {
                    OutlinedButton(
                        onClick = onRevealHint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                    modifier = Modifier.padding(16.dp),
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
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MetaChip(label = sol.language.uppercase(), monospace = true)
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
                                            style = MonoTabularStyle.copy(
                                                fontSize = MaterialTheme.typography.bodySmall.fontSize
                                            ),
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
                    MonochromePillChip(
                        selected = false,
                        label = "${sim.title} · ${sim.difficulty}",
                        onClick = { onOpenProblem(sim.slug) }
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
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedBorderColor = MaterialTheme.colorScheme.onSurface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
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
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (detail.hasPythonJudge) "Python 3.13" else "Scratchpad",
                        style = MonoTabularStyle.copy(
                            fontSize = MaterialTheme.typography.labelMedium.fontSize,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (state.isDraftSaved) "· Saved" else "· Saving…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (detail.hasPythonJudge) {
                        MonochromePillChip(
                            selected = state.useCustomInput,
                            label = "Custom JSON",
                            onClick = { onUseCustomInputChanged(!state.useCustomInput) }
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
                    TextButton(
                        onClick = onResetStarter,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Reset", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (!detail.hasPythonJudge) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Practice only — Run executes with custom JSON (no verdict).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onMarkPracticeSolved) {
                        Text(
                            text = if (state.progress.status == ProblemStatus.SOLVED) "Solved ✓" else "Mark Solved",
                            color = MaterialTheme.colorScheme.onSurface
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
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = semanticColors.codeSurface,
                    unfocusedContainerColor = semanticColors.codeSurface,
                    focusedBorderColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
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
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRun()
                        },
                        enabled = !state.isExecuting,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        TactileButton(
                            onClick = onSubmit,
                            enabled = !state.isExecuting,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.Publish, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Submit", style = MaterialTheme.typography.labelLarge)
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
    val semantics = LocalSemanticColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    LinearProgressIndicator(
                        color = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    shape = RoundedCornerShape(14.dp),
                    color = semantics.reContainer,
                    border = BorderStroke(1.dp, semantics.re.copy(alpha = 0.35f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.error,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.re,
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
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
    val semantics = LocalSemanticColors.current
    AestheticCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isCustom) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "Custom Run · No Verdict",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    VerdictBadge(verdict = result.verdict)
                }
                Text(
                    text = when {
                        isCustom -> "Executed against custom input"
                        result.verdict == "AC" -> "All test cases passed"
                        else -> "Inspect diff below"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!isCustom && result.total > 0) {
                    Text(
                        text = "${result.passed}/${result.total}",
                        style = MonoTabularStyle.copy(
                            fontSize = MaterialTheme.typography.titleLarge.fontSize,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (result.verdict == "AC") semantics.ac else MaterialTheme.colorScheme.onSurface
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
            caseResult.passed -> semantics.ac.copy(alpha = 0.35f)
            else -> semantics.wa.copy(alpha = 0.45f)
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    MonoCodeBox(label = "INPUT", value = caseInput, background = semantics.codeSurface)
                }
                if (!isCustom && caseResult.expectedOutput.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonoCodeBox(
                            label = "ACTUAL",
                            value = caseResult.actualOutput.ifBlank { "(empty)" },
                            background = semantics.codeSurface,
                            borderColor = if (!caseResult.passed) {
                                semantics.wa.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MonoCodeBox(
                            label = "EXPECTED",
                            value = caseResult.expectedOutput,
                            background = semantics.codeSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (caseResult.actualOutput.isNotBlank() || !isCustom) {
                    MonoCodeBox(
                        label = "OUTPUT",
                        value = caseResult.actualOutput.ifBlank { "(empty)" },
                        background = semantics.codeSurface
                    )
                }
                if (caseResult.stdout.isNotBlank()) {
                    MonoCodeBox(label = "STDOUT", value = caseResult.stdout, background = semantics.codeSurface)
                }
                if (caseResult.error.isNotBlank()) {
                    MonoCodeBox(
                        label = "ERROR",
                        value = caseResult.error,
                        background = semantics.reContainer,
                        borderColor = semantics.re.copy(alpha = 0.35f),
                        textColor = semantics.re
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
    val semantics = LocalSemanticColors.current
    AestheticCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Spaced Repetition",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "FSRS-5",
                        style = MonoTabularStyle.copy(
                            fontSize = MaterialTheme.typography.labelSmall.fontSize,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (ratedMessage != null) {
                Text(
                    text = ratedMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantics.easyText
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FsrsRating.entries.forEach { rating ->
                    val days = previewDays[rating] ?: 1
                    val (bg, fg) = when (rating) {
                        FsrsRating.AGAIN -> semantics.waContainer to semantics.wa
                        FsrsRating.HARD -> semantics.tleContainer to semantics.tle
                        FsrsRating.GOOD -> semantics.easyContainer to semantics.easyText
                        FsrsRating.EASY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRate(rating)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f)),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = rating.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = fg,
                                maxLines = 1
                            )
                            Text(
                                text = "${days}d",
                                style = MonoTabularStyle.copy(
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize
                                ),
                                color = fg.copy(alpha = 0.85f)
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
    AestheticCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Scratchpad")
                }
                Button(
                    onClick = onMarkSolved,
                    shape = RoundedCornerShape(10.dp),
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
    AestheticCard {
        Row(
            modifier = Modifier.padding(16.dp),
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
private fun MonoCodeBox(
    label: String,
    value: String,
    background: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    borderColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.outlineVariant,
    textColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = background,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = value,
                style = MonoTabularStyle.copy(
                    fontSize = MaterialTheme.typography.bodySmall.fontSize
                ),
                color = textColor,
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
private fun MetaChip(
    label: String,
    monospace: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = label,
            style = if (monospace) {
                MonoTabularStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize)
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
