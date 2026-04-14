package com.procedure.mobile.network

import android.content.Context
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.procedure.mobile.network.logApi.ApiClient
import com.daon.pdf_frame.data.CtrlLog
import com.procedure.mobile.network.db.CtrlLogDbHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.concurrent.TimeUnit

class SendQueueManager(private val context: Context) {
    enum class SEND_QUEUE_STATUS {
        done,
        sending,
        waiting,
        error
    }

    private val db = CtrlLogDbHelper(context.applicationContext)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val mutex = Mutex()
    private val TAG = "SQN"
    @Volatile private var isSending = false

    companion object {
        @Volatile private var instance: SendQueueManager? = null

        val chageSendQueueStatus = MutableLiveData<SEND_QUEUE_STATUS>(SEND_QUEUE_STATUS.done)

        fun getInstance(context: Context) =
            instance ?: synchronized(this) { instance ?: SendQueueManager(context).also { instance = it } }

        fun retryAll(context: Context) {
            Log.d("SQN", "load retryAll() - enqueue()")
            getInstance(context).processQueue()
        }
    }

    init {
        // ✅ DB에서 삭제 후 자동으로 다음 큐 처리
        db.onAfterDelete = { firstid, lastid ->
            isSending = false
            Log.d(TAG, "success db deleted isSending = false")
            Log.d(TAG, "Deleted firstid=$firstid ~ lastid=$lastid → 다음 processQueue() 호출")
            if (db.getLogCount()>0) processQueue()
        }
    }

    fun enqueue(log: CtrlLog) {
        scope.launch {
            mutex.withLock { db.insert(log) }
            Log.d(TAG, "insert db: ${log.ctrl.id}, ${log.value}")
            Log.d(TAG, "load processQueue() - enqueue()")
            processQueue()
        }
    }

    fun processQueue() {
        Log.d(TAG, "processQueue(): isSending = ${isSending}")
        if (isSending) return

        scope.launch {
            if (db.getLogCount()<=0) return@launch
            val logPair = mutex.withLock { db.getAll().firstOrNull() } ?: return@launch
            val (id, log) = logPair
            Log.d(TAG, "first item request db: ${log.ctrl.id}, ${log.value}")

            isSending = true
            Log.d(TAG, "isSending = true")

            try {
                sendLog(id, log)
                delay(10)
            } catch (e: Exception) {
                Log.e(TAG, "error sendLog: ${log.ctrl.id}, ${log.value}")
                e.printStackTrace()
                isSending = false
                Log.d(TAG, "isSending = false")
                scheduleRetry()
            }
        }
    }

    private fun sendLog(id: Long, log: CtrlLog) {
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)
        Log.d(TAG, "sendLog: ${log.ctrl.id}, ${log.value}")
        ApiClient.instance.sendLog(log)
            .enqueue(object : Callback<CtrlLog> {
                override fun onResponse(call: Call<CtrlLog>, response: Response<CtrlLog>) {
                    if (response.isSuccessful) {
                        println("✅ 전송 성공: ${log.value}")
                        Log.d(TAG, "전송 성공: ${log.ctrl.id}, ${log.value}")
                        scope.launch { mutex.withLock { db.delete(id) } }
                        isSending = false
                        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
                    } else {
                        Log.d(TAG, "서버 에러: ${log.ctrl.id}, ${log.value}")
                        println("❌ 서버 에러: ${response.code()}")
                        isSending = false
                        Log.d(TAG, "isSending = false")
                        scheduleRetry()
                        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
                    }
                }

                override fun onFailure(call: Call<CtrlLog>, t: Throwable) {
                    Log.d(TAG, "전송 실패: ${log.ctrl.id}, ${log.value}")
                    println("⚠️ 전송 실패: ${t.message}")
                    isSending = false
                    Log.d(TAG, "isSending = false")
                    scheduleRetry()
                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
                }
            })
    }

    private fun scheduleRetry() {
        val work = OneTimeWorkRequestBuilder<SendQueueWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "SendQueueRetry",
            ExistingWorkPolicy.KEEP,
            work
        )
    }
}
