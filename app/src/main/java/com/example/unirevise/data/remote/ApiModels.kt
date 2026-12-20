package com.example.unirevise.data.remote

import com.google.gson.annotations.SerializedName

// --- Auth ---
data class RegisterRequest(
    @SerializedName("full_name") val fullName: String,
    @SerializedName("reg_number") val regNumber: String?,
    val email: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

data class UserDto(
    val id: Int,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("reg_number") val regNumber: String?,
    val email: String,
    val role: String,
    @SerializedName("is_active") val isActive: Boolean
)

// --- Modules & Topics ---
data class ModulesResponse(
    val modules: List<ModuleDto>,
    @SerializedName("synced_at") val syncedAt: String
)

data class ModuleDto(
    val id: Int,
    val code: String,
    val title: String,
    val description: String,
    @SerializedName("updated_at") val updatedAt: String,
    val topics: List<TopicDto>
)

data class TopicDto(
    val id: Int,
    @SerializedName("module_id") val moduleId: Int,
    val title: String,
    @SerializedName("sort_order") val sortOrder: Int,
    @SerializedName("quiz_question_count") val quizQuestionCount: Int,
    @SerializedName("quiz_time_limit_sec") val quizTimeLimitSec: Int,
    val shuffle: Boolean,
    @SerializedName("updated_at") val updatedAt: String,
    @SerializedName("lesson_count") val lessonCount: Int,
    @SerializedName("question_count") val questionCount: Int
)

// --- Lessons ---
data class LessonsResponse(
    @SerializedName("topic_id") val topicId: Int,
    @SerializedName("topic_title") val topicTitle: String,
    val lessons: List<LessonDto>
)

data class LessonDto(
    val id: Int,
    @SerializedName("topic_id") val topicId: Int,
    val title: String,
    val content: String,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("updated_at") val updatedAt: String
)

// --- Questions ---
data class QuestionsResponse(
    @SerializedName("topic_id") val topicId: Int,
    @SerializedName("topic_title") val topicTitle: String,
    @SerializedName("quiz_settings") val quizSettings: QuizSettingsDto,
    val questions: List<QuestionDto>
)

data class QuizSettingsDto(
    @SerializedName("quiz_question_count") val quizQuestionCount: Int,
    @SerializedName("quiz_time_limit_sec") val quizTimeLimitSec: Int,
    val shuffle: Boolean
)

data class QuestionDto(
    val id: Int,
    @SerializedName("topic_id") val topicId: Int,
    @SerializedName("question_text") val questionText: String,
    @SerializedName("option_a") val optionA: String,
    @SerializedName("option_b") val optionB: String,
    @SerializedName("option_c") val optionC: String,
    @SerializedName("option_d") val optionD: String,
    @SerializedName("correct_option") val correctOption: String,
    val explanation: String,
    val difficulty: String
)

// --- Quiz Attempts ---
data class AttemptRequest(
    @SerializedName("client_uuid") val clientUuid: String,
    @SerializedName("topic_id") val topicId: Int,
    val score: Int,
    @SerializedName("total_questions") val totalQuestions: Int,
    @SerializedName("time_taken_sec") val timeTakenSec: Int,
    @SerializedName("taken_at") val takenAt: String,
    val answers: List<AttemptAnswerRequest>
)

data class AttemptAnswerRequest(
    @SerializedName("question_id") val questionId: Int,
    @SerializedName("selected_option") val selectedOption: String,
    @SerializedName("is_correct") val isCorrect: Boolean
)

data class AttemptResponse(
    val deduplicated: Boolean,
    val attempt: AttemptDto
)

data class AttemptDto(
    val id: Int,
    @SerializedName("client_uuid") val clientUuid: String,
    @SerializedName("topic_id") val topicId: Int,
    val score: Int,
    @SerializedName("total_questions") val totalQuestions: Int,
    @SerializedName("time_taken_sec") val timeTakenSec: Int,
    @SerializedName("taken_at") val takenAt: String
)

// --- Progress & Leaderboard ---
data class ProgressResponse(val progress: List<TopicProgressDto>)

data class TopicProgressDto(
    @SerializedName("topic_id") val topicId: Int,
    @SerializedName("topic_title") val topicTitle: String,
    @SerializedName("module_code") val moduleCode: String,
    @SerializedName("attempt_count") val attemptCount: Int,
    @SerializedName("best_score") val bestScore: Int?,
    @SerializedName("total_questions") val totalQuestions: Int?,
    @SerializedName("best_percentage") val bestPercentage: Double?
)

data class LeaderboardResponse(val leaderboard: List<LeaderboardEntryDto>)

data class LeaderboardEntryDto(
    @SerializedName("user_id") val userId: Int,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("reg_number") val regNumber: String?,
    @SerializedName("topic_id") val topicId: Int,
    @SerializedName("topic_title") val topicTitle: String,
    @SerializedName("module_code") val moduleCode: String,
    @SerializedName("best_score") val bestScore: Int,
    @SerializedName("total_questions") val totalQuestions: Int,
    @SerializedName("best_percentage") val bestPercentage: Double,
    @SerializedName("fastest_time_sec") val fastestTimeSec: Int
)