package com.example.offbyone.feature.practice

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.data.preferences.AppPreferences
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.data.repository.UserDataRepository
import com.example.offbyone.domain.model.ManifestInfo
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.RandomProblemsBatch
import com.example.offbyone.domain.model.SyncState
import com.example.offbyone.domain.model.UserProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class PracticeFilterState(
    val query: String = "",
    val judgeOnly: Boolean = true,
    val difficulty: String? = null,
    val pattern: String? = null,
    val bookmarkedOnly: Boolean = false,
    val statusFilter: String? = null
) {
    val hasExtraFilters: Boolean
        get() = query.isNotBlank() ||
            !judgeOnly ||
            difficulty != null ||
            pattern != null ||
            bookmarkedOnly ||
            statusFilter != null
}

@Immutable
data class PracticeUiState(
    val filter: PracticeFilterState = PracticeFilterState(),
    val problems: List<ProblemSummary> = emptyList(),
    val progressBySlug: Map<String, UserProgress> = emptyMap(),
    val availablePatterns: List<String> = emptyList(),
    val manifest: ManifestInfo? = null,
    val syncState: SyncState = SyncState.Idle,
    val selectedAudience: String = "student",
    val randomBatch: RandomProblemsBatch? = null,
    val isRandomLoading: Boolean = false,
    val randomError: String? = null
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class PracticeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository,
    appPreferences: AppPreferences
) : ViewModel() {

    private val filterState = MutableStateFlow(PracticeFilterState())
    private val randomState = MutableStateFlow(Triple<RandomProblemsBatch?, Boolean, String?>(null, false, null))

    private val queryDebounced = filterState
        .debounce(150L)
        .distinctUntilChanged()

    private val filteredProblemsFlow = queryDebounced.flatMapLatest { filter ->
        catalogRepository.observeProblems(
            query = filter.query,
            judgeOnly = filter.judgeOnly,
            difficulty = filter.difficulty,
            pattern = filter.pattern,
            bookmarkedOnly = filter.bookmarkedOnly,
            statusFilter = filter.statusFilter
        )
    }

    private val catalogMetaFlow = combine(
        catalogRepository.observeAllPatterns(),
        catalogRepository.observeManifest(),
        catalogRepository.syncState,
        appPreferences.selectedAudience
    ) { patterns, manifest, syncState, audience ->
        MetaHolder(patterns, manifest, syncState, audience)
    }

    val uiState: StateFlow<PracticeUiState> = combine(
        filterState,
        filteredProblemsFlow,
        userDataRepository.observeAllProgress(),
        catalogMetaFlow,
        randomState
    ) { filter, problems, progress, meta, random ->
        PracticeUiState(
            filter = filter,
            problems = problems,
            progressBySlug = progress,
            availablePatterns = meta.patterns,
            manifest = meta.manifest,
            syncState = meta.syncState,
            selectedAudience = meta.audience,
            randomBatch = random.first,
            isRandomLoading = random.second,
            randomError = random.third
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PracticeUiState()
        )

    private data class MetaHolder(
        val patterns: List<String>,
        val manifest: ManifestInfo?,
        val syncState: SyncState,
        val audience: String
    )

    fun onQueryChanged(query: String) {
        filterState.update { it.copy(query = query) }
    }

    fun toggleJudgeOnly() {
        filterState.update { it.copy(judgeOnly = !it.judgeOnly) }
    }

    fun setJudgeOnly(enabled: Boolean) {
        filterState.update { it.copy(judgeOnly = enabled) }
    }

    fun setDifficulty(difficulty: String?) {
        filterState.update {
            it.copy(difficulty = if (it.difficulty == difficulty) null else difficulty)
        }
    }

    fun setPattern(pattern: String?) {
        filterState.update { it.copy(pattern = pattern) }
    }

    fun toggleBookmarkedOnly() {
        filterState.update { it.copy(bookmarkedOnly = !it.bookmarkedOnly) }
    }

    fun setStatusFilter(status: String?) {
        filterState.update {
            it.copy(statusFilter = if (it.statusFilter == status) null else status)
        }
    }

    fun clearFilters() {
        filterState.value = PracticeFilterState()
    }

    fun drawRandomBatch(count: Int = 10) {
        val current = uiState.value
        val filter = current.filter
        viewModelScope.launch {
            randomState.update { it.copy(second = true, third = null) }
            val result = catalogRepository.getRandomProblems(
                count = count,
                audience = if (filter.difficulty == null) current.selectedAudience else null,
                pattern = filter.pattern,
                difficulty = filter.difficulty,
                judgeOnlyFallback = filter.judgeOnly
            )
            result.onSuccess { batch ->
                randomState.value = Triple(batch, false, null)
            }.onFailure { err ->
                randomState.update {
                    it.copy(second = false, third = err.message ?: "Unable to fetch random set")
                }
            }
        }
    }

    fun clearRandomBatch() {
        randomState.value = Triple(null, false, null)
    }

    fun toggleBookmark(slug: String) {
        viewModelScope.launch {
            userDataRepository.toggleBookmark(slug)
        }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            catalogRepository.syncIfNeeded(force = true)
        }
    }
}
