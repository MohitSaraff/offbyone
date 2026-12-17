package com.example.offbyone.feature.drills

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offbyone.core.ui.components.AestheticCard
import com.example.offbyone.core.ui.components.AsyncMarkdown
import com.example.offbyone.core.ui.components.DifficultyBadge
import com.example.offbyone.core.ui.components.MonochromePillChip
import com.example.offbyone.core.ui.components.TactileButton
import com.example.offbyone.core.ui.theme.LocalCodeFontSize
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.example.offbyone.core.ui.theme.MonoTabularStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatternSprintScreen(
    drillId: String?,
    onBack: () -> Unit,
    onOpenProblem: (String) -> Unit,
    viewModel: PatternSprintViewModel = hiltViewModel(
        key = "sprint_${drillId ?: "default"}",
        creationCallback = { factory: PatternSprintViewModel.Factory ->
            factory.create(drillId)
        }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val timerFraction by animateFloatAsState(
        targetValue = (state.secondsRemaining / 60f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "sprintTimer"
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Pattern Sprint", style = MaterialTheme.typography.titleLarge)
                        if (state.drills.isNotEmpty()) {
                            Text(
                                text = "Drill ${state.currentIndex + 1} of ${state.drills.size}",
                                style = MonoTabularStyle.copy(
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                actions = {
                    if (state.currentDrill != null) {
                        val urgent = state.secondsRemaining <= 10 && !state.isSubmitted
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (urgent) semantics.waContainer else semantics.streakContainer,
                            border = BorderStroke(
                                1.5.dp,
                                if (urgent) semantics.wa.copy(alpha = 0.5f) else semantics.streakAccent.copy(alpha = 0.5f)
                            ),
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = "Remaining time",
                                    modifier = Modifier.size(15.dp),
                                    tint = if (urgent) semantics.wa else semantics.streakText
                                )
                                Text(
                                    text = "${state.secondsRemaining}s",
                                    style = MonoTabularStyle.copy(
                                        fontSize = MaterialTheme.typography.labelLarge.fontSize,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (urgent) semantics.wa else semantics.streakText
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }

            state.currentDrill == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No pattern drills available. Sync the catalog first.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                val drill = state.currentDrill ?: return@Scaffold
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    LinearProgressIndicator(
                        progress = { timerFraction },
                        color = if (state.secondsRemaining <= 10 && !state.isSubmitted) {
                            semantics.wa
                        } else {
                            semantics.streakAccent
                        },
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Drill quick switcher (LazyRow so 3,900+ drills compose lazily)
                        if (state.drills.size > 1) {
                            val chipListState = rememberLazyListState()
                            LaunchedEffect(state.currentIndex) {
                                if (state.currentIndex in state.drills.indices) {
                                    chipListState.animateScrollToItem(state.currentIndex)
                                }
                            }
                            LazyRow(
                                state = chipListState,
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(
                                    items = state.drills,
                                    key = { idx, item -> "${idx}_${item.id}" }
                                ) { idx, _ ->
                                    MonochromePillChip(
                                        selected = idx == state.currentIndex,
                                        label = "#${idx + 1}",
                                        onClick = { viewModel.selectDrill(idx) }
                                    )
                                }
                            }
                        }

                        // Title + Difficulty (NEVER show drill.promptSummaryMd before submit!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = drill.title,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            DifficultyBadge(difficulty = drill.difficulty)
                        }

                        // Problem Statement from ProblemDetail
                        AestheticCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Problem Statement",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                when {
                                    state.isFetchingStatement -> {
                                        LinearProgressIndicator(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "Loading full problem statement…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    !state.problemStatementMd.isNullOrBlank() -> {
                                        AsyncMarkdown(content = state.problemStatementMd.orEmpty())
                                    }

                                    else -> {
                                        Text(
                                            text = state.statementOfflineError
                                                ?: "Problem statement not cached offline yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        TextButton(onClick = viewModel::retryFetchStatement) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Fetch Statement")
                                        }
                                    }
                                }

                                if (drill.constraintsMd.isNotBlank()) {
                                    Text(
                                        text = "Constraints",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    AsyncMarkdown(content = drill.constraintsMd)
                                }
                            }
                        }

                        // Question 1: Pattern
                        Text(
                            text = "1. Which algorithm pattern fits best?",
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.patternOptions.forEach { opt ->
                                SprintOptionChip(
                                    label = opt,
                                    monospace = false,
                                    selected = state.selectedPattern == opt,
                                    revealed = state.isSubmitted,
                                    isCorrectOption = opt == drill.correctPattern,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.selectPattern(opt)
                                    }
                                )
                            }
                        }

                        // Question 2: Time Complexity
                        Text(
                            text = "2. Optimal Time Complexity",
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.timeOptions.forEach { opt ->
                                SprintOptionChip(
                                    label = opt,
                                    monospace = true,
                                    selected = state.selectedTime == opt,
                                    revealed = state.isSubmitted,
                                    isCorrectOption = opt == drill.correctTimeComplexity,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.selectTime(opt)
                                    }
                                )
                            }
                        }

                        // Question 3: Space Complexity
                        Text(
                            text = "3. Optimal Space Complexity",
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.spaceOptions.forEach { opt ->
                                SprintOptionChip(
                                    label = opt,
                                    monospace = true,
                                    selected = state.selectedSpace == opt,
                                    revealed = state.isSubmitted,
                                    isCorrectOption = opt == drill.correctSpaceComplexity,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.selectSpace(opt)
                                    }
                                )
                            }
                        }

                        if (!state.isSubmitted) {
                            TactileButton(
                                onClick = {
                                    viewModel.submit(timedOut = false)
                                },
                                enabled = state.selectedPattern != null &&
                                    state.selectedTime != null &&
                                    state.selectedSpace != null
                            ) {
                                Text("Check Answer", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            AestheticCard(
                                borderColor = if (state.scoreCount == 3) semantics.ac else semantics.tle
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (state.timedOut) {
                                            "Time's up · ${state.scoreCount}/3"
                                        } else {
                                            "Result · ${state.scoreCount}/3"
                                        },
                                        style = MonoTabularStyle.copy(
                                            fontSize = MaterialTheme.typography.titleMedium.fontSize,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (state.scoreCount == 3) semantics.ac else semantics.tle
                                    )
                                    Text(
                                        text = "${drill.correctPattern} · ${drill.correctTimeComplexity} · ${drill.correctSpaceComplexity}",
                                        style = MonoTabularStyle.copy(
                                            fontSize = MaterialTheme.typography.bodySmall.fontSize
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (drill.explanation.isNotBlank()) {
                                        Text(
                                            text = drill.explanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenProblem(drill.problemSlug) },
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.Code, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Solve in IDE")
                                }
                                if (state.drills.size > 1) {
                                    TactileButton(
                                        onClick = viewModel::nextDrill,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Next Drill", style = MaterialTheme.typography.labelLarge)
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
private fun SprintOptionChip(
    label: String,
    monospace: Boolean,
    selected: Boolean,
    revealed: Boolean,
    isCorrectOption: Boolean,
    onClick: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val borderColor = when {
        revealed && isCorrectOption -> semantics.ac.copy(alpha = 0.55f)
        revealed && selected && !isCorrectOption -> semantics.wa.copy(alpha = 0.55f)
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = when {
        revealed && isCorrectOption -> semantics.acContainer
        revealed && selected && !isCorrectOption -> semantics.waContainer
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val textColor = when {
        revealed && isCorrectOption -> semantics.ac
        revealed && selected && !isCorrectOption -> semantics.wa
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        enabled = !revealed,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = if (monospace) {
                    MonoTabularStyle.copy(
                        fontSize = MaterialTheme.typography.labelLarge.fontSize,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    MaterialTheme.typography.labelLarge
                },
                color = textColor
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParsonsScreen(
    drillId: String?,
    onBack: () -> Unit,
    onOpenProblem: (String) -> Unit,
    viewModel: ParsonsViewModel = hiltViewModel(
        key = "parsons_${drillId ?: "default"}",
        creationCallback = { factory: ParsonsViewModel.Factory ->
            factory.create(drillId)
        }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantics = LocalSemanticColors.current
    val codeFontSizeSp = LocalCodeFontSize.current
    val haptics = LocalHapticFeedback.current

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Parsons Puzzle", style = MaterialTheme.typography.titleLarge)
                        state.currentDrill?.let {
                            Text(
                                text = "${it.title} · ${it.language.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::resetCurrentDrill) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Shuffle and reset blocks"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }

            state.currentDrill == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No Parsons puzzles available. Sync the catalog first.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                val drill = state.currentDrill ?: return@Scaffold
                val itemHeights = remember(drill.id) { mutableStateMapOf<String, Int>() }
                var draggedId by remember(drill.id) { mutableStateOf<String?>(null) }
                var dragOffsetY by remember(drill.id) { mutableFloatStateOf(0f) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.drills.size > 1) {
                        val chipListState = rememberLazyListState()
                        LaunchedEffect(state.currentIndex) {
                            if (state.currentIndex in state.drills.indices) {
                                chipListState.animateScrollToItem(state.currentIndex)
                            }
                        }
                        LazyRow(
                            state = chipListState,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                items = state.drills,
                                key = { idx, item -> "${idx}_${item.id}" }
                            ) { idx, _ ->
                                MonochromePillChip(
                                    selected = idx == state.currentIndex,
                                    label = "Puzzle #${idx + 1}",
                                    onClick = { viewModel.selectDrill(idx) }
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DifficultyBadge(difficulty = drill.difficulty)
                        Text(
                            text = "Reorder blocks & adjust 4-space indentation",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (drill.promptSummaryMd.isNotBlank()) {
                        AsyncMarkdown(content = drill.promptSummaryMd)
                    }

                    // Draggable + Button-controlled Code Blocks with Monochrome Indent Guide Rails
                    state.blocks.forEachIndexed { idx, block ->
                        val isDragged = draggedId == block.id
                        val isWrong = state.checkResult?.wrongBlockIds?.contains(block.id) == true
                        val isCheckedSuccess = state.checkResult?.isAllCorrect == true
                        val currentBlocks by rememberUpdatedState(state.blocks)
                        var currentItemIndex by remember { mutableIntStateOf(idx) }
                        currentItemIndex = idx

                        val borderColor = when {
                            isDragged -> MaterialTheme.colorScheme.onSurface
                            isCheckedSuccess -> semantics.ac.copy(alpha = 0.65f)
                            isWrong -> semantics.wa.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDragged) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(if (isDragged) 2.dp else 1.5.dp, borderColor),
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragged) 10f else 0f)
                                .offset {
                                    IntOffset(0, if (isDragged) dragOffsetY.roundToInt() else 0)
                                }
                                .onSizeChanged { size ->
                                    itemHeights[block.id] = size.height
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DragIndicator,
                                            contentDescription = "Drag to reorder block",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .pointerInput(block.id) {
                                                    detectDragGestures(
                                                        onDragStart = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            draggedId = block.id
                                                            dragOffsetY = 0f
                                                        },
                                                        onDragEnd = {
                                                            draggedId = null
                                                            dragOffsetY = 0f
                                                        },
                                                        onDragCancel = {
                                                            draggedId = null
                                                            dragOffsetY = 0f
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffsetY += dragAmount.y
                                                            val list = currentBlocks
                                                            val curIdx = list.indexOfFirst { it.id == block.id }
                                                            if (curIdx != -1) {
                                                                val ownH = (itemHeights[block.id] ?: 140).toFloat()
                                                                val threshold = ownH * 0.6f
                                                                if (dragOffsetY > threshold && curIdx < list.lastIndex) {
                                                                    val nextH = (itemHeights[list[curIdx + 1].id] ?: 140).toFloat()
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    viewModel.moveBlock(curIdx, curIdx + 1)
                                                                    dragOffsetY -= nextH
                                                                } else if (dragOffsetY < -threshold && curIdx > 0) {
                                                                    val prevH = (itemHeights[list[curIdx - 1].id] ?: 140).toFloat()
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    viewModel.moveBlock(curIdx, curIdx - 1)
                                                                    dragOffsetY += prevH
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                        )
                                        Text(
                                            text = "INDENT ${block.userIndentLevel} (${block.userIndentLevel * 4}sp)",
                                            style = MonoTabularStyle.copy(
                                                fontSize = MaterialTheme.typography.labelSmall.fontSize
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.adjustIndent(block.id, -1)
                                            },
                                            enabled = block.userIndentLevel > 0
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.FormatIndentDecrease,
                                                contentDescription = "Decrease indent"
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.adjustIndent(block.id, +1)
                                            },
                                            enabled = block.userIndentLevel < 6
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.FormatIndentIncrease,
                                                contentDescription = "Increase indent"
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.moveBlock(currentItemIndex, currentItemIndex - 1)
                                            },
                                            enabled = currentItemIndex > 0
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowUpward,
                                                contentDescription = "Move block up"
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.moveBlock(currentItemIndex, currentItemIndex + 1)
                                            },
                                            enabled = currentItemIndex < state.blocks.lastIndex
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowDownward,
                                                contentDescription = "Move block down"
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = semantics.codeSurface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (block.userIndentLevel > 0) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .padding(end = 12.dp)
                                            ) {
                                                repeat(block.userIndentLevel) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(2.dp)
                                                            .fillMaxHeight()
                                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = block.code,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = TextUnit(
                                                codeFontSizeSp.toFloat(),
                                                TextUnitType.Sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    state.checkResult?.let { res ->
                        AestheticCard(
                            borderColor = if (res.isAllCorrect) semantics.ac else semantics.wa
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (res.isAllCorrect) {
                                        "Solved · ${res.totalBlocks}/${res.totalBlocks} blocks"
                                    } else {
                                        "Not quite yet"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (res.isAllCorrect) semantics.ac else semantics.wa
                                )
                                Text(
                                    text = "Order: ${if (res.orderCorrect) "Correct" else "Needs reordering"} · Indentation: ${res.indentCorrectCount}/${res.totalBlocks}",
                                    style = MonoTabularStyle.copy(
                                        fontSize = MaterialTheme.typography.bodySmall.fontSize
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::toggleShowSolution,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Visibility, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.showSolution) "Hide Answer" else "Solution")
                        }
                        TactileButton(
                            onClick = viewModel::checkSolution,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Check", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (state.checkResult?.isAllCorrect == true) {
                        OutlinedButton(
                            onClick = { onOpenProblem(drill.problemSlug) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Code, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Write From Scratch in Workspace")
                        }
                    }

                    AnimatedVisibility(visible = state.showSolution) {
                        val blocksById = drill.blocks.associateBy { it.id }
                        val orderedText = drill.correctOrder.mapNotNull { id ->
                            blocksById[id]?.let { b -> formatParsonsBlock(b.code, b.indentLevel) }
                        }.joinToString("\n")
                        AestheticCard(containerColor = semantics.codeSurface) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Verified Solution",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = orderedText,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
