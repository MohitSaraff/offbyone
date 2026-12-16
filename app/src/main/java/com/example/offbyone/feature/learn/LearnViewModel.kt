package com.example.offbyone.feature.learn

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.data.preferences.AppPreferences
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.data.repository.UserDataRepository
import com.example.offbyone.domain.model.ModuleDownloadProgress
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.Roadmap
import com.example.offbyone.domain.model.SyncState
import com.example.offbyone.domain.model.UserProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class LearnUiState(
    val selectedAudience: String = "student",
    val activeRoadmap: Roadmap? = null,
    val allRoadmaps: List<Roadmap> = emptyList(),
    val problemsBySlug: Map<String, ProblemSummary> = emptyMap(),
    val progressBySlug: Map<String, UserProgress> = emptyMap(),
    val cachedSlugs: Set<String> = emptySet(),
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

    private val problemsBySlugFlow = catalogRepository.observeRoadmaps().map { roadmaps ->
        val slugs = roadmaps.flatMap { rm -> rm.modules.flatMap { it.problemSlugs } }.distinct()
        catalogRepository.getProblemsBySlugs(slugs).associateBy { it.slug }
    }

    private val dataFlow = combine(
        appPreferences.selectedAudience,
        catalogRepository.observeRoadmaps(),
        problemsBySlugFlow,
        userDataRepository.observeAllProgress(),
        catalogRepository.observeCachedProblemSlugs()
    ) { audience, roadmaps, problemsMap, progressMap, cachedSlugs ->
        DataBundle(audience, roadmaps, problemsMap, progressMap, cachedSlugs)
    }

    val uiState: StateFlow<LearnUiState> = combine(
        dataFlow,
        expandedModuleKeys,
        expandedConceptKeys,
        downloadsByKey,
        catalogRepository.syncState
    ) { data, expandedMods, expandedConcepts, downloads, syncState ->
        val activeRoadmap = data.roadmaps.firstOrNull {
            it.audience.equals(data.audience, ignoreCase = true)
        } ?: data.roadmaps.firstOrNull()

        val initialExpanded = if (expandedMods.isEmpty() && activeRoadmap != null) {
            activeRoadmap.modules.firstOrNull()?.let { setOf(it.roadmapId to it.moduleId) } ?: emptySet()
        } else {
            expandedMods
        }

        LearnUiState(
            selectedAudience = data.audience,
            activeRoadmap = activeRoadmap,
            allRoadmaps = data.roadmaps,
            problemsBySlug = data.problemsMap,
            progressBySlug = data.progressMap,
            cachedSlugs = data.cachedSlugs,
            expandedModuleKeys = initialExpanded,
            expandedConceptKeys = expandedConcepts,
            downloadsByKey = downloads,
            syncState = syncState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LearnUiState()
    )

    fun setAudience(audience: String) {
        viewModelScope.launch {
            appPreferences.setSelectedAudience(audience)
        }
    }

    fun toggleModuleExpanded(roadmapId: String, moduleId: String) {
        val key = roadmapId to moduleId
        expandedModuleKeys.update { current ->
            val base = if (current.isEmpty()) {
                uiState.value.expandedModuleKeys
            } else {
                current
            }
            if (key in base) base - key else base + key
        }
    }

    fun toggleConceptExpanded(roadmapId: String, moduleId: String) {
        val key = roadmapId to moduleId
        expandedConceptKeys.update { current ->
            if (key in current) current - key else current + key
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
        val problemsMap: Map<String, ProblemSummary>,
        val progressMap: Map<String, UserProgress>,
        val cachedSlugs: Set<String>
    )
}
