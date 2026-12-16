package com.example.offbyone.feature.workspace

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.core.database.AttemptLogEntity
import com.example.offbyone.core.fsrs.FsrsCardState
import com.example.offbyone.core.fsrs.FsrsRating
import com.example.offbyone.core.fsrs.FsrsScheduler
import com.example.offbyone.core.judge.JudgeCaseInput
import com.example.offbyone.core.judge.JudgeResult
import com.example.offbyone.core.judge.PythonJudgeClient
import com.example.offbyone.data.preferences.AppPreferences
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.data.repository.UserDataRepository
import com.example.offbyone.domain.model.ProblemDetail
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.UserProgress
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

@Immutable
data class WorkspaceUiState(
    val slug: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val detail: ProblemDetail? = null,
    val similarProblems: List<ProblemSummary> = emptyList(),
    val progress: UserProgress = UserProgress(slug = ""),
    val code: String = "",
    val hasLoadedInitialCode: Boolean = false,
    val notesInput: String = "",
    val hasEditedNotes: Boolean = false,
    val notesSavedBanner: Boolean = false,
    val customInputJson: String = "",
    val useCustomInput: Boolean = false,
    val isRunnerWarming: Boolean = false,
    val isRunnerReady: Boolean = false,
    val isExecuting: Boolean = false,
    val executionProgressText: String = "",
    val judgeResult: JudgeResult? = null,
    val lastRunWasSubmit: Boolean = false,
    val revealedHiddenCases: Set<Int> = emptySet(),
    val revealedHintsCount: Int = 0,
    val showEditorial: Boolean = false,
    val isMockMode: Boolean = false,
    val mockRemainingSeconds: Long? = null,
    val mockExpired: Boolean = false,
    val fsrsPreviewDays: Map<FsrsRating, Int> = emptyMap(),
    val fsrsRatedLabel: String? = null,
    val recentAttempts: List<AttemptLogEntity> = emptyList(),
    val outputSwitchTick: Int = 0,
    val isDraftSaved: Boolean = true
)

@HiltViewModel(assistedFactory = WorkspaceViewModel.Factory::class)
class WorkspaceViewModel @AssistedInject constructor(
    @Assisted("slug") private val slug: String,
    @Assisted("mockSessionId") private val mockSessionId: Long?,
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository,
    private val appPreferences: AppPreferences,
    private val judgeClient: PythonJudgeClient,
    private val fsrsScheduler: FsrsScheduler
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("slug") slug: String,
            @Assisted("mockSessionId") mockSessionId: Long?
        ): WorkspaceViewModel
    }

    private val _uiState = MutableStateFlow(
        WorkspaceUiState(
            slug = slug,
            isMockMode = mockSessionId != null
        )
    )
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    private var draftSaveJob: Job? = null
    private var executionJob: Job? = null

    init {
        viewModelScope.launch {
            appPreferences.setLastOpenedSlug(slug)
        }
        observeUserProgress()
        observeAttempts()
        observeProblemDetailFlow()
        loadProblemAndDraft()
        warmupRunner()
        if (mockSessionId != null) {
            observeMockTimer(mockSessionId)
        }
    }

    private fun warmupRunner() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunnerWarming = true) }
            val ready = judgeClient.warmup()
            _uiState.update { it.copy(isRunnerWarming = false, isRunnerReady = ready) }
        }
    }

    private fun observeUserProgress() {
        viewModelScope.launch {
            userDataRepository.observeProgress(slug).collectLatest { progress ->
                val cardState = FsrsCardState(
                    stability = progress.fsrsStability,
                    difficulty = progress.fsrsDifficulty,
                    reps = progress.fsrsReps,
                    lapses = progress.fsrsLapses,
                    lastReviewedAtMillis = progress.lastReviewedAt
                )
                val previews = fsrsScheduler.previewIntervals(cardState)
                _uiState.update { state ->
                    state.copy(
                        progress = progress,
                        notesInput = if (state.hasEditedNotes) state.notesInput else progress.notesMd,
                        fsrsPreviewDays = previews
                    )
                }
            }
        }
    }

    private fun observeAttempts() {
        viewModelScope.launch {
            userDataRepository.observeAttemptsForSlug(slug).collectLatest { attempts ->
                _uiState.update { it.copy(recentAttempts = attempts) }
            }
        }
    }

    private fun observeProblemDetailFlow() {
        viewModelScope.launch {
            catalogRepository.observeProblemDetail(slug).collectLatest { detail ->
                if (detail != null) {
                    val similar = catalogRepository.getProblemsBySlugs(detail.similarSlugs)
                    val defaultCustom = detail.exampleTestCases.firstOrNull()?.stdin ?: "{}"
                    _uiState.update { state ->
                        val initialCode = if (state.hasLoadedInitialCode) {
                            state.code
                        } else {
                            detail.starterPython ?: DEFAULT_SCRATCHPAD_CODE
                        }
                        state.copy(
                            isLoading = false,
                            errorMessage = null,
                            detail = detail,
                            similarProblems = similar,
                            customInputJson = state.customInputJson.ifBlank { defaultCustom },
                            code = initialCode
                        )
                    }
                }
            }
        }
    }

    fun loadProblemAndDraft() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.detail == null, errorMessage = null) }
            val savedDraft = userDataRepository.getDraft(slug, "python")
            if (savedDraft != null) {
                _uiState.update {
                    it.copy(
                        code = savedDraft,
                        hasLoadedInitialCode = true,
                        isDraftSaved = true
                    )
                }
            }

            val result = catalogRepository.getOrFetchProblemDetail(slug)
            result.onSuccess { detail ->
                val similar = catalogRepository.getProblemsBySlugs(detail.similarSlugs)
                val defaultCustom = detail.exampleTestCases.firstOrNull()?.stdin ?: "{}"
                _uiState.update { state ->
                    val codeToShow = if (state.hasLoadedInitialCode) {
                        state.code
                    } else {
                        detail.starterPython ?: DEFAULT_SCRATCHPAD_CODE
                    }
                    state.copy(
                        isLoading = false,
                        errorMessage = null,
                        detail = detail,
                        similarProblems = similar,
                        customInputJson = state.customInputJson.ifBlank { defaultCustom },
                        code = codeToShow,
                        hasLoadedInitialCode = true
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = if (state.detail == null) {
                            err.message ?: "Unable to load problem offline."
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    private fun observeMockTimer(sessionId: Long) {
        viewModelScope.launch {
            userDataRepository.observeMockSession(sessionId).collectLatest { session ->
                if (session == null) return@collectLatest
                val endTimeMs = session.startedAt + session.durationMinutes * 60_000L
                while (true) {
                    val remainingSec = ((endTimeMs - System.currentTimeMillis()) / 1000L)
                        .coerceAtLeast(0L)
                    val expired = session.completedAt != null || remainingSec == 0L
                    _uiState.update {
                        it.copy(
                            mockRemainingSeconds = remainingSec,
                            mockExpired = expired
                        )
                    }
                    if (expired) break
                    delay(1_000L)
                }
            }
        }
    }

    fun onCodeChanged(newCode: String) {
        _uiState.update {
            it.copy(
                code = newCode,
                hasLoadedInitialCode = true,
                isDraftSaved = false
            )
        }
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(500L)
            userDataRepository.saveDraft(slug, newCode, "python")
            _uiState.update { it.copy(isDraftSaved = true) }
        }
    }

    fun saveDraftNow() {
        draftSaveJob?.cancel()
        val state = _uiState.value
        if (!state.hasLoadedInitialCode) return
        viewModelScope.launch {
            userDataRepository.saveDraft(slug, state.code, "python")
            _uiState.update { it.copy(isDraftSaved = true) }
        }
    }

    fun resetToStarter() {
        val starter = _uiState.value.detail?.starterPython ?: DEFAULT_SCRATCHPAD_CODE
        draftSaveJob?.cancel()
        _uiState.update {
            it.copy(
                code = starter,
                hasLoadedInitialCode = true,
                isDraftSaved = true
            )
        }
        viewModelScope.launch {
            userDataRepository.saveDraft(slug, starter, "python")
        }
    }

    fun toggleBookmark() {
        viewModelScope.launch {
            userDataRepository.toggleBookmark(slug)
        }
    }

    fun onNotesChanged(text: String) {
        _uiState.update {
            it.copy(
                notesInput = text,
                hasEditedNotes = true,
                notesSavedBanner = false
            )
        }
    }

    fun saveNotes() {
        val text = _uiState.value.notesInput
        viewModelScope.launch {
            userDataRepository.saveNotes(slug, text)
            _uiState.update {
                it.copy(
                    hasEditedNotes = false,
                    notesSavedBanner = true
                )
            }
        }
    }

    fun onCustomInputChanged(text: String) {
        _uiState.update { it.copy(customInputJson = text) }
    }

    fun onUseCustomInputChanged(enabled: Boolean) {
        _uiState.update { it.copy(useCustomInput = enabled) }
    }

    fun revealNextHint() {
        val state = _uiState.value
        if (state.isMockMode) return
        val total = state.detail?.hints?.size ?: 0
        if (state.revealedHintsCount < total) {
            _uiState.update { it.copy(revealedHintsCount = it.revealedHintsCount + 1) }
        }
    }

    fun toggleEditorial() {
        if (_uiState.value.isMockMode) return
        _uiState.update { it.copy(showEditorial = !it.showEditorial) }
    }

    fun toggleRevealHiddenCase(index: Int) {
        _uiState.update { state ->
            val updated = state.revealedHiddenCases.toMutableSet()
            if (!updated.add(index)) updated.remove(index)
            state.copy(revealedHiddenCases = updated)
        }
    }

    fun runCode() {
        val state = _uiState.value
        val detail = state.detail ?: return
        if (state.isExecuting) return

        val runCustom = !detail.hasPythonJudge || state.useCustomInput
        val cases = if (runCustom) {
            val stdinText = state.customInputJson.ifBlank { "{}" }
            listOf(JudgeCaseInput(stdin = stdinText, expectedStdout = "", hidden = false))
        } else {
            detail.exampleTestCases.map { tc ->
                JudgeCaseInput(stdin = tc.stdin, expectedStdout = tc.expectedStdout, hidden = false)
            }
        }

        if (cases.isEmpty()) {
            _uiState.update {
                it.copy(
                    judgeResult = JudgeResult(
                        verdict = "RUN",
                        passed = 0,
                        total = 0,
                        error = "No example test cases available. Enable Custom JSON input to test."
                    ),
                    lastRunWasSubmit = false,
                    outputSwitchTick = it.outputSwitchTick + 1
                )
            }
            return
        }

        saveDraftNow()
        executionJob?.cancel()
        executionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExecuting = true,
                    executionProgressText = "Preparing Python runner…",
                    revealedHiddenCases = emptySet(),
                    lastRunWasSubmit = false,
                    outputSwitchTick = it.outputSwitchTick + 1
                )
            }

            val result = judgeClient.execute(
                code = state.code,
                cases = cases,
                isCustom = runCustom,
                mode = "solution",
                onCaseProgress = { idx, total ->
                    _uiState.update {
                        it.copy(executionProgressText = "Running case ${idx + 1} / $total…")
                    }
                }
            )

            if (!runCustom && detail.hasPythonJudge) {
                userDataRepository.recordAttempt(
                    slug = slug,
                    mode = "run",
                    verdict = result.verdict,
                    passed = result.passed,
                    total = result.total,
                    runtimeMs = result.runtimeMs
                )
            }

            _uiState.update {
                it.copy(
                    isExecuting = false,
                    executionProgressText = "",
                    isRunnerReady = result.verdict != "TLE" && result.verdict != "RE",
                    judgeResult = result
                )
            }
        }
    }

    fun submitCode() {
        val state = _uiState.value
        val detail = state.detail ?: return
        if (!detail.hasPythonJudge || state.isExecuting) return

        val cases = buildList {
            detail.exampleTestCases.forEach { tc ->
                add(JudgeCaseInput(stdin = tc.stdin, expectedStdout = tc.expectedStdout, hidden = false))
            }
            detail.hiddenTestCases.forEach { tc ->
                add(JudgeCaseInput(stdin = tc.stdin, expectedStdout = tc.expectedStdout, hidden = true))
            }
        }

        if (cases.isEmpty()) return

        saveDraftNow()
        executionJob?.cancel()
        executionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExecuting = true,
                    executionProgressText = "Running full judge suite…",
                    revealedHiddenCases = emptySet(),
                    lastRunWasSubmit = true,
                    fsrsRatedLabel = null,
                    outputSwitchTick = it.outputSwitchTick + 1
                )
            }

            val result = judgeClient.execute(
                code = state.code,
                cases = cases,
                isCustom = false,
                mode = "solution",
                onCaseProgress = { idx, total ->
                    _uiState.update {
                        it.copy(executionProgressText = "Judging case ${idx + 1} / $total…")
                    }
                }
            )

            val mode = if (mockSessionId != null) "mock" else "submit"
            userDataRepository.recordAttempt(
                slug = slug,
                mode = mode,
                verdict = result.verdict,
                passed = result.passed,
                total = result.total,
                runtimeMs = result.runtimeMs
            )
            if (mockSessionId != null && result.verdict == "AC") {
                userDataRepository.refreshMockSolvedCount(mockSessionId)
            }

            _uiState.update {
                it.copy(
                    isExecuting = false,
                    executionProgressText = "",
                    isRunnerReady = result.verdict != "TLE" && result.verdict != "RE",
                    judgeResult = result
                )
            }
        }
    }

    fun markPracticeSolved() {
        viewModelScope.launch {
            userDataRepository.recordAttempt(
                slug = slug,
                mode = "practice_mark",
                verdict = "AC",
                passed = 0,
                total = 0,
                runtimeMs = 0L
            )
            _uiState.update {
                it.copy(
                    lastRunWasSubmit = true,
                    outputSwitchTick = it.outputSwitchTick + 1
                )
            }
        }
    }

    fun rateFsrs(rating: FsrsRating) {
        val progress = _uiState.value.progress
        val cardState = FsrsCardState(
            stability = progress.fsrsStability,
            difficulty = progress.fsrsDifficulty,
            reps = progress.fsrsReps,
            lapses = progress.fsrsLapses,
            lastReviewedAtMillis = progress.lastReviewedAt
        )
        val schedule = fsrsScheduler.schedule(cardState, rating)
        viewModelScope.launch {
            userDataRepository.updateFsrsSchedule(
                slug = slug,
                stability = schedule.stability,
                difficulty = schedule.difficulty,
                reps = schedule.reps,
                lapses = schedule.lapses,
                reviewedAt = schedule.reviewedAtMillis,
                nextReviewAt = schedule.nextReviewAtMillis
            )
            _uiState.update {
                it.copy(
                    fsrsRatedLabel = "Scheduled for ${formatIntervalDays(schedule.intervalDays)} (${rating.label})"
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        draftSaveJob?.cancel()
        val state = _uiState.value
        if (state.hasLoadedInitialCode) {
            // Best-effort non-blocking save handled by DisposableEffect as well
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                userDataRepository.saveDraft(slug, state.code, "python")
            }
        }
    }

    companion object {
        private const val DEFAULT_SCRATCHPAD_CODE = """class Solution:
    def solve(self):
        pass
"""

        fun formatIntervalDays(days: Int): String = when {
            days <= 1 -> "1 day"
            days < 30 -> "$days days"
            days < 365 -> (days / 30.0).let { if (it < 2) "1 mo" else "${it.toInt()} mos" }
            else -> String.format(Locale.US, "%.1f yr", days / 365.0)
        }
    }
}
