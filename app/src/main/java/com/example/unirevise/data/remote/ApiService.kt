package com.example.unirevise.data.remote

import retrofit2.http.*

interface ApiService {
    @POST("register.php")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("login.php")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("modules.php")
    suspend fun getModules(@Query("updated_since") updatedSince: String? = null): ModulesResponse

    @GET("topic_lessons.php")
    suspend fun getTopicLessons(
        @Query("id") topicId: Int,
        @Query("updated_since") updatedSince: String? = null
    ): LessonsResponse

    @GET("topic_questions.php")
    suspend fun getTopicQuestions(
        @Query("id") topicId: Int,
        @Query("mode") mode: String = "quiz" // use "sync" when downloading offline
    ): QuestionsResponse

    @POST("attempts.php")
    suspend fun submitAttempt(@Body body: AttemptRequest): AttemptResponse

    @GET("progress.php")
    suspend fun getProgress(): ProgressResponse

    @GET("leaderboard.php")
    suspend fun getLeaderboard(
        @Query("topic_id") topicId: Int? = null,
        @Query("limit") limit: Int = 25
    ): LeaderboardResponse
}