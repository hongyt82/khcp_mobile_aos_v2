package com.pels.mobile.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daon.pdf_frame.data.ConstraintsForTemplate
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.Document
import com.daon.pdf_frame.data.OverlayInfo
import com.daon.pdf_frame.data.nowKorea
import com.google.gson.Gson
import com.pels.mobile.datas.ExamItem
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamDetailMRequest
import com.pels.mobile.api.data.dto.request.PelsExamSearchMRequest
import com.pels.mobile.api.data.dto.response.PelsExamDetailMResponse
import com.pels.mobile.api.data.dto.response.toExamList
import com.pels.mobile.api.retrofit.config.PelsApiConfig
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.ImageDownloadInfo
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.api.session.PelsLoginSessionStore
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

    private val _startDownloadImageList = MutableLiveData<DownloadedDocumentInfo>()
    val startDownloadImageList: LiveData<DownloadedDocumentInfo> = _startDownloadImageList

    var overlayInfo: OverlayInfo? = null
    var constraintsInfo: ConstraintsForTemplate? = null

    var application: Application? = null

    private val listDownImage = mutableListOf<ImageDownloadInfo>()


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
                    //_errorMessage.value = "데이터를 불러오는데 실패했습니다."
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
                        if(item.CHCK_SNO == localItem.docInfo.CHCK_SNO) {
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
                val response = PelsApiClient.pelsApi().examDetailM(PelsExamDetailMRequest(item.CHCK_SNO ?: 0))
                if (!response.isSuccess) {
                    _errorMessage.value = "데이터를 불러오는데 실패했습니다."
                    return@launch
                }

                val examDetail: PelsExamDetailMResponse? = response.getOrNull()

                overlayInfo = Gson().fromJson(examDetail?.frmOverJson, OverlayInfo::class.java)
                constraintsInfo = null//Gson().fromJson(examDetail?.FRM_CONS_JSON, ConstraintsForTemplate::class.java)
                val pdfPath = examDetail?.pdfPath

                if (item.CHCK_SNO == null){
                    throw IllegalStateException("CHCK_SNO is null")
                }else {
                    val docSession = DOFileManager.getInstance().createSession(item.CHCK_SNO)
                    if (overlayInfo!=null){
                        saveFileOverly(docSession.overlayFile, examDetail?.frmOverJson!!, item)
                    }
                    else docSession.overlayFile.delete()
//                    if (constraintsInfo!=null) saveFileConstraints(docSession.constraintsFile, jsonResponse.FRM_CONS_JSON)
//                    else docSession.constraintsFile.delete()

                    //다운로드할 이미지 파일을 찾는다.
                    listDownImage.clear()
                    listDownImage.addAll(findDownloadImage(overlayInfo))
                    if (listDownImage.isNotEmpty()){
                        val overlayStr = Gson().toJson(overlayInfo)
                        viewModelScope.launch {
                            docSession.overlayFile.writeText(overlayStr)
                        }
                    }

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

    fun convertUrl(url: String): String {
        // 이미 upload 포함이면 그대로 반환
        if (url.contains("/upload/")) return url

        // /YYYYMM/DD/ 패턴 앞에 upload 추가
        return url.replace(
            Regex("""/(\d{6}/\d{2}/)"""),
            "/upload/$1"
        )
    }

    fun findDownloadImage(overlayInfo: OverlayInfo?):List<ImageDownloadInfo>{
        val listDownImage = mutableListOf<ImageDownloadInfo>()
        if (overlayInfo == null) return listDownImage

        for (pageTpl in overlayInfo.pages){
            val attachments = pageTpl.attachments ?: continue
            for (ctrl in attachments){
                if ((ctrl.type == DOControlType.ATTACHMENT_CAMERA.value || ctrl.type == "camera") && ctrl.url != null){
                    val CHCK_SNO = overlayInfo.doc?.publishId?.toLong() ?: continue
                    val fileName = ctrl.url?.substringAfterLast("/")?.substringBefore("?") ?: continue
                    val filePath = DOFileManager.getInstance().getImageDir(CHCK_SNO).absolutePath + "/$fileName"
                    if (File(filePath).exists()) continue
                    val imgInfo = ImageDownloadInfo(
                        CHCK_SNO,
                        pageTpl.pdfPageNo,
                        ctrl.id,
                        filePath,
                        ctrl.url!!
                        )
                    listDownImage.add(imgInfo)
                }
            }
        }

        return listDownImage
    }

    // ======================
    // Overly.xml, Constraints.xml 저장하기
    // ======================
    fun saveFileOverly(overlayfile:File, overlayStr: String, item: ExamItem) {
        val reOverlayStr = setInsertDocBasicInfo(overlayStr, item)

        viewModelScope.launch {
            overlayfile.writeText(reOverlayStr)
        }
    }

    fun saveFileConstraints(constraintsfile:File, constraintsStr: String) {
        viewModelScope.launch {
            constraintsfile.writeText(constraintsStr)
        }
    }

    fun setInsertDocBasicInfo(overlayStr: String, item: ExamItem): String{
        val overlayInfo = Gson().fromJson(overlayStr, OverlayInfo::class.java)

        if (overlayInfo.createDate == null) overlayInfo.createDate = nowKorea()
        if(overlayInfo.doc == null){
            overlayInfo.doc = Document(
                id = item.PRCDOC_SNO.toString(),
                publishId = item.CHCK_SNO.toString(),
                name = item.PRCDOC_NM,
                doc_type = item.DOC_TYP_CD
            )
        }

        return Gson().toJson(overlayInfo)
    }


    // ======================
    // PDF 다운로드
    // ======================
    fun downloadPdf(inpdfuri: String, downDocInfo: DownloadedDocumentInfo) {
        viewModelScope.launch {
            showLoading.value = true
            isDownloading.value = true
            downloadProgress.value = 0

            Log.d("DOC_DOWNLOAD", "downloadPdf(pdfurl:$inpdfuri)")

            val file = downDocInfo.docSession.pdfFile

            var pdfuri = inpdfuri
//            if (!pdfuri.contains("/pels/")){
//                pdfuri = pdfuri.replace("/upload/", "/pels/upload/")
//            }

            try {
                if (file.exists() && file.length() > 0) {
                    _downloadedPdfFile.postValue(downDocInfo)
                    return@launch
                }

                withContext(Dispatchers.IO) {


                    val response = PelsApiClient.pelsApi().downloadFile(fileUrl = pdfuri)

                    if (!response.isSuccess) {
                        throw IllegalStateException("서버 오류 ${response.getOrNull()}")
                    }

                    val body = response.getOrNull() ?: throw IllegalStateException("PDF body null")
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

                if (listDownImage.isEmpty()) {
                    _downloadedPdfFile.postValue(downDocInfo)
                }else{
                    _startDownloadImageList.postValue(downDocInfo)
                }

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

    fun downloadImages(downDocInfo: DownloadedDocumentInfo){
        viewModelScope.launch {
            for (imageInfo in listDownImage) {
                showLoading.value = true
                isDownloading.value = true
                downloadProgress.value = 0

                try{
                    Log.d("DOC_DOWNLOAD", "downloadImage(url:${imageInfo.url}) ")
                    val file = File(imageInfo.filePath)
                    withContext(Dispatchers.IO) {
                        var fileurl = ensureHttp(imageInfo.url)

                        val response = PelsApiClient.pelsApi().downloadFile(fileUrl = fileurl)
                        if (!response.isSuccess) {
                            throw IllegalStateException("서버 오류 ${response.getOrNull()}")
                        }

                        val body = response.getOrNull() ?: throw IllegalStateException("PDF body null")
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
                } catch (e: Exception) {
                    e.printStackTrace()
                    _errorMessage.value = e.message ?: "이미지 다운로드 실패"
                } finally {
                    showLoading.value = false
                    isDownloading.value = false
                }
            }
            changeInfoDownloadImageOnOverlay(downDocInfo)
            _downloadedPdfFile.postValue(downDocInfo)
        }
    }

    private fun changeInfoDownloadImageOnOverlay(downDocInfo: DownloadedDocumentInfo){
        viewModelScope.launch {
            var overlayStr = downDocInfo.docSession.overlayFile.readText()
            if (overlayInfo == null) overlayInfo = Gson().fromJson(overlayStr, OverlayInfo::class.java)
            for (imageInfo in listDownImage){
                for(pageTpl in overlayInfo?.pages?: emptyList()){
                    if (pageTpl.pdfPageNo == imageInfo.pageNo) {
                        val attachment = pageTpl.attachments?.find { it.id == imageInfo.attachmentId }
                        attachment?.imagePath = imageInfo.filePath
                        break
                    }
                }
            }
            overlayStr = Gson().toJson(overlayInfo)
            downDocInfo.docSession.overlayFile.writeText(overlayStr)
        }
    }

    private fun ensureHttp(url: String): String {
        return if (url.startsWith("http://") || url.startsWith("https://")) {
            url
        } else {
            PelsApiConfig.baseUrl + "/" + url
        }
    }

    fun findFileName(inputString: String?): String {
        return inputString
            ?.substringAfterLast('/')
            ?: ""
    }
}