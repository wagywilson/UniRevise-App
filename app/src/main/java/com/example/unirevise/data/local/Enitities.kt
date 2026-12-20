package com.example.unirevise.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "modules")
data class ModuleEntity(
    @PrimaryKey val id: Int,
    val code: String,
    val title: String,
    val description: String,
    val updatedAt: String
)

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: Int,
    val moduleId: Int,
    val title: String,
    val sortOrder: Int,
    val quizQuestionCount: Int,
    val quizTimeLimitSec: Int,
    val shuffle: Boolean,
    val lessonCount: Int,
    val questionCount: Int,
    val updatedAt: String,
    val isDownloaded: Boolean = false // Tracks the "Downloaded" badge
)

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey val id: Int,
    val topicId: Int,
    val title: String,
    val content: String,
    val imageUrl: String?,
    val updatedAt: String
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: Int,
    val topicId: Int,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctOption: String,
    val explanation: String,
    val difficulty: String
)

@Entity(tableName = "attempts")
data class AttemptEntity(
    @PrimaryKey val clientUuid: String, // Matches backend deduplication key
    val topicId: Int,
    val topicTitle: String,
    val score: Int,
    val totalQuestions: Int,
    val timeTakenSec: Int,
    val takenAt: String,
    val answersJson: String,            // Serialized List<AttemptAnswerRequest>
    val isSynced: Boolean = false       // false = pending upload
)

@Entity(
    tableName = "leaderboard",
    primaryKeys = ["userId", "topicId"]
)
data class LeaderboardEntity(
    val userId: Int,
    val topicId: Int,
    val fullName: String,
    val regNumber: String?,
    val topicTitle: String,
    val moduleCode: String,
    val bestScore: Int,
    val totalQuestions: Int,
    val bestPercentage: Double,
    val fastestTimeSec: Int
)