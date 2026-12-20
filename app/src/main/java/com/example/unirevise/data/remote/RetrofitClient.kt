package com.example.unirevise.data.remote

import com.example.unirevise.data.local.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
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

object RetrofitClient {
    // 10.0.2.2 points to your PC's localhost from the Android Emulator
    private const val BASE_URL = "http://10.0.2.2/unirevise/"

    fun create(sessionManager: SessionManager): ApiService {
        val authInterceptor = Interceptor { chain ->
            val token = runBlocking { sessionManager.getToken() }
            val request = chain.request().newBuilder().apply {
                if (!token.isNullOrBlank()) {
                    addHeader("Authorization", "Bearer $token")
                }
            }.build()
            chain.proceed(request)
        }

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}