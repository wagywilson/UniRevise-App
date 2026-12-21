package com.example.unirevise.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.unirevise.data.local.ModuleEntity
import com.example.unirevise.data.local.TopicEntity
import com.example.unirevise.data.repository.UniReviseRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TopicCardUi(
    val topic: TopicEntity,
    val bestPercentage: Int // 0..100 computed from saved attempts
)

data class ModuleWithTopicsUi(
    val module: ModuleEntity,
    val topics: List<TopicCardUi>
)

data class HomeUiState(
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val downloadingTopicIds: Set<Int> = emptySet(),
    val statusMessage: String? = null
)

class HomeViewModel(
    private val repo: UniReviseRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val modulesWithTopics: StateFlow<List<ModuleWithTopicsUi>> = combine(
        repo.modules,
        repo.topics,
        repo.attemptHistory,
        _searchQuery
    ) { modules, topics, attempts, query ->
        val bestByTopic = attempts.groupBy { it.topicId }.mapValues { (_, list) ->
            list.maxOfOrNull { a ->
                if (a.totalQuestions > 0) (a.score * 100) / a.totalQuestions else 0
            } ?: 0
        }

        val q = query.trim().lowercase()
        modules.mapNotNull { module ->
            val moduleMatches = q.isEmpty() ||
                    module.code.lowercase().contains(q) ||
                    module.title.lowercase().contains(q)

            val matchingTopics = topics
                .filter { it.moduleId == module.id }
                .filter { t -> q.isEmpty() || moduleMatches || t.title.lowercase().contains(q) }
                .map { t -> TopicCardUi(t, bestByTopic[t.id] ?: 0) }

            if (matchingTopics.isNotEmpty() || (moduleMatches && q.isNotEmpty())) {
                ModuleWithTopicsUi(module, matchingTopics)
            } else {
                null
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refresh()
    }

    fun onSearchChange(query: String) {
        _searchQuery.value = query
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, statusMessage = null)
            repo.refreshModules()
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isRefreshing = false, isOffline = false)
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        isRefreshing = false,
                        isOffline = true,
                        statusMessage = "You are offline. Showing saved modules."
                    )
                }
        }
    }

    fun downloadTopic(topicId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                downloadingTopicIds = _uiState.value.downloadingTopicIds + topicId,
                statusMessage = null
            )
            repo.downloadTopicForOffline(topicId)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        downloadingTopicIds = _uiState.value.downloadingTopicIds - topicId,
                        isOffline = false,
                        statusMessage = "Saved lessons and quiz questions for offline use."
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        downloadingTopicIds = _uiState.value.downloadingTopicIds - topicId,
                        isOffline = true,
                        statusMessage = "You are offline. Connect to download this topic."
                    )
                }
        }
    }

    class Factory(private val repo: UniReviseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repo) as T
        }
    }
}