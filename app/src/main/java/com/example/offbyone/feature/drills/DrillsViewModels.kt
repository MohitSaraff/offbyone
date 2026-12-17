package com.example.offbyone.feature.drills

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.domain.model.ParsonsDrill
import com.example.offbyone.domain.model.PatternSprintDrill
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val COMPLEXITY_POOL = listOf(
    "O(1)",
    "O(log n)",
    "O(n)",
    "O(n log n)",
    "O(n^2)",
    "O(2^n)",
    "O(V + E)"
)

fun buildComplexityOptions(correctValue: String, seedKey: String): List<String> {
    val cleanCorrect = correctValue.trim()
    val distractors = COMPLEXITY_POOL
        .filterNot { it.equals(cleanCorrect, ignoreCase = true) }
        .shuffled(Random(seedKey.hashCode().toLong()))
        .take(3)
    val all = (listOf(cleanCorrect) + distractors).distinct()
    // Keep canonical complexity ordering where known
    return all.sortedBy { opt ->
        val idx = COMPLEXITY_POOL.indexOfFirst { it.equals(opt, ignoreCase = true) }
        if (idx >= 0) idx else Int.MAX_VALUE
    }
}

fun formatParsonsBlock(code: String, indentLevel: Int): String {
    val prefix = "    ".repeat(indentLevel.coerceAtLeast(0))
    return code.split('\n').joinToString("\n") { line ->
        if (line.isEmpty()) line else prefix + line
    }
}

@Immutable
data class PatternSprintUiState(
    val isLoading: Boolean = true,
    val drills: List<PatternSprintDrill> = emptyList(),
    val currentIndex: Int = 0,
    val currentDrill: PatternSprintDrill? = null,
    val problemStatementMd: String? = null,
    val isFetchingStatement: Boolean = false,
    val statementOfflineError: String? = null,
    val patternOptions: List<String> = emptyList(),
    val timeOptions: List<String> = emptyList(),
    val spaceOptions: List<String> = emptyList(),
    val selectedPattern: String? = null,
    val selectedTime: String? = null,
    val selectedSpace: String? = null,
    val secondsRemaining: Int = 60,
    val isSubmitted: Boolean = false,
    val timedOut: Boolean = false,
    val scoreCount: Int = 0
)

@HiltViewModel(assistedFactory = PatternSprintViewModel.Factory::class)
class PatternSprintViewModel @AssistedInject constructor(
    @Assisted private val initialDrillId: String?,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(initialDrillId: String?): PatternSprintViewModel
    }

    private val _uiState = MutableStateFlow(PatternSprintUiState())
    val uiState: StateFlow<PatternSprintUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var statementJob: Job? = null

    init {
        viewModelScope.launch {
            catalogRepository.observePatternDrills()
                .flowOn(Dispatchers.Default)
                .collectLatest { drills ->
                if (drills.isEmpty()) {
                    _uiState.update { it.copy(isLoading = false, drills = emptyList(), currentDrill = null) }
                } else {
                    val existingId = _uiState.value.currentDrill?.id ?: initialDrillId
                    val targetIdx = existingId?.let { id ->
                        drills.indexOfFirst { it.id == id }
                    }?.takeIf { it >= 0 } ?: 0
                    if (_uiState.value.drills != drills || _uiState.value.currentDrill == null) {
                        selectDrillInternal(drills, targetIdx)
                    }
                }
            }
        }
    }

    fun selectDrill(index: Int) {
        val drills = _uiState.value.drills
        if (index in drills.indices) {
            selectDrillInternal(drills, index)
        }
    }

    fun nextDrill() {
        val drills = _uiState.value.drills
        if (drills.isEmpty()) return
        val next = (_uiState.value.currentIndex + 1) % drills.size
        selectDrillInternal(drills, next)
    }

    fun retryFetchStatement() {
        val slug = _uiState.value.currentDrill?.problemSlug ?: return
        loadProblemStatement(slug)
    }

    fun selectPattern(option: String) {
        if (_uiState.value.isSubmitted) return
        _uiState.update { it.copy(selectedPattern = option) }
    }

    fun selectTime(option: String) {
        if (_uiState.value.isSubmitted) return
        _uiState.update { it.copy(selectedTime = option) }
    }

    fun selectSpace(option: String) {
        if (_uiState.value.isSubmitted) return
        _uiState.update { it.copy(selectedSpace = option) }
    }

    fun submit(timedOut: Boolean = false) {
        val state = _uiState.value
        val drill = state.currentDrill ?: return
        if (state.isSubmitted) return
        timerJob?.cancel()

        var score = 0
        if (state.selectedPattern == drill.correctPattern) score++
        if (state.selectedTime == drill.correctTimeComplexity) score++
        if (state.selectedSpace == drill.correctSpaceComplexity) score++

        _uiState.update {
            it.copy(
                isSubmitted = true,
                timedOut = timedOut,
                scoreCount = score
            )
        }
    }

    private fun selectDrillInternal(drills: List<PatternSprintDrill>, index: Int) {
        val drill = drills[index]
        val shuffledPatterns = drill.options.shuffled(Random(drill.id.hashCode().toLong()))
        val timeOpts = buildComplexityOptions(drill.correctTimeComplexity, "${drill.id}_t")
        val spaceOpts = buildComplexityOptions(drill.correctSpaceComplexity, "${drill.id}_s")

        _uiState.update {
            PatternSprintUiState(
                isLoading = false,
                drills = drills,
                currentIndex = index,
                currentDrill = drill,
                patternOptions = shuffledPatterns,
                timeOptions = timeOpts,
                spaceOptions = spaceOpts,
                secondsRemaining = 60
            )
        }
        loadProblemStatement(drill.problemSlug)
        startTimer()
    }

    private fun loadProblemStatement(slug: String) {
        statementJob?.cancel()
        statementJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isFetchingStatement = true,
                    problemStatementMd = null,
                    statementOfflineError = null
                )
            }
            val res = catalogRepository.getOrFetchProblemDetail(slug)
            res.onSuccess { detail ->
                _uiState.update {
                    it.copy(
                        isFetchingStatement = false,
                        problemStatementMd = detail.statementMd,
                        statementOfflineError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isFetchingStatement = false,
                        statementOfflineError = err.message ?: "Problem statement unavailable offline."
                    )
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.secondsRemaining > 0 && !_uiState.value.isSubmitted) {
                delay(1_000L)
                val next = _uiState.value.secondsRemaining - 1
                _uiState.update { it.copy(secondsRemaining = next) }
                if (next <= 0 && !_uiState.value.isSubmitted) {
                    submit(timedOut = true)
                }
            }
        }
    }
}

@Immutable
data class EditableParsonsBlock(
    val id: String,
    val code: String,
    val targetIndentLevel: Int,
    val userIndentLevel: Int
)

@Immutable
data class ParsonsCheckResult(
    val isAllCorrect: Boolean,
    val orderCorrect: Boolean,
    val indentCorrectCount: Int,
    val totalBlocks: Int,
    val wrongBlockIds: Set<String>
)

@Immutable
data class ParsonsUiState(
    val isLoading: Boolean = true,
    val drills: List<ParsonsDrill> = emptyList(),
    val currentIndex: Int = 0,
    val currentDrill: ParsonsDrill? = null,
    val blocks: List<EditableParsonsBlock> = emptyList(),
    val checkResult: ParsonsCheckResult? = null,
    val showSolution: Boolean = false
)

@HiltViewModel(assistedFactory = ParsonsViewModel.Factory::class)
class ParsonsViewModel @AssistedInject constructor(
    @Assisted private val initialDrillId: String?,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(initialDrillId: String?): ParsonsViewModel
    }

    private val _uiState = MutableStateFlow(ParsonsUiState())
    val uiState: StateFlow<ParsonsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            catalogRepository.observeParsonsDrills()
                .flowOn(Dispatchers.Default)
                .collectLatest { drills ->
                if (drills.isEmpty()) {
                    _uiState.update { it.copy(isLoading = false, drills = emptyList(), currentDrill = null) }
                } else {
                    val existingId = _uiState.value.currentDrill?.id ?: initialDrillId
                    val idx = existingId?.let { id ->
                        drills.indexOfFirst { it.id == id }
                    }?.takeIf { it >= 0 } ?: 0
                    if (_uiState.value.drills != drills || _uiState.value.currentDrill == null) {
                        loadDrill(drills, idx)
                    }
                }
            }
        }
    }

    fun selectDrill(index: Int) {
        val drills = _uiState.value.drills
        if (index in drills.indices) {
            loadDrill(drills, index)
        }
    }

    fun resetCurrentDrill() {
        val drills = _uiState.value.drills
        val idx = _uiState.value.currentIndex
        if (idx in drills.indices) {
            loadDrill(drills, idx, salt = System.currentTimeMillis())
        }
    }

    fun moveBlock(fromIndex: Int, toIndex: Int) {
        val list = _uiState.value.blocks
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val mutable = list.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        _uiState.update {
            it.copy(
                blocks = mutable,
                checkResult = null
            )
        }
    }

    fun adjustIndent(blockId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.blocks.map { block ->
                if (block.id == blockId) {
                    block.copy(userIndentLevel = (block.userIndentLevel + delta).coerceIn(0, 6))
                } else {
                    block
                }
            }
            state.copy(
                blocks = updated,
                checkResult = null
            )
        }
    }

    fun checkSolution() {
        val state = _uiState.value
        val drill = state.currentDrill ?: return
        val currentIds = state.blocks.map { it.id }
        val orderCorrect = currentIds == drill.correctOrder

        val wrongIds = mutableSetOf<String>()
        var indentOk = 0
        state.blocks.forEachIndexed { idx, block ->
            val expectedId = drill.correctOrder.getOrNull(idx)
            val positionMatches = block.id == expectedId
            val indentMatches = block.userIndentLevel == block.targetIndentLevel
            if (indentMatches) indentOk++
            if (!positionMatches || !indentMatches) {
                wrongIds.add(block.id)
            }
        }

        _uiState.update {
            it.copy(
                checkResult = ParsonsCheckResult(
                    isAllCorrect = orderCorrect && indentOk == state.blocks.size,
                    orderCorrect = orderCorrect,
                    indentCorrectCount = indentOk,
                    totalBlocks = state.blocks.size,
                    wrongBlockIds = wrongIds
                )
            )
        }
    }

    fun toggleShowSolution() {
        _uiState.update { it.copy(showSolution = !it.showSolution) }
    }

    private fun loadDrill(
        drills: List<ParsonsDrill>,
        index: Int,
        salt: Long = 0L
    ) {
        val drill = drills[index]
        val rng = Random(drill.id.hashCode().toLong() + salt)
        var shuffled = drill.blocks.shuffled(rng)
        if (drill.blocks.size > 1 && shuffled.map { it.id } == drill.correctOrder) {
            shuffled = shuffled.drop(1) + shuffled.first()
        }
        val editable = shuffled.map { b ->
            EditableParsonsBlock(
                id = b.id,
                code = b.code,
                targetIndentLevel = b.indentLevel,
                userIndentLevel = 0
            )
        }
        _uiState.update {
            ParsonsUiState(
                isLoading = false,
                drills = drills,
                currentIndex = index,
                currentDrill = drill,
                blocks = editable,
                checkResult = null,
                showSolution = false
            )
        }
    }
}
