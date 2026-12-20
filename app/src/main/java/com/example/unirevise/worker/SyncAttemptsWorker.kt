package com.example.unirevise.worker

import android.content.Context
import androidx.work.*
import com.example.unirevise.data.local.AppDatabase
import com.example.unirevise.data.local.SessionManager
import com.example.unirevise.data.remote.RetrofitClient
import com.example.unirevise.data.repository.UniReviseRepository

class SyncAttemptsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val session = SessionManager(applicationContext)
        if (session.getToken().isNullOrBlank()) return Result.success()

        val dao = AppDatabase.getInstance(applicationContext).appDao()
        val api = RetrofitClient.create(session)
        val repo = UniReviseRepository(api, dao, session)

        return try {
            repo.syncPendingAttempts()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<SyncAttemptsWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniqueWork("sync_attempts", ExistingWorkPolicy.KEEP, request)
        }
    }
}