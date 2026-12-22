package com.example.unirevise.ui.progress

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.unirevise.data.repository.UniReviseRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    repo: UniReviseRepository
) {
    val topics by repo.topics.collectAsState(initial = emptyList())
    val attempts by repo.attemptHistory.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var isSyncing by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf<String?>(null) }

    val pendingCount = attempts.count { !it.isSynced }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Progress & History") },
                actions = {
                    if (pendingCount > 0) {
                        TextButton(
                            enabled = !isSyncing,
                            onClick = {
                                scope.launch {
                                    isSyncing = true
                                    syncMessage = null
                                    val synced = repo.syncPendingAttempts()
                                    isSyncing = false
                                    syncMessage = if (synced > 0) {
                                        "Synced $synced pending attempt(s)."
                                    } else {
                                        "You are offline. Attempts stay queued."
                                    }
                                }
                            }
                        ) {
                            Text(if (isSyncing) "Syncing..." else "Sync ($pendingCount)")
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            syncMessage?.let { msg ->
                item {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            item {
                Text(
                    text = "Progress by Topic",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (topics.isEmpty()) {
                item {
                    Text(
                        text = "No topics loaded yet.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(topics, key = { "topic_${it.id}" }) { topic ->
                    val topicAttempts = attempts.filter { it.topicId == topic.id }
                    val bestPct = topicAttempts.maxOfOrNull { a ->
                        if (a.totalQuestions > 0) (a.score * 100) / a.totalQuestions else 0
                    } ?: 0

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = topic.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$bestPct%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { bestPct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Attempts: ${topicAttempts.size}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Score History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (attempts.isEmpty()) {
                item {
                    Text(
                        text = "Take a quiz to see your score history here.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(attempts, key = { it.clientUuid }) { attempt ->
                    val pct = if (attempt.totalQuestions > 0) {
                        (attempt.score * 100) / attempt.totalQuestions
                    } else 0

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attempt.topicTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${attempt.score}/${attempt.totalQuestions} ($pct%)  •  ${attempt.timeTakenSec}s",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = attempt.takenAt,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(if (attempt.isSynced) "Synced" else "Pending")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}