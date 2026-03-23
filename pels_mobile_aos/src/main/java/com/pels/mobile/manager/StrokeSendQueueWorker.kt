package com.pels.mobile.manager

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class StrokeSendQueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        StrokeSendQueueManager.retryAll(applicationContext)
        return Result.success()
    }
}
