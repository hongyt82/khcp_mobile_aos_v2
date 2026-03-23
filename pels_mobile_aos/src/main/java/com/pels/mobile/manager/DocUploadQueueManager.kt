package com.pels.mobile.manager

import android.content.Context
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamCfyUpdateMRequest
import com.pels.mobile.api.data.dto.request.PelsExamJsonSaveMRequest
import com.pels.mobile.api.data.dto.request.PelsPrstsCfy
import com.pels.mobile.db.dao.UploadItem
import com.pels.mobile.db.dao.UploadQueueDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.TimeUnit

data class UPDATE_DOC_QUEUE_STATUS (
    val TST_UNQ_KY_VAL: Long, // 시험 고유키
    val status: DocUploadQueueManager.SEND_QUEUE_STATUS
)

class DocUploadQueueManager(private val context: Context) {
    enum class SEND_QUEUE_STATUS {
        done,
        sending,
        waiting,
        error
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val mutex = Mutex()
    private val TAG = "DOC_UPLOAD"
    @Volatile private var isSending = false

    private val db = UploadQueueDao(DOFileManager.getInstance().getPELSDatabase().writableDatabase)

    companion object {
        @Volatile
        private lateinit var instance: DocUploadQueueManager
        val chageUpdateQueueStatus = MutableLiveData<UPDATE_DOC_QUEUE_STATUS>()

        fun newInstance(context: Context): DocUploadQueueManager {
            DocUploadQueueManager.Companion.instance = DocUploadQueueManager(context).also { DocUploadQueueManager.Companion.instance = it }
            return DocUploadQueueManager.Companion.instance
        }

        fun getInstance(): DocUploadQueueManager = DocUploadQueueManager.Companion.instance

        fun retryAll() {
            //Log.d("DOC_UPLOAD", "load retryAll() - enqueue()")
            getInstance().processQueue()
        }
    }

    init {
        // ✅ DB에서 삭제 후 자동으로 다음 큐 처리
        db.onAfterDelete = { id ->
            isSending = false
            Log.d(TAG, "success db deleted isSending = false")
            processQueue()
        }
    }

    fun enqueueUpdateDoc(TST_UNQ_KY_VAL:Long, filePath: String) {
        enqueue(UploadItem(TST_UNQ_KY_VAL = TST_UNQ_KY_VAL, type = "DU", file_path = filePath))
    }

    fun enqueueChangeStatus(TST_UNQ_KY_VAL:Long, status: String) {
        enqueue(UploadItem(TST_UNQ_KY_VAL = TST_UNQ_KY_VAL, type = "DS", status = status))
    }

    fun enqueue( item: UploadItem) {
        scope.launch {
            mutex.withLock { db.insert(item) }
            Log.d(TAG, "upload insert db: ${item.TST_UNQ_KY_VAL}, ${item.type}, ${item.file_path}, ${item.status}")
            Log.d(TAG, "load processQueue() - enqueue()")
            processQueue()
        }
    }

    fun processQueue() {
        Log.d(TAG, "processQueue(): isSending = ${isSending}")
        if (isSending) return

        scope.launch {
                val item = db.getFirstItem() ?: return@launch

                Log.d(TAG, "first item request db: ${item.TST_UNQ_KY_VAL}, ${item.type}, ${item.file_path}, ${item.status}")

                isSending = true
                Log.d(TAG, "isSending = true")

                try {
                    if(item.type == "DU" && !item.file_path.isNullOrEmpty()){
                        sendUploadDocument(item.id!!, item.TST_UNQ_KY_VAL, item.file_path)
                    }else if(item.type == "DS" && !item.status.isNullOrEmpty()){
                        sendStatusDocument(item.id!!, item.TST_UNQ_KY_VAL, item.status)
                    }
                    delay(10)
                } catch (e: Exception) {
                    Log.d(TAG, "error sendLog: ${item.TST_UNQ_KY_VAL}, ${item.type}, ${item.file_path}, ${item.status}")
                    e.printStackTrace()
                    isSending = false
                    Log.d(TAG, "isSending = false")
                    db.increaseRetry(item.id!!)
                    scheduleRetry()
                }

        }
    }

    fun scheduleRetry() {
        val work = OneTimeWorkRequestBuilder<DocUploadQueueWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "DOCUploadQueueRetry",
            ExistingWorkPolicy.KEEP,
            work
        )
    }

    private suspend fun sendUploadDocument(id:Long, TST_UNQ_KY_VAL:Long, filePath: String){
        chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(TST_UNQ_KY_VAL, SEND_QUEUE_STATUS.sending))

        try {
            val file = File(filePath)
            if (!file.exists()) throw Exception("File not found: $filePath")
            val overlayStr = file.readText()

            val request = PelsExamJsonSaveMRequest(TST_UNQ_KY_VAL.toLong(), overlayStr)
            val response = PelsApiClient.pelsApi().examJsonSaveM(request)

            if (response.isSuccess) {
                Log.d(TAG, "✅ success id=${id}, TST_UNQ_KY_VAL=${TST_UNQ_KY_VAL}, filepath=${filePath}")
                scope.launch { mutex.withLock { db.delete(id) } }
                chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(TST_UNQ_KY_VAL, SEND_QUEUE_STATUS.done))
            } else {
                Log.e(TAG, "❌ server error ${response.getOrNull()}")
                db.increaseRetry(id)
                scheduleRetry()
                chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(TST_UNQ_KY_VAL, SEND_QUEUE_STATUS.error))
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            db.increaseRetry(id)
            scheduleRetry()
            chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(TST_UNQ_KY_VAL, SEND_QUEUE_STATUS.error))
        } finally {
            isSending = false
        }
    }

    private suspend fun sendStatusDocument(id:Long, TST_UNQ_KY_VAL:Long, PRSTS_CFY:String){
        chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(TST_UNQ_KY_VAL, SEND_QUEUE_STATUS.sending))

        try {
            val request = PelsExamCfyUpdateMRequest(TST_UNQ_KY_VAL.toLong(), PelsPrstsCfy.fromCode(PRSTS_CFY))
            val response = PelsApiClient.pelsApi().examCfyUpdateM(request)

            if (response.isSuccess) {
                Log.d(TAG, "✅ success id=${id}, TST_UNQ_KY_VAL=${TST_UNQ_KY_VAL}, PRSTS_CFY=${PRSTS_CFY}")
                scope.launch { mutex.withLock { db.delete(id) } }
                chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(TST_UNQ_KY_VAL, SEND_QUEUE_STATUS.done))
                DOFileManager.getInstance().successUpdateDocumentStatus(TST_UNQ_KY_VAL, PRSTS_CFY)
            } else {
                Log.e(TAG, "❌ server error ${response.getOrNull()}")
                db.increaseRetry(id)
                scheduleRetry()
                chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(TST_UNQ_KY_VAL, SEND_QUEUE_STATUS.error))
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            db.increaseRetry(id)
            scheduleRetry()
            chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(TST_UNQ_KY_VAL, SEND_QUEUE_STATUS.error))
        } finally {
            isSending = false
        }
    }
}