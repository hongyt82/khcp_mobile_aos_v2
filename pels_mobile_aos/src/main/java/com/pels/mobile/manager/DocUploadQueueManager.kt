package com.pels.mobile.manager

import android.content.Context
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.daon.pdf_frame.data.ImageUploadInfo
import com.daon.pdf_frame.data.nowKorea
import com.google.gson.Gson
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamCfyUpdateMRequest
import com.pels.mobile.api.data.dto.request.PelsExamJsonSaveMRequest
import com.pels.mobile.api.data.dto.request.PelsPrstsCfy
import com.pels.mobile.datas.PDF_INFO
import com.pels.mobile.datas.UploadItem
import com.pels.mobile.frame.camera.upload.PelsMultipartUploadUtils
import com.pels.mobile.db.dao.UploadQueueDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class UPDATE_DOC_QUEUE_STATUS (
    val CHCK_SNO: Long, // 시험 고유키
    val PWPL_ID: String,
    val status: DocUploadQueueManager.SEND_QUEUE_STATUS
)

class DocUploadQueueManager(private val context: Context) {
    enum class SEND_QUEUE_STATUS {
        done,
        sending,
        waiting,
        error
    }

    enum class ITEM_TYPE(val value: String) {
        DU("DU"),
        DS("DS"),
        DI("DI");
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val mutex = Mutex()
    private val TAG = "DOC_UPLOAD"
    @Volatile private var isSending = false

    private val db = UploadQueueDao(DOFileManager.getInstance().getPELSDatabase().writableDatabase)

    val eventSuccessDocStatusCompleted = MutableLiveData<PDF_INFO>()
    val eventSuccessIamgeUploaded = MutableLiveData<ImageUploadInfo?>()

    companion object {
        val chageUpdateQueueStatus = MutableLiveData<UPDATE_DOC_QUEUE_STATUS>()

        @Volatile
        private var instance: DocUploadQueueManager? = null

        fun newInstance(context: Context): DocUploadQueueManager {
            return synchronized(this) {
                DocUploadQueueManager.Companion.instance
                    ?: DocUploadQueueManager(context.applicationContext).also { DocUploadQueueManager.Companion.instance = it }
            }
        }

        fun getInstance(): DocUploadQueueManager =
            DocUploadQueueManager.Companion.instance ?: throw IllegalStateException("DocUploadQueueManager is not initialized")

        fun retryAll(context: Context? = null) {
            //Log.d("STROKE", "load retryAll() - enqueue()")
            val manager = if (context != null) DocUploadQueueManager.Companion.newInstance(context) else DocUploadQueueManager.Companion.instance
            if (manager == null) {
                Log.w("TIME_STAMP_LOG", "retryAll skipped: manager is not initialized")
                return
            }
            manager.processQueue()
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

    fun enqueueUpdateDoc(CHCK_SNO:Long, pwplId: String, filePath: String) {
        enqueue(UploadItem(CHCK_SNO = CHCK_SNO, PWPL_ID = pwplId, type = ITEM_TYPE.DU.value, file_path = filePath))
    }

    fun enqueueChangeStatus(CHCK_SNO:Long, pwplId: String, status: String) {
        enqueue(UploadItem(CHCK_SNO = CHCK_SNO, PWPL_ID = pwplId, type = ITEM_TYPE.DS.value, status = status))
    }

    fun enqueueUploadImage(imgInfo: ImageUploadInfo) {
        val json = Gson().toJson(imgInfo)
        enqueue(UploadItem(CHCK_SNO = imgInfo.CHCK_SNO, PWPL_ID = imgInfo.pwplId, type = ITEM_TYPE.DI.value, file_path = json))
    }

    fun enqueue( item: UploadItem) {
        scope.launch {
            mutex.withLock { db.insert(item) }
            Log.d(TAG, "enqueue: type=${item.type}, path=${item.file_path}, status=${item.status}, date=${item.create_img_date}")
            processQueue()
        }
    }

    fun processQueue() {
        if (isSending) return

        Log.d(TAG, "")
        Log.d(TAG, "processQueue(): Start")

        scope.launch {
                val item = db.getFirstItem() ?: return@launch

                Log.d(TAG, "first item request db: ${item.CHCK_SNO}, ${item.PWPL_ID}, ${item.type}, ${item.file_path}, ${item.status}")

                isSending = true
                Log.d(TAG, "isSending = true")

                try {
                    if(item.type == ITEM_TYPE.DU.value && !item.file_path.isNullOrEmpty()){
                        sendUploadDocument(item.id!!, item.CHCK_SNO, item.PWPL_ID,item.file_path)

                        //같은 id, chch_sno, file_path 를 갖는 DU 이벤트 삭제....
                        db.deleteSameItem(item.type, item.CHCK_SNO.toInt(), item.PWPL_ID)
                    }else if(item.type == ITEM_TYPE.DS.value && !item.status.isNullOrEmpty()){
                        sendStatusDocument(item.id!!, item.CHCK_SNO, item.PWPL_ID,item.status)
                    }else if(item.type == ITEM_TYPE.DI.value && !item.file_path.isNullOrEmpty()){
                        val imgInfo = Gson().fromJson(item.file_path, ImageUploadInfo::class.java)
                        sendUploadImageFile(item.id!!, imgInfo)
                    }else{
                        Log.d(TAG, "error sendLog")
                        db.increaseRetry(item.id!!)
                        scheduleRetry()
                        chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(item.CHCK_SNO, item.PWPL_ID, SEND_QUEUE_STATUS.error))
                    }
                    delay(10)

                    if (db.getItemCount() > 0) {
                        scheduleRetry()
                    }

                } catch (e: Exception) {
                    Log.d(TAG, "error sendLog: ${item.CHCK_SNO}, ${item.type}, ${item.file_path}, ${item.status}")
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
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 60, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "DOCUploadQueueRetry",
            ExistingWorkPolicy.KEEP,
            work
        )
    }

    private suspend fun sendUploadDocument(id:Long, CHCK_SNO:Long, PWPL_ID: String, filePath: String){
        chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(CHCK_SNO, PWPL_ID, SEND_QUEUE_STATUS.sending))

        try {
            val file = File(filePath)
            if (!file.exists()) throw Exception("File not found: $filePath")
            val overlayJson = file.readText()

            val request = PelsExamJsonSaveMRequest(CHCK_SNO, PWPL_ID, overlayJson)
            val response = PelsApiClient.pelsApi().examJsonSaveM(request)

            if (response.isSuccess) {
                val result = response.getOrNull()
                if (result?.resultCd == true) {
                    Log.d(TAG, "✅ success id=${id}, CHCK_SNO=${CHCK_SNO}, filepath=${filePath}")
                    scope.launch { mutex.withLock { db.delete(id) } }
                    chageUpdateQueueStatus.postValue(
                        UPDATE_DOC_QUEUE_STATUS(
                            CHCK_SNO,
                            PWPL_ID,
                            SEND_QUEUE_STATUS.done
                        )
                    )
                }else{
                    Log.e(TAG, "❌ examJsonSaveM fail ${result?.resultMsg}")
                    PelsAppLog.captureError(TAG, "❌ examJsonSaveM fail ${result?.resultMsg}", null)
                    db.increaseRetry(id)
                    scheduleRetry()
                    chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(CHCK_SNO, PWPL_ID, SEND_QUEUE_STATUS.error))
                }
            } else {
                Log.e(TAG, "❌ server error ${response.getOrNull()}")
                PelsAppLog.captureError(TAG, "❌ server error ${response.getOrNull()}", null)
                db.increaseRetry(id)
                scheduleRetry()
                chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(CHCK_SNO, PWPL_ID,SEND_QUEUE_STATUS.error))
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            PelsAppLog.captureError(TAG, "❌ network error  ${e.message}", e)
            db.increaseRetry(id)
            scheduleRetry()
            chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(CHCK_SNO, PWPL_ID,SEND_QUEUE_STATUS.error))
        } finally {
            isSending = false
        }
    }

    private suspend fun sendStatusDocument(id:Long, CHCK_SNO:Long, pwplId: String, PRSTS_CFY:String){
        chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(CHCK_SNO, pwplId,SEND_QUEUE_STATUS.sending))

        try {
            val request = PelsExamCfyUpdateMRequest(CHCK_SNO.toLong(), pwplId, PelsPrstsCfy.fromCode(PRSTS_CFY))
            val response = PelsApiClient.pelsApi().examCfyUpdateM(request)

            if (response.isSuccess) {
                val result = response.getOrNull()
                if (result?.resultCd == true) {
                    Log.d(TAG, "✅ success id=${id}, CHCK_SNO=${CHCK_SNO}, PRSTS_CFY=${PRSTS_CFY}")
                    scope.launch { mutex.withLock { db.delete(id) } }
                    chageUpdateQueueStatus.postValue(
                        UPDATE_DOC_QUEUE_STATUS(
                            CHCK_SNO,
                            pwplId,
                            SEND_QUEUE_STATUS.done
                        )
                    )
                    val competedDT = nowKorea()
                    DOFileManager.getInstance().successUpdateDocumentStatus(CHCK_SNO, pwplId,PRSTS_CFY,competedDT)

                    if (PRSTS_CFY == "C") eventSuccessDocStatusCompleted.postValue(PDF_INFO(CHCK_SNO, pwplId))
                }else{
                    Log.e(TAG, "❌ examCfyUpdateM fail ${result?.resultMsg}")
                    PelsAppLog.captureError(TAG, "❌ examCfyUpdateM fail ${result?.resultMsg}", null)
                    db.increaseRetry(id)
                    scheduleRetry()
                    chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(CHCK_SNO, pwplId,SEND_QUEUE_STATUS.error))
                }
            } else {
                Log.e(TAG, "❌ server error ${response.getOrNull()}")
                PelsAppLog.captureError(TAG, "❌ server error ${response.getOrNull()}", null)
                db.increaseRetry(id)
                scheduleRetry()
                chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(CHCK_SNO, pwplId,SEND_QUEUE_STATUS.error))
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            PelsAppLog.captureError(TAG, "❌ network error  ${e.message}", e)
            db.increaseRetry(id)
            scheduleRetry()
            chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(CHCK_SNO, pwplId,SEND_QUEUE_STATUS.error))
        } finally {
            isSending = false
        }
    }

    private suspend fun sendUploadImageFile(id:Long, imgInfo: ImageUploadInfo){
        chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(imgInfo.CHCK_SNO, imgInfo.pwplId,SEND_QUEUE_STATUS.sending))

        try {
            val file = File(imgInfo.filePath)
            if (!file.exists()) throw Exception("File not found: $imgInfo.filePath")

            val part = withContext(Dispatchers.IO) {
                // 서버 파트명이 다르면 "file"을 서버 규격에 맞게 변경 필요
                PelsMultipartUploadUtils.createImagePart(
                    file = file,
                    formFieldName = "file",
                    contentType = "image/jpeg"
                )
            }

            val response = PelsApiClient.pelsApi().fileUpload(part)

            if (response.isSuccess) {
                val result = response.getOrNull()
                imgInfo.url = result?.FILE_PATH
                eventSuccessIamgeUploaded.postValue(imgInfo)
                Log.d(TAG, "✅send image success id=${id}, CHCK_SNO=${imgInfo.CHCK_SNO}, filepath=${imgInfo.filePath}")
                scope.launch { mutex.withLock { db.delete(id) } }
                chageUpdateQueueStatus.postValue(
                    UPDATE_DOC_QUEUE_STATUS(
                        imgInfo.CHCK_SNO,
                        imgInfo.pwplId,
                        SEND_QUEUE_STATUS.done
                    )
                )
            } else {
                Log.e(TAG, "❌ server error ${response.getOrNull()}")
                PelsAppLog.captureError(TAG, "❌ server error ${response.getOrNull()}", null)
                db.increaseRetry(id)
                scheduleRetry()
                chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(imgInfo.CHCK_SNO, imgInfo.pwplId,SEND_QUEUE_STATUS.error))
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            PelsAppLog.captureError(TAG, "❌ network error  ${e.message}", e)
            db.increaseRetry(id)
            scheduleRetry()
            chageUpdateQueueStatus.postValue(UPDATE_DOC_QUEUE_STATUS(imgInfo.CHCK_SNO, imgInfo.pwplId,SEND_QUEUE_STATUS.error))
        } finally {
            isSending = false
        }
    }
}