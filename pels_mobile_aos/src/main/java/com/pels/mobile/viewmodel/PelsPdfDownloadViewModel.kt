package com.pels.mobile.viewmodel

import android.app.Application
import android.util.Log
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
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.manager.helper.PelsDownloadPolicy
import com.pels.mobile.manager.helper.PelsNetworkDownloadHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PelsPdfDownloadViewModel : ViewModel(){
    var overlayInfo: OverlayInfo? = null
    var constraintsInfo: ConstraintsForTemplate? = null
    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage
    private val _downloadedPdfFile = MutableLiveData<DownloadedDocumentInfo>()
    val downloadedPdfFile: LiveData<DownloadedDocumentInfo> = _downloadedPdfFile

    val downloadProgress = MutableLiveData<Int>()   // 0 ~ 100
    val isDownloading = MutableLiveData(false)

    var application: Application? = null

    fun getItemInfo(CHCK_SNO: Long?, PWPL_ID: String?) {
        viewModelScope.launch {
            try {
                val response = PelsApiClient.pelsApi().examDetailM(PelsExamDetailMRequest(CHCK_SNO ?: 0, PWPL_ID ?: ""))
                if (!response.isSuccess) {
                    _errorMessage.value = "데이터를 불러오는데 실패했습니다."
                    return@launch
                }

                val examDetail: PelsExamDetailMResponse? = response.getOrNull()

                overlayInfo = Gson().fromJson(examDetail?.frmOverJson, OverlayInfo::class.java)
                constraintsInfo = null//Gson().fromJson(examDetail?.FRM_CONS_JSON, ConstraintsForTemplate::class.java)
                val pdfPath = examDetail?.pdfPath

                if (CHCK_SNO == null){
                    throw IllegalStateException("CHCK_SNO is null")
                }else {
                    val docSession = DOFileManager.getInstance().createSession(CHCK_SNO, PWPL_ID ?: "")
                    if (overlayInfo!=null){
                        saveFileOverly(docSession.overlayFile, examDetail?.frmOverJson!!, CHCK_SNO, PWPL_ID)
                    }
                    else docSession.overlayFile.delete()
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
                        CHKPR_ID = examDetail?.chkprId,
                        CHKPR_FNM = examDetail?.chkprFnm,
                        OWNER_ID = examDetail?.ownerId,
                        PWPL_ID = PWPL_ID,
                        FM_RG_DT = examDetail?.fmRgDt
                    )

                    item.OWNER_ID = PelsLoginSessionStore.getLoginResponse()?.userId

                    val downloadedDocInfo = DownloadedDocumentInfo(
                        item,
                        docSession
                    )

                    val newPdfPath = pdfPath ?: ""//convertUrl(pdfPath?:"")
                    downloadPdf(newPdfPath, downloadedDocInfo)
                }
            }catch(e: Exception){
                _errorMessage.value = "데이터를 불러오는데 실패했습니다.\n${e.message}"
            }
        }
    }

    // ======================
    // Overly.xml, Constraints.xml 저장하기
    // ======================
    fun saveFileOverly(overlayfile:File, overlayStr: String, CHCK_SNO: Long?, PWPL_ID: String?) {
        val reOverlayStr = setInsertDocBasicInfo(overlayStr, CHCK_SNO, PWPL_ID)

        viewModelScope.launch {
            overlayfile.writeText(reOverlayStr)
        }
    }

    fun saveFileConstraints(constraintsfile:File, constraintsStr: String) {
        viewModelScope.launch {
            constraintsfile.writeText(constraintsStr)
        }
    }

    fun setInsertDocBasicInfo(overlayStr: String, CHCK_SNO: Long?, PWPL_ID: String?): String{
        val overlayInfo = Gson().fromJson(overlayStr, OverlayInfo::class.java)

        if (overlayInfo.createDate == null) overlayInfo.createDate = nowKorea()
        if(overlayInfo.doc == null){
            overlayInfo.doc = Document(
                "",
                publishId = CHCK_SNO.toString(),
                name = "",
                doc_type = ""
            )
        }
        if (overlayInfo.pwplId.isNullOrEmpty()){
            overlayInfo.pwplId = PWPL_ID
        }

        return Gson().toJson(overlayInfo)
    }


    // ======================
    // PDF 다운로드
    // ======================
    fun downloadPdf(inpdfuri: String, downDocInfo: DownloadedDocumentInfo) {
        viewModelScope.launch {
            isDownloading.value = true
            downloadProgress.value = 0

            Log.d("DOC_DOWNLOAD", "downloadPdf(pdfurl:$inpdfuri)")

            val file = downDocInfo.docSession.pdfFile

            var pdfuri = inpdfuri
//            if (!pdfuri.contains("/pels/")){
//                pdfuri = pdfuri.replace("/upload/", "/pels/upload/")
//            }

            try {
                // .part(임시파일)가 남아있으면 완료 파일로 인지하지 않고 재다운로드한다.
                // (이전 실패/강제종료/중단 시 부분 파일이 남는 케이스 안전 대응)
                val partFile = File(file.parentFile ?: file.absoluteFile.parentFile, "${file.name}.part")
                if (file.exists() && file.length() > 0 && !partFile.exists()) {
                    _downloadedPdfFile.postValue(downDocInfo)
                    return@launch
                }

                withContext(Dispatchers.IO) {
                    // 네트워크 지연/오류(전체 타임아웃, 부분파일 정리 등) 처리를 공용 헬퍼로 분리한다.
                    PelsNetworkDownloadHelper.downloadToFileFromResult(
                        destFile = file,
                        policy = PelsDownloadPolicy(
                            overallTimeoutMs = 120_000L,
                            deletePartialOnFailure = true,
                            useTempFile = true,
                            bufferSizeBytes = 8 * 1024
                        ),
                        fetch = { PelsApiClient.pelsApi().downloadFile(fileUrl = pdfuri) },
                        onProgress = { p ->
                            if (p.totalBytes > 0) {
                                val progress = ((p.downloadedBytes * 100) / p.totalBytes).toInt()
                                downloadProgress.postValue(progress)
                            }
                        },
                        bugReportContext = application,
                        sourceUrl = pdfuri,
                    )
                }

                _downloadedPdfFile.postValue(downDocInfo)

            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = e.message ?: "PDF 다운로드 실패"
            } finally {
                isDownloading.value = false
            }
        }
    }
}