package com.example.unirevise.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenLessons: (Int) -> Unit,
    onStartQuiz: (Int) -> Unit,
    onLogout: () -> Unit
) {
    val modules by viewModel.modulesWithTopics.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("UniRevise Modules") },
                actions = {
                    TextButton(onClick = { viewModel.refresh() }) {
                        Text("Refresh")
                    }
                    TextButton(onClick = onLogout) {
                        Text("Log Out")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            if (state.isOffline) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = "You are offline — downloaded lessons & quizzes still work.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::onSearchChange,
                label = { Text("Search module or topic") },
                singleLine = true,
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        TextButton(onClick = { viewModel.onSearchChange("") }) {
                            Text("Clear")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            state.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            if (state.isRefreshing && modules.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (modules.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "No matching modules or topics."
                        else "No modules loaded yet. Tap Refresh while online.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(modules, key = { it.module.id }) { item ->
                        Text(
                            text = "${item.module.code} — ${item.module.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                        if (item.module.description.isNotBlank()) {
                            Text(
                                text = item.module.description,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            item.topics.forEach { card ->
                                TopicCard(
                                    card = card,
                                    isDownloading = card.topic.id in state.downloadingTopicIds,
                                    onOpenLessons = { onOpenLessons(card.topic.id) },
                                    onStartQuiz = { onStartQuiz(card.topic.id) },
                                    onDownload = { viewModel.downloadTopic(card.topic.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicCard(
    card: TopicCardUi,
    isDownloading: Boolean,
    onOpenLessons: () -> Unit,
    onStartQuiz: () -> Unit,
    onDownload: () -> Unit
) {
    val topic = card.topic
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (topic.isDownloaded) {
                    AssistChip(
                        onClick = {},
                        label = { Text("Saved Offline") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${topic.lessonCount} lessons  •  ${topic.questionCount} quiz questions  •  Best: ${card.bestPercentage}%",
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { card.bestPercentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenLessons,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Lessons")
                }

                Button(
                    onClick = onStartQuiz,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Quiz")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onDownload,
                enabled = !isDownloading,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    when {
                        isDownloading -> "Downloading..."
                        topic.isDownloaded -> "Update offline copy"
                        else -> "Download for offline"
                    }
                )
            }
        }
    }
}