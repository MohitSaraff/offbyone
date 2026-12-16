package com.example.offbyone.feature.practice

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.data.repository.UserDataRepository
import com.example.offbyone.domain.model.ManifestInfo
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.SyncState
import com.example.offbyone.domain.model.UserProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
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
    val syncState: SyncState = SyncState.Idle
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class PracticeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(PracticeFilterState())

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
        catalogRepository.syncState
    ) { patterns, manifest, syncState ->
        Triple(patterns, manifest, syncState)
    }

    val uiState: StateFlow<PracticeUiState> = combine(
        filterState,
        filteredProblemsFlow,
        userDataRepository.observeAllProgress(),
        catalogMetaFlow
    ) { filter, problems, progress, meta ->
        PracticeUiState(
            filter = filter,
            problems = problems,
            progressBySlug = progress,
            availablePatterns = meta.first,
            manifest = meta.second,
            syncState = meta.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PracticeUiState()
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
