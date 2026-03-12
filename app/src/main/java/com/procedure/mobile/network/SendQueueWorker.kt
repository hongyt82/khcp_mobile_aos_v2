package com.procedure.mobile.network

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class SendQueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        SendQueueManager.retryAll(applicationContext)
        return Result.success()
    }
}