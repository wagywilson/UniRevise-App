package com.example.unirevise.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- Modules & Topics ---
    @Query("SELECT * FROM modules ORDER BY code ASC")
    fun observeModules(): Flow<List<ModuleEntity>>

    @Query("SELECT * FROM topics ORDER BY sortOrder ASC, id ASC")
    fun observeAllTopics(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics WHERE id = :topicId LIMIT 1")
    suspend fun getTopicById(topicId: Int): TopicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModules(modules: List<ModuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<TopicEntity>)

    @Query("UPDATE topics SET isDownloaded = :downloaded WHERE id = :topicId")
    suspend fun setTopicDownloaded(topicId: Int, downloaded: Boolean): Int

    // --- Lessons ---
    @Query("SELECT * FROM lessons WHERE topicId = :topicId ORDER BY id ASC")
    fun observeLessons(topicId: Int): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE topicId = :topicId ORDER BY id ASC")
    suspend fun getLessons(topicId: Int): List<LessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    // --- Questions ---
    @Query("SELECT * FROM questions WHERE topicId = :topicId ORDER BY id ASC")
    suspend fun getQuestions(topicId: Int): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    // --- Attempts (score history + offline sync queue) ---
    @Query("SELECT * FROM attempts ORDER BY takenAt DESC")
    fun observeAttempts(): Flow<List<AttemptEntity>>

    @Query("SELECT * FROM attempts WHERE isSynced = 0")
    suspend fun getPendingAttempts(): List<AttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: AttemptEntity)

    @Query("UPDATE attempts SET isSynced = 1 WHERE clientUuid = :uuid")
    suspend fun markAttemptSynced(uuid: String): Int

    // --- Leaderboard ---
    @Query("SELECT * FROM leaderboard WHERE (:topicId IS NULL OR topicId = :topicId) ORDER BY bestPercentage DESC, fastestTimeSec ASC")
    fun observeLeaderboard(topicId: Int?): Flow<List<LeaderboardEntity>>

    @Query("DELETE FROM leaderboard WHERE (:topicId IS NULL OR topicId = :topicId)")
    suspend fun clearLeaderboard(topicId: Int?): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboard(entries: List<LeaderboardEntity>)
}