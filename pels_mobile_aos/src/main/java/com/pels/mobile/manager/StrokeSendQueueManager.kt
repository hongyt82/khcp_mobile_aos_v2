package com.pels.mobile.manager

import android.content.Context
import android.graphics.PointF
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.daon.pdf_frame.data.ATTACHMENT_EVENT_TYPE
import com.daon.pdf_frame.data.AttachmentPPCEventInfo
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.PagePPCEventInfo
import com.daon.pdf_frame.data.PathDeltaData
import com.daon.pdf_frame.data.int16x2ToInt32
import com.daon.pdf_frame.data.nowKorea
import com.google.gson.Gson
import com.pels.mobile.datas.TIME_STAMP_ITEM
import com.pels.mobile.datas.TSI_IMAGE
import com.pels.mobile.datas.TSI_STROKE
import com.pels.mobile.datas.TSI_TYPE
import com.pels.mobile.api.createRetrofitServiceStroke
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.frame.bugreport.PelsPSApiBugReporter
import com.pels.mobile.frame.bugreport.PelsPSApiBugReporter.PsApiOperation
import com.pels.mobile.datas.STROKE_EVENT_LOG
import com.pels.mobile.db.StrockeDBHelper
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

    private var apiService = createRetrofitServiceStroke()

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

        fun resetApiService(){
            instance?.apiService = createRetrofitServiceStroke()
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

        if (log.userNm.isNullOrEmpty()) {
            log.userNm = PelsLoginSessionStore.getLoginResponse()?.userName ?: ""
        }

        if (log.executorNm.isNullOrEmpty()) {
            log.executorNm = DOFileManager.getInstance().getExecutorMainInfo(log.doc.publishId.toLong(), log.doc.pwplId)?.name
        }

        scope.launch {
            val type = classifyType(log)
            if(type < 1 || type >= TSI_TYPE.entries.size) return@launch
            mutex.withLock { db.insert(type, log) }
            Log.d(TAG, "✅enqueue(): type=${type}, logtype=${log.ctrl.type}, id=${log.ctrl.id}, time=${log.createTime}, value=${log.value}")
            processQueue()
            oldCtrLog = log
        }
    }

    fun classifyType(log: CtrlLog): Int {
        when (log.ctrl.type){
            DOControlType.DRAWING.value -> {
                val strokeInfo = Gson().fromJson(log.value, PathDeltaData::class.java)
                if (strokeInfo.points.isEmpty()) return TSI_TYPE.STROKE_DEL.value
                return TSI_TYPE.STROKE_ADD.value
            }
            DOControlType.ADD_PAGE.value -> {
                return TSI_TYPE.PAGE_ADD.value
            }
            DOControlType.REMOVE_PAGE.value -> {
                return TSI_TYPE.PAGE_DEL.value
            }
            DOControlType.ATTACHMENT_CAMERA.value -> {
                val appeInfo = Gson().fromJson(log.value, AttachmentPPCEventInfo::class.java)
                when(appeInfo.eventType){
                    ATTACHMENT_EVENT_TYPE.CHANGE_URL.value -> {
                        return TSI_TYPE.IMAGE_CHANGE_URL.value
                    }
                    ATTACHMENT_EVENT_TYPE.REMOVE.value -> {
                        return TSI_TYPE.IMAGE_DEL.value
                    }
                    ATTACHMENT_EVENT_TYPE.CHANGE_LAYOUT.value -> {
                        return TSI_TYPE.IMAGE_MOVE.value
                    }
                    ATTACHMENT_EVENT_TYPE.ADD.value -> {
                        return TSI_TYPE.IMAGE_ADD.value
                    }
                }
            }
        }

        return 0
    }

    fun processQueue() {
        if (isSending) return

        Log.d(TAG, "")
        Log.d(TAG, "[Stroke]processQueue(): start")

        scope.launch {
            val count = mutex.withLock { db.getLogCount() }
            if (count < 1) return@launch
            else if (count == 1) {
                val strokeEventLog = mutex.withLock { db.getFirstLog() }
                if (strokeEventLog==null) return@launch

                Log.d(TAG, "first item request db: ${strokeEventLog.id}, ${strokeEventLog.type}")

                isSending = true
                Log.d(TAG, "isSending = true")

                try {
                    sendLog(strokeEventLog)
                    delay(10)
                } catch (e: Exception) {
                    Log.d(TAG, "error sendLog: ${strokeEventLog.id}, ${strokeEventLog.type}")
                    PelsPSApiBugReporter.reportException(
                        context,
                        PsApiOperation.PROCESS_QUEUE,
                        e,
                        "mode=singleItem logId=${strokeEventLog.id} type=${strokeEventLog.type}",
                    )
                    e.printStackTrace()
                    isSending = false
                    Log.d(TAG, "isSending = false")
                    scheduleRetry()
                }
            }else {
                isSending = true
                Log.d(TAG, "isSending = true")

                try{
                    val listTypePage = listOf(TSI_TYPE.PAGE_ADD.value, TSI_TYPE.PAGE_DEL.value)
                    val listPage = mutex.withLock {db.getListLimit(listTypePage, 100)}
                    if (listPage.size > 0) {
                        if (listPage.size == 1) sendLog(listPage[0])
                        else if (!listPage.isEmpty()) sendPageListLog(listPage)
                        delay(10)
                        scheduleRetry()
                        return@launch
                    }

                    val listTypeImg = listOf(TSI_TYPE.IMAGE_DEL.value,
                        TSI_TYPE.IMAGE_MOVE.value,
                        TSI_TYPE.IMAGE_ADD.value,
                        TSI_TYPE.IMAGE_CHANGE_URL.value)
                    val listImg = mutex.withLock {db.getListLimit(listTypeImg,100)}
                    if(listImg.size > 0) {
                        if (listImg.size == 1) sendLog(listImg[0])
                        else if (!listImg.isEmpty()) sendImageListLog(listImg)
                        delay(10)
                        scheduleRetry()
                        return@launch
                    }

                    val listTypeStroke = listOf(TSI_TYPE.STROKE_ADD.value, TSI_TYPE.STROKE_DEL.value)
                    val listStroke = mutex.withLock {db.getListLimit(listTypeStroke, 100)}
                    if (listStroke.size == 1) sendLog(listStroke[0])
                    else if(!listStroke.isEmpty())sendStrokeListLog(listStroke)
                    delay(10)

                    scheduleRetry()
                } catch (e: Exception) {
                    Log.d(TAG, "error sendListLog")
                    PelsPSApiBugReporter.reportException(
                        context,
                        PsApiOperation.PROCESS_QUEUE,
                        e,
                        "mode=batch",
                    )
                    e.printStackTrace()
                    isSending = false
                    Log.d(TAG, "isSending = false")
                    scheduleRetry()
                }
            }
        }
    }

    fun sendLog(strokeEventLog:STROKE_EVENT_LOG) {
        val id = strokeEventLog.id
        val type = strokeEventLog.type
        val log = strokeEventLog.ctrlLog
        when(type){
            TSI_TYPE.STROKE_ADD.value,
            TSI_TYPE.STROKE_DEL.value -> {
                scope.launch {
                    sendStrokeInfo(id, type, log)
                }
            }
            TSI_TYPE.PAGE_ADD.value,
            TSI_TYPE.PAGE_DEL.value -> {
                scope.launch {
                    sendPageInfo(id, type, log)
                }
            }
            TSI_TYPE.IMAGE_ADD.value,
            TSI_TYPE.IMAGE_DEL.value,
            TSI_TYPE.IMAGE_MOVE.value,
            TSI_TYPE.IMAGE_CHANGE_URL.value -> {
                scope.launch {
                    sendImageInfo(id, type, log)
                }
            }
            else -> {
                scope.launch {
                    mutex.withLock { db.delete(id) }
                }
            }
        }
    }

    /********************************************************************************************
     * Stroke EVENT
     ****************************************************/
    fun sendStrokeListLog(listSendLogPair:List<STROKE_EVENT_LOG>) {
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)

        scope.launch {
            try {
                val response = _sendUploadStrokeList(listSendLogPair)

                if (response.isSuccessful) {
                    Log.d(TAG, "✅ success listSendLogPair=${listSendLogPair.toLog()}")
                    scope.launch {
                        mutex.withLock {
                            db.deleteLogs(listSendLogPair)
                            Log.d(TAG, "✅ success delete all()")
                        }
                    }
                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
                } else {
                    val raw = response.errorBody()?.string()
                    Log.e(TAG, "❌ server error ${response.code()} $raw")
                    PelsPSApiBugReporter.reportHttpFailure(
                        context,
                        PsApiOperation.UPDATE_STROKE_LIST,
                        response.code(),
                        raw,
                        extra = listSendLogPair.toLog(),
                    )
                    scheduleRetry()
                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
                }

            } catch (e: Exception) {
                Log.e(TAG, "❌ network error : ${e.message}")
                PelsPSApiBugReporter.reportException(
                    context,
                    PsApiOperation.UPDATE_STROKE_LIST,
                    e,
                    extra = listSendLogPair.toLog(),
                )
                scheduleRetry()
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
            } finally {
                isSending = false
            }
        }
    }

    private suspend fun sendStrokeInfo(id: Long, type: Int, log: CtrlLog) {
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)

        val strokeInfo = Gson().fromJson(log.value, PathDeltaData::class.java)
        val strokeOp =
            if (type == TSI_TYPE.STROKE_DEL.value) PsApiOperation.DELETE_STROKE else PsApiOperation.UPLOAD_STROKE

        try {
            val response = if (type==TSI_TYPE.STROKE_DEL.value) {
                _sendDeleteStroke(strokeInfo, log)
            } else {
                _sendUploadStroke(strokeInfo, log)
            }

            if (response.isSuccessful) {
                Log.d(TAG, "✅ success strokeId=${strokeInfo.id}")
                scope.launch { mutex.withLock { db.delete(id) } }
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
            } else {
                val raw = response.errorBody()?.string()
                Log.e(TAG, "❌ server error ${response.code()} $raw")
                PelsPSApiBugReporter.reportHttpFailure(
                    context,
                    strokeOp,
                    response.code(),
                    raw,
                    extra = "logId=$id strokeId=${strokeInfo.id} publishId=${log.doc.publishId}",
                )
                scheduleRetry()
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            PelsPSApiBugReporter.reportException(
                context,
                strokeOp,
                e,
                extra = "logId=$id strokeId=${strokeInfo.id} publishId=${log.doc.publishId}",
            )
            scheduleRetry()
            chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
        } finally {
            isSending = false
        }
    }
    private suspend fun _sendUploadStroke(
        strokeInfo: PathDeltaData,
        log: CtrlLog
    ): Response<String> {
        Log.d(TAG, "sendUploadStroke(${makeStrokeBinFileName(log, strokeInfo.id)})")
        val strokeFirstPoint = deltaToPoinf(strokeInfo.points)
        // 1. meta JSON
        val strokeReq = TIME_STAMP_ITEM(
            EVENT_TYP_SQNO = TSI_TYPE.STROKE_ADD.value,
            PWPL_ID = log.doc.pwplId,
            CHCK_SNO = log.doc.publishId.toLong() ?: 0,
            PAGE_CNT = log.doc.pageNo,
            INSRTN_PAGE_CNT = if(log.doc.addPageSeq<0) 0 else log.doc.addPageSeq,
            USER_ID = log.userId,
            USER_FNM = log.userNm?:"",
            CHKPR_BLNG_JBPS_NM = log.executorNm,
            EVENT_CRTE_DT = log.createTime ?: nowKorea(),
            PDF_PAGE_CNT = if(log.doc.pdfPageNo<0) 0 else log.doc.pdfPageNo,
            STRK_SEQ = strokeInfo.id.toInt() ?: 0,
            STROKE = TSI_STROKE(
                X_CRDNT = strokeFirstPoint.x,
                Y_CRDNT = strokeFirstPoint.y,
                LINE_SNO = strokeInfo.color,
                LINE_ETT = strokeInfo.strokeWidth
            )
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
            filename = makeStrokeBinFileName(log, strokeInfo.id),
            body = pathBody
        )

        // 3. API 호출
        return apiService.uploadStroke(metaBody, pathPart).execute()
    }

    private suspend fun _sendDeleteStroke(
        strokeInfo: PathDeltaData,
        log: CtrlLog
    ): Response<String> {
        Log.d(TAG, "sendDeleteStroke(${makeStrokeBinFileName(log, strokeInfo.id)})")

        val strokeReq = TIME_STAMP_ITEM(
            EVENT_TYP_SQNO = TSI_TYPE.STROKE_DEL.value,
            PWPL_ID = log.doc.pwplId,
            CHCK_SNO = log.doc.publishId.toLong() ?: 0,
            PAGE_CNT = log.doc.pageNo,
            INSRTN_PAGE_CNT = if(log.doc.addPageSeq<0) 0 else log.doc.addPageSeq,
            USER_ID = log.userId,
            USER_FNM = log.userNm?:"",
            CHKPR_BLNG_JBPS_NM = log.executorNm,
            EVENT_CRTE_DT = log.createTime ?: nowKorea(),
            PDF_PAGE_CNT = if(log.doc.pdfPageNo<0) 0 else log.doc.pdfPageNo,
            STRK_SEQ = strokeInfo.id.toInt() ?: 0
        )

        val json = Gson().toJson(strokeReq)
        Log.d(TAG, "sendJson=${json}")

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

        return apiService.deleteStroke(body).execute()
    }

    private suspend fun _sendUploadStrokeList(
        listSendLogPair:List<STROKE_EVENT_LOG>
    ): Response<String> {
        val listMultipartBody:MutableList<MultipartBody.Part> = mutableListOf()
        val listStroke: MutableList<TIME_STAMP_ITEM> = mutableListOf()

        listSendLogPair.forEach { eventLog->
            val id = eventLog.id
            val type = eventLog.type
            val log = eventLog.ctrlLog
            val strokeInfo = Gson().fromJson(log.value, PathDeltaData::class.java)

            // 1. meta JSON
            when(type) {
                TSI_TYPE.STROKE_DEL.value -> {
                    Log.d(
                        TAG,
                        "dbid:${id}, [del] sendUploadStrokeList(${
                            makeStrokeBinFileName(
                                log,
                                strokeInfo.id
                            )
                        })"
                    )

                    val strokeReq = TIME_STAMP_ITEM(
                        EVENT_TYP_SQNO = TSI_TYPE.STROKE_DEL.value,
                        PWPL_ID = log.doc.pwplId,
                        CHCK_SNO = log.doc.publishId.toLong() ?: 0,
                        PAGE_CNT = log.doc.pageNo,
                        INSRTN_PAGE_CNT = if(log.doc.addPageSeq<0) 0 else log.doc.addPageSeq,
                        USER_ID = log.userId,
                        USER_FNM = log.userNm?:"",
                        CHKPR_BLNG_JBPS_NM = log.executorNm,
                        EVENT_CRTE_DT = log.createTime ?: nowKorea(),
                        PDF_PAGE_CNT = if(log.doc.pdfPageNo<0) 0 else log.doc.pdfPageNo,
                        STRK_SEQ = strokeInfo.id.toInt() ?: 0
                    )
                    listStroke.add(strokeReq)
                }

                TSI_TYPE.STROKE_ADD.value -> {
                    Log.d(
                        TAG,
                        "dbid:${id}, [add]sendUploadStrokeList(${makeStrokeBinFileName(log, strokeInfo.id)})"
                    )

                    val strokeFirstPoint = deltaToPoinf(strokeInfo.points)
                    // 1. meta JSON
                    val strokeReq = TIME_STAMP_ITEM(
                        EVENT_TYP_SQNO = TSI_TYPE.STROKE_ADD.value,
                        PWPL_ID = log.doc.pwplId,
                        CHCK_SNO = log.doc.publishId.toLong() ?: 0,
                        PAGE_CNT = log.doc.pageNo,
                        INSRTN_PAGE_CNT = if(log.doc.addPageSeq<0) 0 else log.doc.addPageSeq,
                        USER_ID = log.userId,
                        USER_FNM = log.userNm?:"",
                        CHKPR_BLNG_JBPS_NM = log.executorNm,
                        EVENT_CRTE_DT = log.createTime ?: nowKorea(),
                        PDF_PAGE_CNT = if(log.doc.pdfPageNo<0) 0 else log.doc.pdfPageNo,
                        STRK_SEQ = strokeInfo.id.toInt() ?: 0,
                        STROKE = TSI_STROKE(
                            X_CRDNT = strokeFirstPoint.x,
                            Y_CRDNT = strokeFirstPoint.y,
                            LINE_SNO = strokeInfo.color,
                            LINE_ETT = strokeInfo.strokeWidth
                        )
                    )
                    listStroke.add(strokeReq)

                    // 2. path binary (Short → ByteArray)
                    val buffer = ByteBuffer
                        .allocate(strokeInfo.points.size * 2)
                        .order(ByteOrder.LITTLE_ENDIAN)

                    strokeInfo.points.forEach { buffer.putShort(it) }

                    val pathBody = buffer.array()
                        .toRequestBody("application/json; charset=utf-8".toMediaType())

                    val pathPart = MultipartBody.Part.createFormData(
                        name = "files",
                        filename = makeStrokeBinFileName(log, strokeInfo.id),
                        body = pathBody
                    )

                    listMultipartBody.add(pathPart)
                }
            }
        }

        val metaJson = Gson().toJson(listStroke)

        val metaBody = metaJson
            .toRequestBody("application/json".toMediaType())

        // 3. API 호출
        return apiService.updateStrokeList(metaBody, listMultipartBody).execute()
    }

    /*************************************************
     * PAGE EVENT
     **************************************************/
    fun sendPageListLog(listSendLogPair:List<STROKE_EVENT_LOG>) {
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)

        scope.launch {
            try {
                val response = _sendUploadPageList(listSendLogPair)

                if (response.isSuccessful) {
                    Log.d(TAG, "✅ success listSendLogPair ${listSendLogPair.toLog()}")
                    scope.launch {
                        mutex.withLock {
                            db.deleteLogs(listSendLogPair)
                            Log.d(TAG, "✅ success delete all()")
                        }
                    }
                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
                } else {
                    val raw = response.errorBody()?.string()
                    Log.e(TAG, "❌ server error ${response.code()} $raw")
                    PelsPSApiBugReporter.reportHttpFailure(
                        context,
                        PsApiOperation.UPDATE_PAGE_LIST,
                        response.code(),
                        raw,
                        extra = listSendLogPair.toLog(),
                    )
                    scheduleRetry()
                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
                }

            } catch (e: Exception) {
                Log.e(TAG, "❌ network error : ${e.message}")
                PelsPSApiBugReporter.reportException(
                    context,
                    PsApiOperation.UPDATE_PAGE_LIST,
                    e,
                    extra = listSendLogPair.toLog(),
                )
                scheduleRetry()
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
            } finally {
                isSending = false
            }
        }
    }

    private suspend fun sendPageInfo(id: Long, type: Int, log: CtrlLog) {
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)
        val pageOp =
            if (type == TSI_TYPE.PAGE_DEL.value) PsApiOperation.DELETE_PAGE else PsApiOperation.UPDATE_PAGE

        try {
            val response = if (type==TSI_TYPE.PAGE_DEL.value) {
                _sendRemovePage(log)
            } else {
                _sendAddPage(log)
            }

            if (response.isSuccessful) {
                Log.d(TAG, "✅ success Id=${id}")
                scope.launch { mutex.withLock { db.delete(id) } }
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
            } else {
                val raw = response.errorBody()?.string()
                Log.e(TAG, "❌ server error ${response.code()} $raw")
                PelsPSApiBugReporter.reportHttpFailure(
                    context,
                    pageOp,
                    response.code(),
                    raw,
                    extra = "logId=$id publishId=${log.doc.publishId} pageNo=${log.doc.pageNo}",
                )
                scheduleRetry()
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            PelsPSApiBugReporter.reportException(
                context,
                pageOp,
                e,
                extra = "logId=$id publishId=${log.doc.publishId} pageNo=${log.doc.pageNo}",
            )
            scheduleRetry()
            chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
        } finally {
            isSending = false
        }
    }

    private suspend fun _sendAddPage(
        log: CtrlLog
    ): Response<String> {
        Log.d(TAG, "sendAddPage(${log.doc.pwplId}_${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq})")

        val pageInfo = Gson().fromJson(log.value, PagePPCEventInfo::class.java)

        val strokeReq = TIME_STAMP_ITEM(
            EVENT_TYP_SQNO = TSI_TYPE.PAGE_ADD.value,
            PWPL_ID = log.doc.pwplId,
            CHCK_SNO = log.doc.publishId.toLong() ?: 0,
            PAGE_CNT = pageInfo.PAGE_NO,
            INSRTN_PAGE_CNT = if(pageInfo.PAGE_ADD_SEQ<0) 0 else pageInfo.PAGE_ADD_SEQ,
            PDF_PAGE_CNT = if(pageInfo.PDF_PAGE_NO<0) 0 else pageInfo.PDF_PAGE_NO,
            USER_ID = log.userId,
            USER_FNM = log.userNm?:"",
            CHKPR_BLNG_JBPS_NM = log.executorNm,
            EVENT_CRTE_DT = log.createTime ?: nowKorea()
        )
        val json = Gson().toJson(strokeReq)
        Log.d(TAG, "sendJson=${json}")

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

        return apiService.updatePage(body).execute()
    }

    private suspend fun _sendRemovePage(
        log: CtrlLog
    ): Response<String> {
        Log.d(TAG, "sendRemovePage(${log.doc.pwplId}_${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq})")

        val pageInfo = Gson().fromJson(log.value, PagePPCEventInfo::class.java)

        val strokeReq = TIME_STAMP_ITEM(
            EVENT_TYP_SQNO = TSI_TYPE.PAGE_DEL.value,
            PWPL_ID = log.doc.pwplId,
            CHCK_SNO = log.doc.publishId.toLong() ?: 0,
            PAGE_CNT = pageInfo.PAGE_NO,
            INSRTN_PAGE_CNT = if(pageInfo.PAGE_ADD_SEQ<0) 0 else pageInfo.PAGE_ADD_SEQ,
            PDF_PAGE_CNT = if(pageInfo.PDF_PAGE_NO<0) 0 else pageInfo.PDF_PAGE_NO,
            USER_ID = log.userId,
            USER_FNM = log.userNm?:"",
            CHKPR_BLNG_JBPS_NM = log.executorNm,
            EVENT_CRTE_DT = log.createTime ?: nowKorea()
        )
        val json = Gson().toJson(strokeReq)
        Log.d(TAG, "sendJson=${json}")

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

        return apiService.deletePage(body).execute()
    }

    private suspend fun _sendUploadPageList(
        listSendLogPair:List<STROKE_EVENT_LOG>
    ): Response<String> {
        Log.d(TAG, "sendUploadPageList(size:${listSendLogPair.size})")
        val listStroke: MutableList<TIME_STAMP_ITEM> = mutableListOf()

        listSendLogPair.forEach { eventLog->
            val id = eventLog.id
            val type = eventLog.type
            val log = eventLog.ctrlLog
            val pageInfo = Gson().fromJson(log.value, PagePPCEventInfo::class.java)
            val strokeReq = TIME_STAMP_ITEM(
                EVENT_TYP_SQNO = type,
                PWPL_ID = log.doc.pwplId,
                CHCK_SNO = log.doc.publishId.toLong() ?: 0,
                PAGE_CNT = pageInfo.PAGE_NO,
                INSRTN_PAGE_CNT = if(pageInfo.PAGE_ADD_SEQ<0) 0 else pageInfo.PAGE_ADD_SEQ,
                PDF_PAGE_CNT = if(pageInfo.PDF_PAGE_NO<0) 0 else pageInfo.PDF_PAGE_NO,
                USER_ID = log.userId,
                USER_FNM = log.userNm?:"",
                CHKPR_BLNG_JBPS_NM = log.executorNm,
                EVENT_CRTE_DT = log.createTime ?: nowKorea()
            )
            listStroke.add(strokeReq)
        }

        val json = Gson().toJson(listStroke)
        Log.d(TAG, "sendJson=${json}")

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

        return apiService.updatePageList(body).execute()
    }

    /********************************************************************************************
     * Atatchment_camera EVENT
     ****************************************************/
    fun sendImageListLog(listSendLogPair:List<STROKE_EVENT_LOG>) {
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)

        scope.launch {
            try {
                val response = _sendUploadImageList(listSendLogPair)

                if (response.isSuccessful) {
                    Log.d(TAG, "✅ success listSendLogPair=${listSendLogPair.toLog()}")
                    scope.launch {
                        mutex.withLock {
                            db.deleteLogs(listSendLogPair)
                            Log.d(TAG, "✅ success delete all()")
                        }
                    }
                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
                } else {
                    val raw = response.errorBody()?.string()
                    Log.e(TAG, "❌ server error ${response.code()} $raw")
                    PelsPSApiBugReporter.reportHttpFailure(
                        context,
                        PsApiOperation.UPDATE_PICTURE_LIST,
                        response.code(),
                        raw,
                        extra = listSendLogPair.toLog(),
                    )
                    scheduleRetry()
                    chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
                }

            } catch (e: Exception) {
                Log.e(TAG, "❌ network error : ${e.message}")
                PelsPSApiBugReporter.reportException(
                    context,
                    PsApiOperation.UPDATE_PICTURE_LIST,
                    e,
                    extra = listSendLogPair.toLog(),
                )
                scheduleRetry()
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
            } finally {
                isSending = false
            }
        }
    }

    private suspend fun sendImageInfo(id: Long, type: Int, log: CtrlLog) {
        chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.sending)
        val imageOp =
            if (type == TSI_TYPE.IMAGE_DEL.value) PsApiOperation.DELETE_PICTURE else PsApiOperation.UPDATE_PICTURE

        try {
            val response = if (type==TSI_TYPE.IMAGE_DEL.value) {
                _sendRemoveImage(log)
            } else {
                _sendAddImage(type, log)
            }

            if (response.isSuccessful) {
                Log.d(TAG, "✅ success Id=${id}")
                scope.launch { mutex.withLock { db.delete(id) } }
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.done)
            } else {
                val raw = response.errorBody()?.string()
                Log.e(TAG, "❌ server error ${response.code()} $raw")
                PelsPSApiBugReporter.reportHttpFailure(
                    context,
                    imageOp,
                    response.code(),
                    raw,
                    extra = "logId=$id eventType=$type publishId=${log.doc.publishId}",
                )
                scheduleRetry()
                chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ network error  ${e.message}")
            PelsPSApiBugReporter.reportException(
                context,
                imageOp,
                e,
                extra = "logId=$id eventType=$type publishId=${log.doc.publishId}",
            )
            scheduleRetry()
            chageSendQueueStatus.postValue(SEND_QUEUE_STATUS.error)
        } finally {
            isSending = false
        }
    }

    private suspend fun _sendAddImage(
        type: Int,
        log: CtrlLog
    ): Response<String> {
        Log.d(TAG, "sendAddImage(type=${type},plant=${log.doc.pwplId}, ${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq})")

        val appceInfo = Gson().fromJson(log.value, AttachmentPPCEventInfo::class.java)
        val attachment = appceInfo.attachment

        val strokeReq = TIME_STAMP_ITEM(
            EVENT_TYP_SQNO = type,
            PWPL_ID = log.doc.pwplId,
            CHCK_SNO = log.doc.publishId.toLong() ?: 0,
            PAGE_CNT = log.doc.pageNo,
            INSRTN_PAGE_CNT = if(log.doc.addPageSeq<0) 0 else log.doc.addPageSeq,
            USER_ID = log.userId,
            USER_FNM = log.userNm?:"",
            CHKPR_BLNG_JBPS_NM = log.executorNm,
            EVENT_CRTE_DT = log.createTime ?: nowKorea(),
            PDF_PAGE_CNT = if(log.doc.pdfPageNo<0) 0 else log.doc.pdfPageNo,
            IMG_ID = attachment.id,
            IMAGE = TSI_IMAGE(
                X_CRDNT = attachment.x,
                Y_CRDNT = attachment.y,
                WDTH_NUMV = attachment.width,
                HDTH_NUMV = attachment.height,
                URL_INFO = if(type==TSI_TYPE.IMAGE_CHANGE_URL.value) attachment.url else null
            )
        )
        val json = Gson().toJson(strokeReq)
        Log.d(TAG, "sendJson=${json}")

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

        return apiService.updatePicture(body).execute()
    }

    private suspend fun _sendRemoveImage(
        log: CtrlLog
    ): Response<String> {
        Log.d(TAG, "sendRemoveImage(${log.doc.pwplId}_${log.doc.publishId}_${log.doc.pageNo}_${log.doc.addPageSeq})")

        val appceInfo = Gson().fromJson(log.value, AttachmentPPCEventInfo::class.java)
        val attachment = appceInfo.attachment

        val strokeReq = TIME_STAMP_ITEM(
            EVENT_TYP_SQNO = TSI_TYPE.IMAGE_DEL.value,
            PWPL_ID = log.doc.pwplId,
            CHCK_SNO = log.doc.publishId.toLong() ?: 0,
            PAGE_CNT = log.doc.pageNo,
            INSRTN_PAGE_CNT = if(log.doc.addPageSeq<0) 0 else log.doc.addPageSeq,
            USER_ID = log.userId,
            USER_FNM = log.userNm?:"",
            CHKPR_BLNG_JBPS_NM = log.executorNm,
            EVENT_CRTE_DT = log.createTime ?: nowKorea(),
            PDF_PAGE_CNT = if(log.doc.pdfPageNo<0) 0 else log.doc.pdfPageNo,
            IMG_ID = attachment.id
        )
        val json = Gson().toJson(strokeReq)
        Log.d(TAG, "sendJson=${json}")

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

        return apiService.deletePicture(body).execute()
    }

    private suspend fun _sendUploadImageList(
        listSendLogPair:List<STROKE_EVENT_LOG>
    ): Response<String> {
        Log.d(TAG, "sendUploadImageList(size:${listSendLogPair.size})")
        val listStroke: MutableList<TIME_STAMP_ITEM> = mutableListOf()

        listSendLogPair.forEach { eventLog->
            val id = eventLog.id
            val type = eventLog.type
            val log = eventLog.ctrlLog
            val appceInfo = Gson().fromJson(log.value, AttachmentPPCEventInfo::class.java)
            val attachment = appceInfo.attachment

            if (type == TSI_TYPE.IMAGE_DEL.value) {
                val strokeReq = TIME_STAMP_ITEM(
                    EVENT_TYP_SQNO = TSI_TYPE.IMAGE_DEL.value,
                    PWPL_ID = log.doc.pwplId,
                    CHCK_SNO = log.doc.publishId.toLong() ?: 0,
                    PAGE_CNT = log.doc.pageNo,
                    INSRTN_PAGE_CNT = if(log.doc.addPageSeq<0) 0 else log.doc.addPageSeq,
                    USER_ID = log.userId,
                    USER_FNM = log.userNm?:"",
                    CHKPR_BLNG_JBPS_NM = log.executorNm,
                    EVENT_CRTE_DT = log.createTime ?: nowKorea(),
                    PDF_PAGE_CNT = if(log.doc.pdfPageNo<0) 0 else log.doc.pdfPageNo,
                    IMG_ID = attachment.id
                )
                listStroke.add(strokeReq)
                Log.d(TAG, "[imgItem] EVENT_TYP_SQNO=${strokeReq.EVENT_TYP_SQNO}, pageCnt=${strokeReq.PAGE_CNT}, time=${strokeReq.EVENT_CRTE_DT} ")

            }else{
                val strokeReq = TIME_STAMP_ITEM(
                    EVENT_TYP_SQNO = type,
                    PWPL_ID = log.doc.pwplId,
                    CHCK_SNO = log.doc.publishId.toLong() ?: 0,
                    PAGE_CNT = log.doc.pageNo,
                    INSRTN_PAGE_CNT = if(log.doc.addPageSeq<0) 0 else log.doc.addPageSeq,
                    USER_ID = log.userId,
                    USER_FNM = log.userNm?:"",
                    CHKPR_BLNG_JBPS_NM = log.executorNm,
                    EVENT_CRTE_DT = log.createTime ?: nowKorea(),
                    PDF_PAGE_CNT = if(log.doc.pdfPageNo<0) 0 else log.doc.pdfPageNo,
                    IMG_ID = attachment.id,
                    IMAGE = TSI_IMAGE(
                        X_CRDNT = attachment.x,
                        Y_CRDNT = attachment.y,
                        WDTH_NUMV = attachment.width,
                        HDTH_NUMV = attachment.height,
                        URL_INFO = if(type==TSI_TYPE.IMAGE_CHANGE_URL.value) attachment.url else null
                    )
                )
                listStroke.add(strokeReq)
            }

        }

        val json = Gson().toJson(listStroke)
        Log.d(TAG, "sendJson=${json}")

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())

        return apiService.updatePictureList(body).execute()
    }

    fun scheduleRetry() {
        val work = OneTimeWorkRequestBuilder<StrokeSendQueueWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 60, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "PSSendQueueRetry",
            ExistingWorkPolicy.KEEP,
            work
        )
    }

    fun List<STROKE_EVENT_LOG>.toLog():String{
        var str = "ides = ["
        this.forEach { sel ->
            str += "{id=${sel.id}, type=${sel.type}}, "
        }
        str += "]"
        return str
    }

    private fun deltaToPoinf(points:List<Short>): PointF {
        if (points.size < 4) return PointF(0f, 0f)

        var idx = 0
        var x = int16x2ToInt32(points[idx], points[idx + 1]); idx += 2
        var y = int16x2ToInt32(points[idx], points[idx + 1]); idx += 2

        return PointF(x / 100f, y / 100f)
    }

    fun makeStrokeBinFileName(log: CtrlLog, strokeId:UInt): String{
        val chckSno = log.doc.publishId.toLong() ?: 0
        val pageNo = if(log.doc.pageNo < 0) 0 else log.doc.pageNo
        val addPageSeq = if(log.doc.addPageSeq < 0) 0 else log.doc.addPageSeq
        val pdfPageNo = if(log.doc.pdfPageNo < 0) 0 else log.doc.pdfPageNo
        return "stroke_${log.doc.pwplId}_${chckSno}_${pageNo}_${addPageSeq}_${pdfPageNo}_${strokeId}.bin"
    }
}

