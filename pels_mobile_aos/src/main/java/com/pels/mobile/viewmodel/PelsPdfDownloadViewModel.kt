package com.pels.mobile.viewmodel

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daon.pdf_frame.data.ConstraintsForTemplate
import com.daon.pdf_frame.data.Document
import com.daon.pdf_frame.data.OverlayInfo
import com.daon.pdf_frame.data.nowKorea
import com.google.gson.Gson
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamDetailMRequest
import com.pels.mobile.api.data.dto.response.PelsExamDetailMResponse
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.ExamItem
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.manager.helper.PelsDownloadPolicy
import com.pels.mobile.manager.helper.PelsNetworkDownloadHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File

class PelsPdfDownloadViewModel : ViewModel() {

    /** IO 스레드 [postValue] 병합 없이 메인에서 순차 반영하기 위한 핸들러 */
    private val mainHandler = Handler(Looper.getMainLooper())

    var overlayInfo: OverlayInfo? = null
    var constraintsInfo: ConstraintsForTemplate? = null
    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage
    private val _downloadedPdfFile = MutableLiveData<DownloadedDocumentInfo?>()
    val downloadedPdfFile: LiveData<DownloadedDocumentInfo?> = _downloadedPdfFile

    val downloadProgress = MutableLiveData<Int?>(null)   // 0 ~ 100

    val downloadCompletedText = MutableLiveData<String>()

    val isDownloading = MutableLiveData(false)

    /** 배치 중간 실패 등으로 세션이 중단되었을 때 true (다이얼로그 즉시 종료용) 혹은 VPN 으로 인한 급차단 disconnect 돌발 상황 */
    private val downloadAborted = MutableLiveData(false)

    var application: Application? = null

    fun resetDownloadedPdfFile() {
        _downloadedPdfFile.postValue(null)
    }

    fun prepareDownloadSession() {
        downloadAborted.value = false
    }

    /** 에러로 다운로드 세션 종료. [consumeDownloadAborted]로 Fragment에서 소비한다. */
    private fun abortDownloadSession() {
        downloadAborted.postValue(true)
        isDownloading.postValue(false)
    }

    fun consumeDownloadAborted(): Boolean {
        val aborted = downloadAborted.value == true
        if (aborted) {
            downloadAborted.value = false
        }
        return aborted
    }

    fun getItemInfo(CHCK_SNO: Long?, PWPL_ID: String?) {
        viewModelScope.launch {
            try {
                val response = PelsApiClient.pelsApi()
                    .examDetailM(PelsExamDetailMRequest(CHCK_SNO ?: 0, PWPL_ID ?: ""))
                if (!response.isSuccess) {
                    _errorMessage.value = "데이터를 불러오는데 실패했습니다."
                    abortDownloadSession()
                    return@launch
                }

                val examDetail: PelsExamDetailMResponse? = response.getOrNull()

                overlayInfo = Gson().fromJson(examDetail?.frmOverJson, OverlayInfo::class.java)
                constraintsInfo =
                    null//Gson().fromJson(examDetail?.FRM_CONS_JSON, ConstraintsForTemplate::class.java)
                val pdfPath = examDetail?.pdfPath

                if (CHCK_SNO == null) {
                    throw IllegalStateException("CHCK_SNO is null")
                } else {
                    val docSession =
                        DOFileManager.getInstance().createSession(CHCK_SNO, PWPL_ID ?: "")
                    if (overlayInfo != null) {
                        saveFileOverly(
                            docSession.overlayFile,
                            examDetail?.frmOverJson!!,
                            CHCK_SNO,
                            PWPL_ID
                        )
                    } else docSession.overlayFile.delete()
//                    if (constraintsInfo!=null) saveFileConstraints(docSession.constraintsFile, jsonResponse.FRM_CONS_JSON)
//                    else docSession.constraintsFile.delete()

                    val item = ExamItem(
                        PRCDOC_NO = examDetail?.prcDocNo,
                        PRCDOC_NM = examDetail?.prcDocNm,
                        PRCDOC_RVSN_NO = examDetail?.prcDocRvsnNo,
                        PRCDOC_SNO = examDetail?.prcdocSno,
                        PRT_NO = examDetail?.prtNo,
                        DOC_TYP_CD = examDetail?.docTypCd,
                        CHCK_TITL = examDetail?.chckTitl,
                        CHCK_DT = examDetail?.chckDt,
                        CHCK_SNO = CHCK_SNO,
                        PRSTS_CFY_NM = examDetail?.prstsCfyNm,
                        PRSTS_CFY = examDetail?.prstsCfy,
                        FM_CHCK_STRT_DT = examDetail?.fmChckStrtDt,
                        FM_CHCK_END_DT = examDetail?.fmChckEndDt,
                        CHCK_STRT_DT = examDetail?.chckStartDt,
                        CHKPR_ID = examDetail?.chkprId,
                        CHKPR_FNM = examDetail?.chkprFnm,
                        OWNER_ID = examDetail?.ownerId,
                        PWPL_ID = PWPL_ID,
                        FM_RG_DT = examDetail?.fmRgDt,
                        FRM_NM = examDetail?.frmNm
                    )

                    item.OWNER_ID = PelsLoginSessionStore.getLoginResponse()?.userId

                    val downloadedDocInfo = DownloadedDocumentInfo(
                        item,
                        docSession
                    )

                    val newPdfPath = pdfPath ?: ""//convertUrl(pdfPath?:"")
                    downloadPdf(newPdfPath, downloadedDocInfo)
                }
            } catch (e: Exception) {
                _errorMessage.value = "데이터를 불러오는데 실패했습니다.\n${e.message}"
                abortDownloadSession()
            }
        }
    }

    // ======================
    // Overly.xml, Constraints.xml 저장하기
    // ======================
    fun saveFileOverly(overlayfile: File, overlayStr: String, CHCK_SNO: Long?, PWPL_ID: String?) {
        val reOverlayStr = setInsertDocBasicInfo(overlayStr, CHCK_SNO, PWPL_ID)

        viewModelScope.launch {
            overlayfile.writeText(reOverlayStr)
        }
    }

    fun saveFileConstraints(constraintsfile: File, constraintsStr: String) {
        viewModelScope.launch {
            constraintsfile.writeText(constraintsStr)
        }
    }

    fun setInsertDocBasicInfo(overlayStr: String, CHCK_SNO: Long?, PWPL_ID: String?): String {
        val overlayInfo = Gson().fromJson(overlayStr, OverlayInfo::class.java)

        if (overlayInfo.createDate == null) overlayInfo.createDate = nowKorea()
        if (overlayInfo.doc == null) {
            overlayInfo.doc = Document(
                "",
                publishId = CHCK_SNO.toString(),
                name = "",
                doc_type = ""
            )
        }
        if (overlayInfo.pwplId.isNullOrEmpty()) {
            overlayInfo.pwplId = PWPL_ID
        }

        return Gson().toJson(overlayInfo)
    }


    // ======================
    // PDF 다운로드
    // ======================
    fun downloadPdf(inpdfuri: String, downDocInfo: DownloadedDocumentInfo) {
        viewModelScope.launch {
            downloadProgress.value = 0

            val chckSno = downDocInfo.docInfo.CHCK_SNO
            PelsAppLog.d(
                PelsLogTags.DOC_DOWNLOAD,
                "downloadPdf start chckSno=$chckSno url=$inpdfuri dest=${downDocInfo.docSession.pdfFile.name}"
            )

            val file = downDocInfo.docSession.pdfFile

            var pdfuri = inpdfuri

            try {
                // .part(임시파일)가 남아있으면 완료 파일로 인지하지 않고 재다운로드한다.
                // (이전 실패/강제종료/중단 시 부분 파일이 남는 케이스 안전 대응)
                val partFile =
                    File(file.parentFile ?: file.absoluteFile.parentFile, "${file.name}.part")
                if (file.exists() && file.length() > 0 && !partFile.exists()) {
                    PelsAppLog.d(
                        PelsLogTags.DOC_DOWNLOAD,
                        "downloadPdf skip_network chckSno=$chckSno cachedSize=${file.length()}"
                    )
                    downloadProgress.value = 100
                    _downloadedPdfFile.postValue(downDocInfo)
                    return@launch
                }

                var lastLoggedProgress = -1
                var loggedNoContentLength = false

                withContext(Dispatchers.IO) {
                    // 네트워크 지연/오류(전체 타임아웃, 부분파일 정리 등) 처리를 공용 헬퍼로 분리한다.
                    PelsNetworkDownloadHelper.downloadToFileFromResult(
                        destFile = file,
                        policy = PelsDownloadPolicy(
                            overallTimeoutMs = 300_000L,
                            deletePartialOnFailure = true,
                            useTempFile = true,
                            bufferSizeBytes = 8 * 1024
                        ),
                        fetch = { PelsApiClient.pelsApi().downloadFile(fileUrl = pdfuri) },
                        onProgress = { p ->
                            if (p.totalBytes <= 0) {
                                if (!loggedNoContentLength) {
                                    loggedNoContentLength = true
                                    PelsAppLog.w(
                                        PelsLogTags.DOC_DOWNLOAD,
                                        "downloadPdf onProgress skip_percent chckSno=$chckSno " +
                                                "downloaded=${p.downloadedBytes} totalBytes=${p.totalBytes} " +
                                                "[Content-Length 없음 → downloadProgress 미갱신]"
                                    )
                                }
                            } else {
                                val progress = ((p.downloadedBytes * 100) / p.totalBytes)
                                    .toInt()
                                    .coerceIn(0, 100)
                                // postValue는 메인 처리 전 여러 값이 합쳐져 UI가 10% - 40% 처럼 점프할 수 있는 부분을 최대한 막고자
                                // ui handler 처리
                                mainHandler.post {
                                    downloadProgress.value = progress
                                }
                                if (progress != lastLoggedProgress) {
                                    lastLoggedProgress = progress
                                    PelsAppLog.d(
                                        PelsLogTags.DOC_DOWNLOAD,
                                        "downloadPdf onProgress chckSno=$chckSno " +
                                                "progress=$progress% downloaded=${p.downloadedBytes}/${p.totalBytes} " +
                                                "contentLength=${p.totalBytes}"
                                    )
                                }
                            }
                        },
                        bugReportContext = application,
                        sourceUrl = pdfuri,
                    )
                }

                PelsAppLog.d(
                    PelsLogTags.DOC_DOWNLOAD,
                    "downloadPdf success chckSno=$chckSno destSize=${file.length()}"
                )
                downloadProgress.value = 100
                _downloadedPdfFile.postValue(downDocInfo)

            } catch (e: HttpException) {
                when (e.code()) {
                    423 -> {
                        PelsAppLog.w(
                            PelsLogTags.DOC_DOWNLOAD,
                            "423: downloadPdf locked chckSno=$chckSno"
                        )

                        _errorMessage.value = "현재 다른 사용자가 작업 중인 문서입니다. 잠시 후 다시 시도하세요."
                    }
                    403 -> {
                        PelsAppLog.w(
                            PelsLogTags.DOC_DOWNLOAD,
                            "403: downloadPdf locked chckSno=$chckSno"
                        )

                        _errorMessage.value = "제한된 권한이 있는 파일입니다."
                    }
                    404 -> {
                        PelsAppLog.w(
                            PelsLogTags.DOC_DOWNLOAD,
                            "404: downloadPdf locked chckSno=$chckSno"
                        )

                        _errorMessage.value = "존재하지 않는 파일입니다."
                    }

                    else -> {
                        _errorMessage.value = "PDF 다운로드 실패 (${e.code()})"
                    }
                }

                abortDownloadSession()

            } catch (e: Exception) {

                PelsAppLog.e(
                    PelsLogTags.DOC_DOWNLOAD,
                    "downloadPdf fail chckSno=$chckSno url=$pdfuri",
                    e
                )
                _errorMessage.value = e.message ?: "PDF 다운로드 실패"
                abortDownloadSession()
            }
        }
    }
}