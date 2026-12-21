package com.example.unirevise.ui.lessons

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.unirevise.data.local.LessonEntity
import com.example.unirevise.data.repository.UniReviseRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class LessonsUiState(
    val isLoading: Boolean = false,
    val isOffline: Boolean = false
)

class LessonsViewModel(
    private val repo: UniReviseRepository,
    val topicId: Int
) : ViewModel() {

    val lessons: StateFlow<List<LessonEntity>> = repo.observeLessons(topicId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(LessonsUiState())
    val uiState: StateFlow<LessonsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = LessonsUiState(isLoading = true)
            repo.refreshLessons(topicId)
                .onSuccess {
                    _uiState.value = LessonsUiState(isLoading = false, isOffline = false)
                }
                .onFailure {
                    _uiState.value = LessonsUiState(isLoading = false, isOffline = true)
                }
        }
    }

    class Factory(
        private val repo: UniReviseRepository,
        private val topicId: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LessonsViewModel(repo, topicId) as T
        }
    }
}