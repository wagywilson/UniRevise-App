package com.example.unirevise.data.remote

import retrofit2.http.*

interface ApiService {
    @POST("register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("modules")
    suspend fun getModules(@Query("updated_since") updatedSince: String? = null): ModulesResponse

    @GET("topics/{id}/lessons")
    suspend fun getTopicLessons(
        @Path("id") topicId: Int,
        @Query("updated_since") updatedSince: String? = null
    ): LessonsResponse

    @GET("topics/{id}/questions")
    suspend fun getTopicQuestions(
        @Path("id") topicId: Int,
        @Query("mode") mode: String = "quiz" // use "sync" when downloading offline
    ): QuestionsResponse

    @POST("attempts")
    suspend fun submitAttempt(@Body body: AttemptRequest): AttemptResponse

    @GET("progress")
    suspend fun getProgress(): ProgressResponse

    @GET("leaderboard")
    suspend fun getLeaderboard(
        @Query("topic_id") topicId: Int? = null,
        @Query("limit") limit: Int = 25
    ): LeaderboardResponse
}