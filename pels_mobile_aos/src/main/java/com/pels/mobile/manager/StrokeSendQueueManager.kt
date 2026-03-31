package com.pels.mobile.manager

import android.content.Context
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.PathDeltaData
import com.daon.pdf_frame.data.nowKorea
import com.google.gson.Gson
import com.pels.mobile.api.PSApiService
import com.pels.mobile.api.StrokeRequest
import com.pels.mobile.api.TSI_TYPE
import com.pels.mobile.api.createRetrofitServiceStroke
import com.pels.mobile.db.StrockeDBHelper
import com.pels.mobile.session.PelsLoginSessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

class StrokeSendQueueManager(private val context: Context) {
    enum class SEND_QUEUE_STATUS {
        done,
        sending,
        waiting,
        error
    }

    private val db = StrockeDBHelper(context.applicationContext)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val mutex = Mutex()
    private val TAG = "TIME_STAMP_LOG"
    @Volatile private var isSending = false

    private var oldCtrLog: CtrlLog? = null //이벤트 중복 입력 방지용

    companion object {
        @Volatile
        private var instance: StrokeSendQueueManager? = null
        val chageSendQueueStatus = MutableLiveData<SEND_QUEUE_STATUS>(SEND_QUEUE_STATUS.done)

        fun newInstance(context: Context): StrokeSendQueueManager {
            return synchronized(this) {
                instance ?: StrokeSendQueueManager(context.applicationContext).also { instance = it }
            }
        }

        fun getInstance(): StrokeSendQueueManager =
            instance ?: throw IllegalStateException("StrokeSendQueueManager is not initialized")

        fun retryAll(context: Context? = null) {
            //Log.d("STROKE", "load retryAll() - enqueue()")
            val manager = if (context != null) newInstance(context) else instance
            if (manager == null) {
                Log.w("TIME_STAMP_LOG", "retryAll skipped: manager is not initialized")
                return
            }
            manager.processQueue()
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
        //재등록 방지
        oldCtrLog?.apply {
            if (log.ctrl.id == ctrl.id &&
                log.ctrl.type == ctrl.type &&
                log.doc.pageNo == doc.pageNo &&
                log.doc.id == doc.id &&
                log.doc.publishId == doc.publishId &&
                log.value == value &&
                log.userId == userId) return
        }

        scope.launch {
            val type = classifyType(log)
            mutex.withLock { db.insert(type, log) }
            Log.d(TAG, "ps insert db: ${log.ctrl.type}, ${log.ctrl.id}, ${log.value}")
            Log.d(TAG, "load processQueue() - enqueue()")
            processQueue()
            oldCtrLog = log
        }
    }

    fun classifyType(log: CtrlLog): Int {
        when (log.ctrl.type){
            DOControlType.DRAWING.value -> {

            }
            DOControlType.ADD_PAGE.value -> {
                return TSI_TYPE.PAGE_ADD.value
            }
            DOControlType.REMOVE_PAGE.value -> {
                return TSI_TYPE.PAGE_DEL.value
            }
            DOControlType.ATTACHMENT_CAMERA.value -> {

            }
        }

        return -1
    }

    fun processQueue() {
        Log.d(TAG, "processQueue(): isSending = ${isSending}")
        if (isSending) return

        scope.launch {
//            val listLogPair = mutex.withLock { db.getListLimit(listOf({TSI_TYPE.STROKE_ADD, TSI_TYPE.STROKE_DEL}),100) }
//
//            if (listLogPair.isNullOrEmpty()) return@launch
//            else if (listLogPair.size == 1) {
//                val (id, log) = listLogPair[0]
//                Log.d(TAG, "first item request db: ${log.ctrl.id}, ${log.value}")
//
//                isSending = true
//                Log.d(TAG, "isSending = true")
//
//                try {
//                    sendLog(id, log)
//                    delay(10)
//                } catch (e: Exception) {
//                    Log.d(TAG, "error sendLog: ${log.ctrl.id}, ${log.value}")
//                    e.printStackTrace()
//                    isSending = false
//                    Log.d(TAG, "isSending = false")
//                    scheduleRetry()
//                }
//            }else {
//                val listSendLogPair: MutableList<Pair<Long, CtrlLog>> = mutableListOf()
//                for (i in 0 until minOf(100, listLogPair.size)) {
//                    listSendLogPair.add(listLogPair[i])
//                }
//
//                isSending = true
//                Log.d(TAG, "isSending = true")
//
//                try{
//                    sendListLog(listSendLogPair)
//                    delay(10)
//                } catch (e: Exception) {
//                    Log.d(TAG, "error sendListLog: ${listSendLogPair.toLog()}")
//                    e.printStackTrace()
//                    isSending = false
//                    Log.d(TAG, "isSending = false")
//                    scheduleRetry()
//                }
//            }
        }
    }

    fun sendLog(id: Long, log: CtrlLog) {
        // CtrlLog → StrokeMeta / Path 변환
        if (log.ctrl.type == "drawing"){
            scope.launch {
                sendStrokeInfo(id, log)
            }
        }else{
            scope.launch {
                mutex.withLock { db.delete(id) }
            }
        }
    }

    fun sendListLog(listSendLogPair:List<Pair<Long, CtrlLog>>) {
        val apiService = createRetrofitServiceStroke()
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)

        scope.launch {
//            try {
//                val response = sendUploadStrokeList(apiService, listSendLogPair)
//
//                if (response.isSuccessful) {
//                    Log.d(TAG, "✅ success listSendLogPair=${listSendLogPair.toLog()}")
//                    scope.launch {
//                        mutex.withLock {
//                            db.deleteLogs(listSendLogPair)
//                            Log.d(TAG, "✅ success delete all()")
//                        }
//                    }
//                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
//                } else {
//                    Log.e(TAG, "❌ server error ${response.code()}")
//                    scheduleRetry()
//                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
//                }
//
//            } catch (e: Exception) {
//                Log.e(TAG, "❌ network error : ${e.message}")
//                scheduleRetry()
//                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
//            } finally {
//                isSending = false
//            }
        }
    }

    fun scheduleRetry() {
        val work = OneTimeWorkRequestBuilder<StrokeSendQueueWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "PSSendQueueRetry",
            ExistingWorkPolicy.KEEP,
            work
        )
    }

    private suspend fun sendStrokeInfo(id: Long, log: CtrlLog) {
        val apiService = createRetrofitServiceStroke()
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)

        val strokeInfo = Gson().fromJson(log.value, PathDeltaData::class.java)

        try {
            val response = if (isDeleteStroke(strokeInfo)) {
                sendDeleteStroke(apiService, strokeInfo, log)
            } else {
                sendUploadStroke(apiService, strokeInfo, log)
            }

            if (response.isSuccessful) {
                Log.d(TAG, "✅ success strokeId=${strokeInfo.id}")
                scope.launch { mutex.withLock { db.delete(id) } }
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
            } else {
                Log.e(TAG, "❌ server error ${response.code()}")
                scheduleRetry()
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            scheduleRetry()
            chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
        } finally {
            isSending = false
        }
    }

    private fun isDeleteStroke(storkeInfo: PathDeltaData): Boolean {
        return storkeInfo.points.isEmpty()
    }

    private suspend fun sendUploadStroke(
        apiService: PSApiService,
        strokeInfo: PathDeltaData,
        log: CtrlLog
    ): Response<String> {
        val plant = PelsLoginSessionStore.getLoginResponse()?.plant
        Log.d(TAG, "sendUploadStroke(${plant}_${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq}_${strokeInfo.id})")
        // 1. meta JSON
        val strokeReq = StrokeRequest(
            log.doc.publishId.toInt(),
            log.doc.pageNo,
            strokeInfo.id,
            strokeInfo.color,
            strokeInfo.strokeWidth,
            PelsLoginSessionStore.getLoginResponse()?.userId  ?: "userid",
            log.createTime
        )
        val metaJson = Gson().toJson(strokeReq)

        val metaBody = metaJson
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        // 2. path binary (Short → ByteArray)
        val buffer = ByteBuffer
            .allocate(strokeInfo.points.size * Short.SIZE_BYTES)
            .order(ByteOrder.LITTLE_ENDIAN)

        strokeInfo.points.forEach { buffer.putShort(it) }

        val pathBody = buffer.array()
            .toRequestBody("application/octet-stream".toMediaType())

        val pathPart = MultipartBody.Part.createFormData(
            name = "file",
            filename = "stroke_${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq}_${strokeInfo.id}.bin",
            body = pathBody
        )

        // 3. API 호출
        return apiService.uploadStroke(metaBody, pathPart)
    }

    private suspend fun sendDeleteStroke(
        apiService: PSApiService,
        strokeInfo: PathDeltaData,
        log: CtrlLog
    ): Response<String> {
        val plant = PelsLoginSessionStore.getLoginResponse()?.plant
        Log.d(TAG, "sendDeleteStroke(${plant}_${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq}_${strokeInfo.id})")

        val requestObj = StrokeRequest(
            log.doc.publishId.toInt(),
            log.doc.pageNo,
            strokeInfo.id,
            null,
            null,
            null,
            null,
            PelsLoginSessionStore.getLoginResponse()?.userId  ?: "userid",
            log.createTime ?: nowKorea()
        )

        val json = Gson().toJson(requestObj)

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

        return apiService.deleteStroke(body)
    }

    private suspend fun sendUploadStrokeList(
        apiService: PSApiService,
        listSendLogPair:List<Pair<Long, CtrlLog>>
    ): Response<String> {
        val listMultipartBody:MutableList<MultipartBody.Part> = mutableListOf()
        val listStroke: MutableList<StrokeRequest> = mutableListOf()

        listSendLogPair.forEach { pair->
            val id = pair.first
            val log = pair.second
            val strokeInfo = Gson().fromJson(log.value, PathDeltaData::class.java)

            // 1. meta JSON
            if(strokeInfo.points.isEmpty()){
                for(strokeReq in listStroke){
                    if (strokeReq.TST_UNQ_KY_VAL == log.doc.publishId.toInt()
                        && strokeReq.PAGE_NO == log.doc.pageNo
                        && strokeReq.STROKE_SEQ == strokeInfo.id) {
                        strokeReq.DLTPR_ID = PelsLoginSessionStore.getLoginResponse()?.userId  ?: "userid"
                        strokeReq.DLT_DT = log.createTime
                    }
                }
            }
            else{
                val plant = PelsLoginSessionStore.getLoginResponse()?.plant
                Log.d(TAG, "dbid:${id}, sendUploadStrokeList(${plant}_${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq}_${strokeInfo.id})")

                listStroke.add(StrokeRequest(
                    log.doc.publishId.toInt(),
                    log.doc.pageNo,
                    strokeInfo.id,
                    strokeInfo.color,
                    strokeInfo.strokeWidth,
                    PelsLoginSessionStore.getLoginResponse()?.userId  ?: "userid",
                    log.createTime
                ))

                // 2. path binary (Short → ByteArray)
                val buffer = ByteBuffer
                    .allocate(strokeInfo.points.size * 2)
                    .order(ByteOrder.LITTLE_ENDIAN)

                strokeInfo.points.forEach { buffer.putShort(it) }

                val pathBody = buffer.array()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())

                val pathPart = MultipartBody.Part.createFormData(
                    name = "files",
                    filename = "stroke_${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq}_${strokeInfo.id}.bin",
                    body = pathBody
                )

                listMultipartBody.add(pathPart)
            }
        }

        val metaJson = Gson().toJson(listStroke)

        val metaBody = metaJson
            .toRequestBody("application/json".toMediaType())

        // 3. API 호출
        return apiService.updateStrokeList(metaBody, listMultipartBody)
    }

    fun List<Pair<Long, CtrlLog>>.toLog():String {
        var str = "ides = ["
        this.forEach { pair ->
            str += "${pair.first}, "
        }
        str += "]"
        return str
    }
}

