package com.example.offbyone.feature.learn

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.data.preferences.AppPreferences
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.data.repository.UserDataRepository
import com.example.offbyone.domain.model.ModuleDownloadProgress
import com.example.offbyone.domain.model.ProblemStatus
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.Roadmap
import com.example.offbyone.domain.model.RoadmapTopicSession
import com.example.offbyone.domain.model.SyncState
import com.example.offbyone.domain.model.UserProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ModuleProgressStats(
    val solvedCount: Int = 0,
    val cachedCount: Int = 0,
    val totalCount: Int = 0,
    val batchSize: Int = 8,
    val totalProblemCount: Int = 0,
    val isCurrentBatchComplete: Boolean = false,
    val hasMoreProblems: Boolean = false,
    val canLoadMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreError: String? = null,
    val isExhausted: Boolean = false,
    val isPrefetchingDetails: Boolean = false,
    val detailPrefetchError: String? = null
)

@Immutable
data class LearnUiState(
    val selectedAudience: String = "student",
    val activeRoadmap: Roadmap? = null,
    val allRoadmaps: List<Roadmap> = emptyList(),
    val problemsBySlug: Map<String, ProblemSummary> = emptyMap(),
    val progressBySlug: Map<String, UserProgress> = emptyMap(),
    val cachedSlugs: Set<String> = emptySet(),
    val roadmapTotalCount: Int = 0,
    val roadmapSolvedCount: Int = 0,
    val moduleDisplaySlugsByKey: Map<Pair<String, String>, List<String>> = emptyMap(),
    val topicSessionsByKey: Map<Pair<String, String>, RoadmapTopicSession> = emptyMap(),
    val moduleStatsByKey: Map<Pair<String, String>, ModuleProgressStats> = emptyMap(),
    val expandedModuleKeys: Set<Pair<String, String>> = emptySet(),
    val expandedConceptKeys: Set<Pair<String, String>> = emptySet(),
    val downloadsByKey: Map<Pair<String, String>, ModuleDownloadProgress> = emptyMap(),
    val syncState: SyncState = SyncState.Idle
)

@HiltViewModel
class LearnViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository,
    private val appPreferences: AppPreferences
) : ViewModel() {

    private val expandedModuleKeys = MutableStateFlow<Set<Pair<String, String>>>(emptySet())
    private val expandedConceptKeys = MutableStateFlow<Set<Pair<String, String>>>(emptySet())
    private val downloadsByKey = MutableStateFlow<Map<Pair<String, String>, ModuleDownloadProgress>>(emptyMap())
    private val loadingMoreKeys = MutableStateFlow<Set<Pair<String, String>>>(emptySet())
    private val loadMoreErrorsByKey = MutableStateFlow<Map<Pair<String, String>, String>>(emptyMap())
    private val prefetchingDetailKeys = MutableStateFlow<Set<Pair<String, String>>>(emptySet())
    private val detailErrorsByKey = MutableStateFlow<Map<Pair<String, String>, String>>(emptyMap())
    private val attemptedInitialPrefetchKeys = mutableSetOf<Pair<String, String>>()

    private val problemsBySlugFlow = combine(
        catalogRepository.observeRoadmaps(),
        catalogRepository.observeRoadmapTopicSessions()
    ) { roadmaps, sessions ->
        val initialSlugs = roadmaps.flatMap { rm -> rm.modules.flatMap { it.problemSlugs } }
        val extraSlugs = sessions.values.flatMap { it.extraSlugs }
        (initialSlugs + extraSlugs).distinct()
    }
        .map { slugs ->
            catalogRepository.getProblemsBySlugs(slugs).associateBy { it.slug }
        }
        .flowOn(Dispatchers.Default)

    private val dataFlow = combine(
        appPreferences.selectedAudience,
        catalogRepository.observeRoadmaps(),
        catalogRepository.observeRoadmapTopicSessions(),
        problemsBySlugFlow,
        userDataRepository.observeAllProgress(),
        catalogRepository.observeCachedProblemSlugs()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        DataBundle(
            audience = values[0] as String,
            roadmaps = values[1] as List<Roadmap>,
            sessionsByKey = values[2] as Map<Pair<String, String>, RoadmapTopicSession>,
            problemsMap = values[3] as Map<String, ProblemSummary>,
            progressMap = values[4] as Map<String, UserProgress>,
            cachedSlugs = values[5] as Set<String>
        )
    }

    private val batchUiFlow = combine(
        loadingMoreKeys,
        loadMoreErrorsByKey,
        prefetchingDetailKeys,
        detailErrorsByKey
    ) { loadingMore, loadErrors, prefetching, detailErrors ->
        BatchUiBundle(loadingMore, loadErrors, prefetching, detailErrors)
    }

    private val interactionFlow = combine(
        expandedModuleKeys,
        expandedConceptKeys,
        downloadsByKey,
        batchUiFlow,
        catalogRepository.syncState
    ) { expandedMods, expandedConcepts, downloads, batchUi, syncState ->
        InteractionBundle(expandedMods, expandedConcepts, downloads, batchUi, syncState)
    }

    val uiState: StateFlow<LearnUiState> = combine(
        dataFlow,
        interactionFlow
    ) { data, interaction ->
        val activeRoadmap = data.roadmaps.firstOrNull {
            it.audience.equals(data.audience, ignoreCase = true)
        } ?: data.roadmaps.firstOrNull()

        val initialExpanded = if (interaction.expandedMods.isEmpty() && activeRoadmap != null) {
            activeRoadmap.modules.firstOrNull()?.let { setOf(it.roadmapId to it.moduleId) } ?: emptySet()
        } else {
            interaction.expandedMods
        }

        var roadmapTotal = 0
        var roadmapSolved = 0
        val displaySlugsByKey = mutableMapOf<Pair<String, String>, List<String>>()
        val moduleStats = if (activeRoadmap == null) {
            emptyMap()
        } else {
            buildMap(activeRoadmap.modules.size) {
                activeRoadmap.modules.forEach { mod ->
                    val key = mod.roadmapId to mod.moduleId
                    val computed = computeModuleBatchUiState(
                        module = mod,
                        session = data.sessionsByKey[key],
                        progressMap = data.progressMap,
                        cachedSlugs = data.cachedSlugs,
                        isLoadingMore = key in interaction.batchUi.loadingMore,
                        loadMoreError = interaction.batchUi.loadErrors[key],
                        isPrefetchingDetails = key in interaction.batchUi.prefetching,
                        detailPrefetchError = interaction.batchUi.detailErrors[key]
                    )
                    displaySlugsByKey[key] = computed.displaySlugs
                    roadmapTotal += computed.stats.totalCount
                    roadmapSolved += computed.stats.solvedCount
                    put(key, computed.stats)
                }
            }
        }

        LearnUiState(
            selectedAudience = data.audience,
            activeRoadmap = activeRoadmap,
            allRoadmaps = data.roadmaps,
            problemsBySlug = data.problemsMap,
            progressBySlug = data.progressMap,
            cachedSlugs = data.cachedSlugs,
            roadmapTotalCount = roadmapTotal,
            roadmapSolvedCount = roadmapSolved,
            moduleDisplaySlugsByKey = displaySlugsByKey,
            topicSessionsByKey = data.sessionsByKey,
            moduleStatsByKey = moduleStats,
            expandedModuleKeys = initialExpanded,
            expandedConceptKeys = interaction.expandedConcepts,
            downloadsByKey = interaction.downloads,
            syncState = interaction.syncState
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LearnUiState()
        )

    init {
        viewModelScope.launch {
            uiState
                .map { state ->
                    state.expandedModuleKeys.mapNotNull { key ->
                        state.moduleDisplaySlugsByKey[key]?.let { key to it }
                    }
                }
                .distinctUntilChanged()
                .collect { expandedModules ->
                    expandedModules.forEach { (key, slugs) ->
                        if (key !in attemptedInitialPrefetchKeys && slugs.isNotEmpty()) {
                            attemptedInitialPrefetchKeys.add(key)
                            prefetchModuleDetails(key.first, key.second, slugs)
                        }
                    }
                }
        }
    }

    fun setAudience(audience: String) {
        viewModelScope.launch {
            appPreferences.setSelectedAudience(audience)
        }
    }

    fun toggleModuleExpanded(roadmapId: String, moduleId: String) {
        val key = roadmapId to moduleId
        val wasExpanded = key in uiState.value.expandedModuleKeys
        expandedModuleKeys.update { current ->
            val base = if (current.isEmpty()) {
                uiState.value.expandedModuleKeys
            } else {
                current
            }
            if (key in base) base - key else base + key
        }
        if (!wasExpanded) {
            val slugs = uiState.value.moduleDisplaySlugsByKey[key].orEmpty()
            if (slugs.isNotEmpty() && key !in attemptedInitialPrefetchKeys) {
                attemptedInitialPrefetchKeys.add(key)
                prefetchModuleDetails(roadmapId, moduleId, slugs)
            }
        }
    }

    fun toggleConceptExpanded(roadmapId: String, moduleId: String) {
        val key = roadmapId to moduleId
        expandedConceptKeys.update { current ->
            if (key in current) current - key else current + key
        }
    }

    fun loadMoreForModule(roadmapId: String, moduleId: String) {
        val key = roadmapId to moduleId
        if (key in loadingMoreKeys.value) return
        val stats = uiState.value.moduleStatsByKey[key]
        if (stats != null && !stats.canLoadMore) return

        viewModelScope.launch {
            loadingMoreKeys.update { it + key }
            loadMoreErrorsByKey.update { it - key }
            try {
                val result = catalogRepository.loadNextRoadmapBatch(roadmapId, moduleId)
                result.onSuccess { batch ->
                    if (batch.failedDetailSlugs.isNotEmpty()) {
                        detailErrorsByKey.update {
                            it + (key to "Loaded batch, but ${batch.failedDetailSlugs.size} detail(s) failed offline.")
                        }
                    } else {
                        detailErrorsByKey.update { it - key }
                    }
                }.onFailure { error ->
                    loadMoreErrorsByKey.update {
                        it + (key to (error.message ?: "Unable to load more problems. Tap Retry."))
                    }
                }
            } finally {
                loadingMoreKeys.update { it - key }
            }
        }
    }

    fun retryModuleDetails(roadmapId: String, moduleId: String) {
        val key = roadmapId to moduleId
        val slugs = uiState.value.moduleDisplaySlugsByKey[key].orEmpty()
        if (slugs.isEmpty()) return
        prefetchModuleDetails(roadmapId, moduleId, slugs)
    }

    private fun prefetchModuleDetails(
        roadmapId: String,
        moduleId: String,
        displaySlugs: List<String>
    ) {
        val key = roadmapId to moduleId
        if (key in prefetchingDetailKeys.value) return
        val cached = uiState.value.cachedSlugs
        val cappedSlugs = if (displaySlugs.size > 32) displaySlugs.take(8) else displaySlugs
        val missing = cappedSlugs.filter { it !in cached }
        if (missing.isEmpty()) return

        viewModelScope.launch {
            prefetchingDetailKeys.update { it + key }
            detailErrorsByKey.update { it - key }
            try {
                val result = catalogRepository.ensureProblemDetailsLoaded(missing)
                result.onFailure { error ->
                    detailErrorsByKey.update {
                        it + (key to (error.message ?: "Unable to fetch problem details"))
                    }
                }
            } finally {
                prefetchingDetailKeys.update { it - key }
            }
        }
    }

    fun downloadModuleOffline(roadmapId: String, moduleId: String) {
        val key = roadmapId to moduleId
        if (downloadsByKey.value[key]?.isRunning == true) return
        viewModelScope.launch {
            catalogRepository.downloadModuleProblems(roadmapId, moduleId).collect { progress ->
                downloadsByKey.update { current ->
                    current + (key to progress)
                }
            }
        }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            catalogRepository.syncIfNeeded(force = true)
        }
    }

    private data class DataBundle(
        val audience: String,
        val roadmaps: List<Roadmap>,
        val sessionsByKey: Map<Pair<String, String>, RoadmapTopicSession>,
        val problemsMap: Map<String, ProblemSummary>,
        val progressMap: Map<String, UserProgress>,
        val cachedSlugs: Set<String>
    )

    private data class BatchUiBundle(
        val loadingMore: Set<Pair<String, String>>,
        val loadErrors: Map<Pair<String, String>, String>,
        val prefetching: Set<Pair<String, String>>,
        val detailErrors: Map<Pair<String, String>, String>
    )

    private data class InteractionBundle(
        val expandedMods: Set<Pair<String, String>>,
        val expandedConcepts: Set<Pair<String, String>>,
        val downloads: Map<Pair<String, String>, ModuleDownloadProgress>,
        val batchUi: BatchUiBundle,
        val syncState: SyncState
    )
}

internal data class ComputedModuleBatchUi(
    val displaySlugs: List<String>,
    val stats: ModuleProgressStats
)

internal fun computeModuleBatchUiState(
    module: com.example.offbyone.domain.model.RoadmapModule,
    session: RoadmapTopicSession?,
    progressMap: Map<String, UserProgress>,
    cachedSlugs: Set<String>,
    isLoadingMore: Boolean = false,
    loadMoreError: String? = null,
    isPrefetchingDetails: Boolean = false,
    detailPrefetchError: String? = null
): ComputedModuleBatchUi {
    val displaySlugs = if (session == null || session.extraSlugs.isEmpty()) {
        module.problemSlugs
    } else {
        (module.problemSlugs + session.extraSlugs).distinct()
    }
    var solved = 0
    var cached = 0
    displaySlugs.forEach { slug ->
        if (progressMap[slug]?.status == ProblemStatus.SOLVED) solved++
        if (slug in cachedSlugs) cached++
    }
    val total = displaySlugs.size
    val isBatchComplete = displaySlugs.isNotEmpty() && solved == total
    val hasMore = session?.hasMore ?: module.hasMoreProblems
    val canLoadMore = isBatchComplete && hasMore
    val isExhausted = session != null && !session.hasMore

    return ComputedModuleBatchUi(
        displaySlugs = displaySlugs,
        stats = ModuleProgressStats(
            solvedCount = solved,
            cachedCount = cached,
            totalCount = total,
            batchSize = module.batchSize,
            totalProblemCount = maxOf(module.totalProblemCount, total),
            isCurrentBatchComplete = isBatchComplete,
            hasMoreProblems = hasMore,
            canLoadMore = canLoadMore,
            isLoadingMore = isLoadingMore,
            loadMoreError = loadMoreError,
            isExhausted = isExhausted,
            isPrefetchingDetails = isPrefetchingDetails,
            detailPrefetchError = detailPrefetchError
        )
    )
}
