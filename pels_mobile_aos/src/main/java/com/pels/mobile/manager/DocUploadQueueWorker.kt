package com.pels.mobile.manager

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class DocUploadQueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        DocUploadQueueManager.retryAll(applicationContext)
        return Result.success()
    }
}