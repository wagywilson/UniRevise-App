package com.example.unirevise.ui.quiz

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.unirevise.data.local.QuestionEntity
import com.example.unirevise.data.local.TopicEntity
import com.example.unirevise.data.remote.AttemptAnswerRequest
import com.example.unirevise.data.repository.UniReviseRepository
import com.example.unirevise.worker.SyncAttemptsWorker
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class WrongAnswerReview(
    val question: QuestionEntity,
    val selectedOption: String
)

data class QuizUiState(
    val isLoading: Boolean = true,
    val topicTitle: String = "Quiz",
    val questions: List<QuestionEntity> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: String? = null,
    val isAnswerSubmitted: Boolean = false,
    val answers: List<AttemptAnswerRequest> = emptyList(),
    val wrongReviews: List<WrongAnswerReview> = emptyList(),
    val isFinished: Boolean = false,
    val score: Int = 0,
    val timeTakenSec: Int = 0,
    val isSynced: Boolean? = null,
    val errorMessage: String? = null
) {
    val currentQuestion: QuestionEntity? get() = questions.getOrNull(currentIndex)
    val percentage: Int
        get() = if (questions.isNotEmpty()) (score * 100) / questions.size else 0
}

class QuizViewModel(
    private val repo: UniReviseRepository,
    private val appContext: Context,
    private val topicId: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var startTimeMs: Long = 0L

    init {
        loadQuiz()
    }

    fun loadQuiz() {
        viewModelScope.launch {
            _uiState.value = QuizUiState(isLoading = true)

            val topic: TopicEntity? = repo.topics.first().find { it.id == topicId }
            val questionCount = topic?.quizQuestionCount ?: 5
            val shuffle = topic?.shuffle ?: true
            val title = topic?.title ?: "Quiz"

            val questions = repo.loadQuizQuestions(topicId, questionCount, shuffle)
            if (questions.isEmpty()) {
                _uiState.value = QuizUiState(
                    isLoading = false,
                    topicTitle = title,
                    errorMessage = "You are offline and this topic hasn't been downloaded yet (or it has no questions)."
                )
                return@launch
            }

            startTimeMs = System.currentTimeMillis()
            _uiState.value = QuizUiState(
                isLoading = false,
                topicTitle = title,
                questions = questions
            )
        }
    }

    fun selectAnswer(optionLetter: String) {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        if (state.isAnswerSubmitted || state.isFinished) return

        val isCorrect = optionLetter.equals(question.correctOption, ignoreCase = true)
        val newAnswer = AttemptAnswerRequest(
            questionId = question.id,
            selectedOption = optionLetter,
            isCorrect = isCorrect
        )
        val updatedWrong = if (!isCorrect) {
            state.wrongReviews + WrongAnswerReview(question, optionLetter)
        } else {
            state.wrongReviews
        }

        _uiState.update {
            it.copy(
                selectedOption = optionLetter,
                isAnswerSubmitted = true,
                score = if (isCorrect) it.score + 1 else it.score,
                answers = it.answers + newAnswer,
                wrongReviews = updatedWrong
            )
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.currentIndex + 1 < state.questions.size) {
            _uiState.update {
                it.copy(
                    currentIndex = it.currentIndex + 1,
                    selectedOption = null,
                    isAnswerSubmitted = false
                )
            }
        } else {
            finishQuiz()
        }
    }

    private fun finishQuiz() {
        val state = _uiState.value
        if (state.isFinished) return

        val timeTaken = ((System.currentTimeMillis() - startTimeMs) / 1000L)
            .toInt()
            .coerceAtLeast(1)

        _uiState.update {
            it.copy(
                isFinished = true,
                timeTakenSec = timeTaken
            )
        }

        viewModelScope.launch {
            val synced = repo.saveAndSyncAttempt(
                topicId = topicId,
                topicTitle = state.topicTitle,
                score = state.score,
                totalQuestions = state.questions.size,
                timeTakenSec = timeTaken,
                answers = state.answers
            )
            _uiState.update { it.copy(isSynced = synced) }
            if (!synced) {
                SyncAttemptsWorker.enqueue(appContext)
            }
        }
    }

    class Factory(
        private val repo: UniReviseRepository,
        private val appContext: Context,
        private val topicId: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QuizViewModel(repo, appContext.applicationContext, topicId) as T
        }
    }
}