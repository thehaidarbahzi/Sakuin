package com.example.sakuin.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters

class TransactionSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val sessions = SessionManager(applicationContext)
        if (!sessions.isLoggedIn()) return Result.success()
        val repository = FinanceRepository(sessions, applicationContext)
        repository.syncPending()
        return if (repository.pendingChangeCount() > 0) Result.retry() else Result.success()
    }
}

object SyncScheduler {
    fun enqueue(context: Context) {
        val request = OneTimeWorkRequestBuilder<TransactionSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("sakuin-transaction-sync", ExistingWorkPolicy.KEEP, request)
    }
}
