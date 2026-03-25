package com.pels.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daon.pdf_frame.data.ConstraintsForTemplate
import com.daon.pdf_frame.data.OverlayInfo
import com.google.gson.Gson
import com.pels.mobile.datas.ExamItem
import com.pels.mobile.api.ExamJsonResponse
import com.pels.mobile.api.ExamResponse
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.createRetrofitService
import com.pels.mobile.api.data.dto.request.PelsExamDetailMRequest
import com.pels.mobile.api.data.dto.request.PelsExamSearchMRequest
import com.pels.mobile.api.data.dto.response.PelsExamDetailMResponse
import com.pels.mobile.api.data.dto.response.toExamList
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.session.PelsLoginSessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PelsMyDocListViewModel : ViewModel() {

    // ======================
    // LiveData
    // ======================
    private val _items = MutableLiveData<MutableList<ExamItem>>(emptyArray<ExamItem>().toMutableList())
    val items: LiveData<MutableList<ExamItem>> = _items

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _downloadedPdfFile = MutableLiveData<DownloadedDocumentInfo>()
    val downloadedPdfFile: LiveData<DownloadedDocumentInfo> = _downloadedPdfFile

    val showLoading = MutableLiveData(false)

    val downloadProgress = MutableLiveData<Int>()   // 0 ~ 100
    val isDownloading = MutableLiveData(false)

    var overlayInfo: OverlayInfo? = null
    var constraintsInfo: ConstraintsForTemplate? = null

    var application: Application? = null

    // ======================
    // PDF 리스트 조회
    // ======================
    fun refresh() {
        viewModelScope.launch {
            try {
                showLoading.value = true

                val userId = PelsLoginSessionStore.getLoginResponse()?.userId?.takeIf { it.isNotBlank() }.orEmpty()
                val response = PelsApiClient.pelsApi().examSearchM(PelsExamSearchMRequest(userId))

                if (!response.isSuccess){
                    _errorMessage.value = "데이터를 불러오는데 실패했습니다."
                    return@launch
                }

                val examList = response.getOrNull()?.toExamList()
                if (examList == null){
                    _errorMessage.value = "전송된 리스트가 없습니다."
                    return@launch
                }

                //완료 상태 문서 삭제
                val filteredList = examList.filter { it.PRSTS_CFY != "C" }

                //다운로드된 파일인지 판단
                val localList = DOFileManager.getInstance().getDocumentList()
                localList.forEach { localItem ->
                    for(item in filteredList){
                        if(item.TST_UNQ_KY_VAL == localItem.docInfo.TST_UNQ_KY_VAL) {
                            item.STATUS = "D"
                            break
                        }
                    }
                }

                _items.value = filteredList.toMutableList()

            } catch (e: Exception) {
                _errorMessage.value = "데이터를 불러오는데 실패했습니다.\n${e.message}"
            } finally {
                showLoading.value = false
            }
        }
    }

//    private fun jsonToExamItemList(json: String): List<ExamItem> {
//        val response = Gson().fromJson(json, ExamResponse::class.java)
//        return response.examList
//    }

    fun getItemInfo(application: Application, item: ExamItem) {
        viewModelScope.launch {
            try {
                val response = PelsApiClient.pelsApi().examDetailM(PelsExamDetailMRequest(item.TST_UNQ_KY_VAL ?: 0))
                if (!response.isSuccess) {
                    _errorMessage.value = "데이터를 불러오는데 실패했습니다."
                    return@launch
                }

                val examDetail: PelsExamDetailMResponse? = response.getOrNull()

                overlayInfo = Gson().fromJson(examDetail?.frmOverJson, OverlayInfo::class.java)
                constraintsInfo = null//Gson().fromJson(examDetail?.FRM_CONS_JSON, ConstraintsForTemplate::class.java)
                val pdfPath = examDetail?.pdfPath

                if (item.TST_UNQ_KY_VAL == null){
                    throw IllegalStateException("TST_UNQ_KY_VAL is null")
                }else {
                    val docSession = DOFileManager.getInstance().createSession(item.TST_UNQ_KY_VAL)
                    if (overlayInfo!=null) saveFileOverly(docSession.overlayFile, examDetail?.frmOverJson!!)
                    else docSession.overlayFile.delete()
//                    if (constraintsInfo!=null) saveFileConstraints(docSession.constraintsFile, jsonResponse.FRM_CONS_JSON)
//                    else docSession.constraintsFile.delete()

                    item.OWNER_ID = PelsLoginSessionStore.getLoginResponse()?.userId

                    val downloadedDocInfo = DownloadedDocumentInfo(
                        item,
                        docSession
                    )

                    downloadPdf(pdfPath?:"", downloadedDocInfo)
                }
            }catch(e: Exception){
                _errorMessage.value = "데이터를 불러오는데 실패했습니다.\n${e.message}"
            }
        }
    }

    // ======================
    // Overly.xml, Constraints.xml 저장하기
    // ======================
    fun saveFileOverly(overlayfile:File, overlayStr: String) {
        viewModelScope.launch {
            overlayfile.writeText(overlayStr)
        }
    }

    fun saveFileConstraints(constraintsfile:File, constraintsStr: String) {
        viewModelScope.launch {
            constraintsfile.writeText(constraintsStr)
        }
    }


    // ======================
    // PDF 다운로드
    // ======================
    fun downloadPdf(pdfuri: String, downDocInfo: DownloadedDocumentInfo) {
        viewModelScope.launch {
            showLoading.value = true
            isDownloading.value = true
            downloadProgress.value = 0

            val file = downDocInfo.docSession.pdfFile

            try {
                if (file.exists() && file.length() > 0) {
                    _downloadedPdfFile.postValue(downDocInfo)
                    return@launch
                }

                val apiService = createRetrofitService()

                withContext(Dispatchers.IO) {
                    val response = apiService.downloadFile(pdfuri)

                    if (!response.isSuccessful) {
                        throw IllegalStateException("서버 오류 ${response.code()}")
                    }

                    val body = response.body() ?: throw IllegalStateException("PDF body null")
                    val totalSize = body.contentLength()

                    body.byteStream().use { input ->
                        file.outputStream().use { output ->
                            val buffer = ByteArray(8 * 1024)
                            var bytesRead: Int
                            var downloaded = 0L

                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                downloaded += bytesRead

                                if (totalSize > 0) {
                                    val progress =
                                        ((downloaded * 100) / totalSize).toInt()
                                    downloadProgress.postValue(progress)
                                }
                            }
                        }
                    }
                }

                _downloadedPdfFile.postValue(downDocInfo)

            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = e.message ?: "PDF 다운로드 실패"

                val file = File(
                    application?.getExternalFilesDir(null),
                    findFileName(pdfuri)
                )

                if (file.exists()) {
                    file.delete()
                }
            } finally {
                showLoading.value = false
                isDownloading.value = false
            }
        }
    }

    fun findFileName(inputString: String?): String {
        return inputString
            ?.substringAfterLast('/')
            ?: ""
    }
}