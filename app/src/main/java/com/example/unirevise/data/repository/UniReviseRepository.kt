package com.example.unirevise.data.repository

import com.example.unirevise.data.local.*
import com.example.unirevise.data.remote.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

class UniReviseRepository(
    private val api: ApiService,
    private val dao: AppDao,
    private val session: SessionManager
) {
    private val gson = Gson()

    // --- Observed local streams (UI stays reactive offline & online) ---
    val modules: Flow<List<ModuleEntity>> = dao.observeModules()
    val topics: Flow<List<TopicEntity>> = dao.observeAllTopics()
    val attemptHistory: Flow<List<AttemptEntity>> = dao.observeAttempts()

    fun observeLessons(topicId: Int): Flow<List<LessonEntity>> = dao.observeLessons(topicId)
    fun observeLeaderboard(topicId: Int?): Flow<List<LeaderboardEntity>> = dao.observeLeaderboard(topicId)

    // --- Auth ---
    suspend fun login(email: String, password: String): Result<UserDto> = runCatching {
        val res = api.login(LoginRequest(email.trim(), password))
        session.saveSession(res.token, res.user.id, res.user.fullName, res.user.regNumber, res.user.email)
        res.user
    }

    suspend fun register(
        fullName: String,
        regNumber: String?,
        email: String,
        password: String
    ): Result<UserDto> = runCatching {
        val res = api.register(RegisterRequest(fullName.trim(), regNumber?.trim()?.ifEmpty { null }, email.trim(), password))
        session.saveSession(res.token, res.user.id, res.user.fullName, res.user.regNumber, res.user.email)
        res.user
    }

    // --- Modules & Topics ---
    suspend fun refreshModules(): Result<Unit> = runCatching {
        val res = api.getModules()
        val moduleEntities = res.modules.map {
            ModuleEntity(it.id, it.code, it.title, it.description, it.updatedAt)
        }
        val topicEntities = res.modules.flatMap { mod ->
            mod.topics.map { t ->
                val wasDownloaded = dao.getTopicById(t.id)?.isDownloaded ?: false
                TopicEntity(
                    id = t.id,
                    moduleId = t.moduleId,
                    title = t.title,
                    sortOrder = t.sortOrder,
                    quizQuestionCount = t.quizQuestionCount,
                    quizTimeLimitSec = t.quizTimeLimitSec,
                    shuffle = t.shuffle,
                    lessonCount = t.lessonCount,
                    questionCount = t.questionCount,
                    updatedAt = t.updatedAt,
                    isDownloaded = wasDownloaded
                )
            }
        }
        dao.insertModules(moduleEntities)
        dao.insertTopics(topicEntities)
    }

    // --- Download a topic (both lessons and full question bank) for offline use ---
    suspend fun downloadTopicForOffline(topicId: Int): Result<Unit> = runCatching {
        val lessonsRes = api.getTopicLessons(topicId)
        val questionsRes = api.getTopicQuestions(topicId, mode = "sync") // gets ALL questions

        dao.insertLessons(lessonsRes.lessons.map {
            LessonEntity(it.id, it.topicId, it.title, it.content, it.imageUrl, it.updatedAt)
        })
        dao.insertQuestions(questionsRes.questions.map {
            QuestionEntity(
                it.id, it.topicId, it.questionText,
                it.optionA, it.optionB, it.optionC, it.optionD,
                it.correctOption, it.explanation, it.difficulty
            )
        })
        dao.setTopicDownloaded(topicId, true)
    }

    // --- Lessons (API first, Room fallback) ---
    suspend fun refreshLessons(topicId: Int): Result<Unit> = runCatching {
        val res = api.getTopicLessons(topicId)
        dao.insertLessons(res.lessons.map {
            LessonEntity(it.id, it.topicId, it.title, it.content, it.imageUrl, it.updatedAt)
        })
    }

    // --- Quiz Questions (API quiz mode when online, shuffled Room cache when offline) ---
    suspend fun loadQuizQuestions(topicId: Int, questionCount: Int, shuffle: Boolean): List<QuestionEntity> {
        return try {
            val res = api.getTopicQuestions(topicId, mode = "quiz")
            res.questions.map {
                QuestionEntity(
                    it.id, it.topicId, it.questionText,
                    it.optionA, it.optionB, it.optionC, it.optionD,
                    it.correctOption, it.explanation, it.difficulty
                )
            }
        } catch (_: Exception) {
            val cached = dao.getQuestions(topicId)
            val ordered = if (shuffle) cached.shuffled() else cached
            ordered.take(questionCount)
        }
    }

    // --- Save attempt locally first, then try syncing immediately ---
    suspend fun saveAndSyncAttempt(
        topicId: Int,
        topicTitle: String,
        score: Int,
        totalQuestions: Int,
        timeTakenSec: Int,
        answers: List<AttemptAnswerRequest>
    ): Boolean {
        val uuid = UUID.randomUUID().toString()
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        val entity = AttemptEntity(
            clientUuid = uuid,
            topicId = topicId,
            topicTitle = topicTitle,
            score = score,
            totalQuestions = totalQuestions,
            timeTakenSec = timeTakenSec,
            takenAt = now,
            answersJson = gson.toJson(answers),
            isSynced = false
        )
        dao.insertAttempt(entity)

        return tryUploadAttempt(entity)
    }

    suspend fun syncPendingAttempts(): Int {
        var syncedCount = 0
        for (attempt in dao.getPendingAttempts()) {
            if (tryUploadAttempt(attempt)) syncedCount++
        }
        return syncedCount
    }

    private suspend fun tryUploadAttempt(entity: AttemptEntity): Boolean {
        return try {
            val type = object : TypeToken<List<AttemptAnswerRequest>>() {}.type
            val answers: List<AttemptAnswerRequest> = gson.fromJson(entity.answersJson, type) ?: emptyList()

            api.submitAttempt(
                AttemptRequest(
                    clientUuid = entity.clientUuid,
                    topicId = entity.topicId,
                    score = entity.score,
                    totalQuestions = entity.totalQuestions,
                    timeTakenSec = entity.timeTakenSec,
                    takenAt = entity.takenAt,
                    answers = answers
                )
            )
            dao.markAttemptSynced(entity.clientUuid)
            true
        } catch (_: Exception) {
            false // Stays pending in Room for WorkManager retry
        }
    }

    // --- Leaderboard (caches last successful fetch) ---
    suspend fun refreshLeaderboard(topicId: Int? = null): Result<Unit> = runCatching {
        val res = api.getLeaderboard(topicId)
        dao.clearLeaderboard(topicId)
        dao.insertLeaderboard(res.leaderboard.map {
            LeaderboardEntity(
                it.userId, it.topicId, it.fullName, it.regNumber,
                it.topicTitle, it.moduleCode, it.bestScore,
                it.totalQuestions, it.bestPercentage, it.fastestTimeSec
            )
        })
    }
}