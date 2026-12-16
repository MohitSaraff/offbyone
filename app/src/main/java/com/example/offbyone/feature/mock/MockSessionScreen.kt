package com.example.offbyone.feature.mock

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offbyone.core.ui.components.AestheticCard
import com.example.offbyone.core.ui.components.DifficultyBadge
import com.example.offbyone.core.ui.components.HeroAccentCard
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.example.offbyone.core.ui.theme.MonoTabularStyle
import com.example.offbyone.domain.model.ProblemStatus
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockSessionScreen(
    sessionId: Long?,
    mode: String,
    onBack: () -> Unit,
    onOpenProblem: (String, Long) -> Unit,
    viewModel: MockSessionViewModel = hiltViewModel(
        key = "mock_${sessionId ?: -1L}_$mode",
        creationCallback = { factory: MockSessionViewModel.Factory ->
            factory.create(sessionId = sessionId, mode = mode)
        }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantics = LocalSemanticColors.current

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = state.session?.title ?: "Timed Mock",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (state.session != null && state.session?.completedAt == null) {
                            Text(
                                text = "Hints & editorial locked",
                                style = MaterialTheme.typography.labelSmall,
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
                    val session = state.session
                    if (session != null && session.completedAt == null) {
                        val mins = state.remainingSeconds / 60
                        val secs = state.remainingSeconds % 60
                        val urgent = state.remainingSeconds < 300
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (urgent) {
                                semantics.wa.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (urgent) semantics.wa.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = "Remaining mock time",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (urgent) semantics.wa else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", mins, secs),
                                    style = MonoTabularStyle.copy(
                                        fontSize = MaterialTheme.typography.labelLarge.fontSize,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (urgent) semantics.wa else MaterialTheme.colorScheme.onPrimaryContainer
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
                    CircularProgressIndicator()
                }
            }

            state.emptyError != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = state.emptyError.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Back")
                        }
                    }
                }
            }

            state.shortfallOffer != null -> {
                val offer = state.shortfallOffer ?: return@Scaffold
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AestheticCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Shorter Mock Set Available",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = offer.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Included problems (${offer.candidateProblems.size}):",
                                style = MaterialTheme.typography.labelLarge
                            )
                            offer.candidateProblems.forEach { p ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DifficultyBadge(difficulty = p.difficulty)
                                    Text(
                                        text = p.title,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = viewModel::startOfferedShortSet,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Start Shorter Mock")
                        }
                    }
                }
            }

            else -> {
                val session = state.session ?: return@Scaffold
                val isCompleted = session.completedAt != null
                val solvedCount = if (isCompleted) {
                    maxOf(
                        session.solvedCount,
                        state.problems.count { it.progress?.status == ProblemStatus.SOLVED }
                    )
                } else {
                    state.problems.count { it.progress?.status == ProblemStatus.SOLVED }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (isCompleted) {
                        HeroAccentCard {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "MOCK SCORECARD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "$solvedCount / ${state.problems.size} problems solved",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Time elapsed: ${state.elapsedMinutes} min of ${session.durationMinutes} min",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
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
                                    text = "Interview conditions active: Hints and Editorial are locked in Workspace until you finish.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    state.problems.forEachIndexed { idx, item ->
                        val status = item.progress?.status ?: ProblemStatus.UNSEEN
                        AestheticCard(
                            onClick = { onOpenProblem(item.slug, session.id) },
                            borderColor = if (status == ProblemStatus.SOLVED) {
                                semantics.ac.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 70.dp)
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    when (status) {
                                        ProblemStatus.SOLVED -> Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = "Solved",
                                            tint = semantics.ac
                                        )

                                        ProblemStatus.ATTEMPTED -> Icon(
                                            Icons.Outlined.RadioButtonChecked,
                                            contentDescription = "Attempted",
                                            tint = semantics.tle
                                        )

                                        ProblemStatus.UNSEEN -> Text(
                                            text = "#${idx + 1}",
                                            style = MonoTabularStyle.copy(
                                                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = item.summary?.title ?: item.slug,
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
                                                text = status.name.lowercase().replaceFirstChar { it.uppercase() },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Solve problem",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (!isCompleted) {
                        Button(
                            onClick = viewModel::finishMockNow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Flag, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Finish Mock & View Scorecard")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Done")
                        }
                    }
                }
            }
        }
    }
}
