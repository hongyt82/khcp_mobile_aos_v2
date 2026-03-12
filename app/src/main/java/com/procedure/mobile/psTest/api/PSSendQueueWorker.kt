package com.procedure.mobile.psTest.api

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class PSSendQueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        PSSendQueueManager.retryAll(applicationContext)
        return Result.success()
    }
}