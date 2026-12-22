package com.example.unirevise.ui.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.unirevise.data.local.QuestionEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onExit: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.topicTitle) },
                navigationIcon = {
                    TextButton(onClick = onExit) { Text("Back") }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                state.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.errorMessage ?: "",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onExit) { Text("Back to Modules") }
                    }
                }

                state.isFinished -> {
                    QuizResultView(
                        state = state,
                        onRetry = { viewModel.loadQuiz() },
                        onDone = onExit
                    )
                }

                else -> {
                    val question = state.currentQuestion ?: return@Box
                    ActiveQuestionView(
                        question = question,
                        index = state.currentIndex,
                        total = state.questions.size,
                        selectedOption = state.selectedOption,
                        isSubmitted = state.isAnswerSubmitted,
                        onSelectOption = viewModel::selectAnswer,
                        onNext = viewModel::nextQuestion
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveQuestionView(
    question: QuestionEntity,
    index: Int,
    total: Int,
    selectedOption: String?,
    isSubmitted: Boolean,
    onSelectOption: (String) -> Unit,
    onNext: () -> Unit
) {
    val options = listOf(
        "A" to question.optionA,
        "B" to question.optionB,
        "C" to question.optionC,
        "D" to question.optionD
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Question ${index + 1} of $total",
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / total.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = question.questionText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(16.dp))

        options.forEach { (letter, text) ->
            val isCorrectOption = letter.equals(question.correctOption, ignoreCase = true)
            val isSelected = letter == selectedOption

            val borderColor = when {
                isSubmitted && isCorrectOption -> Color(0xFF2E7D32)
                isSubmitted && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val bgColor = when {
                isSubmitted && isCorrectOption -> Color(0xFFE8F5E9)
                isSubmitted && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = bgColor),
                border = BorderStroke(1.5.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clickable(enabled = !isSubmitted) { onSelectOption(letter) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$letter.",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }

        if (isSubmitted) {
            val wasCorrect = selectedOption.equals(question.correctOption, ignoreCase = true)
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (wasCorrect) Color(0xFFE8F5E9)
                    else MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (wasCorrect) "Correct!"
                        else "Wrong — Correct answer: ${question.correctOption}",
                        fontWeight = FontWeight.Bold,
                        color = if (wasCorrect) Color(0xFF1B5E20)
                        else MaterialTheme.colorScheme.onErrorContainer
                    )
                    if (question.explanation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (wasCorrect) Color(0xFF1B5E20)
                            else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (index + 1 < total) "Next Question" else "Finish Quiz")
            }
        }
    }
}

@Composable
private fun QuizResultView(
    state: QuizUiState,
    onRetry: () -> Unit,
    onDone: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Quiz Complete!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${state.score} / ${state.questions.size}  (${state.percentage}%)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Time taken: ${state.timeTakenSec} sec",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when (state.isSynced) {
                            true -> "Score saved to server."
                            false -> "You are offline. Saved locally & will sync automatically."
                            null -> "Saving attempt..."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                    Text("Retake Quiz")
                }
                Button(onClick = onDone, modifier = Modifier.weight(1f)) {
                    Text("Done")
                }
            }
        }

        if (state.wrongReviews.isNotEmpty()) {
            item {
                Text(
                    text = "Review Wrong Answers (${state.wrongReviews.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(state.wrongReviews, key = { it.question.id }) { review ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = review.question.questionText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your answer: ${review.selectedOption}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Correct answer: ${review.question.correctOption} — ${optionText(review.question, review.question.correctOption)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        if (review.question.explanation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = review.question.explanation,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun optionText(q: QuestionEntity, letter: String): String {
    return when (letter.uppercase()) {
        "A" -> q.optionA
        "B" -> q.optionB
        "C" -> q.optionC
        "D" -> q.optionD
        else -> ""
    }
}