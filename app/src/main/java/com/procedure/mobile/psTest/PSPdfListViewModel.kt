package com.procedure.mobile.psTest

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daon.pdf_frame.data.ConstraintsForTemplate
import com.daon.pdf_frame.data.OverlayInfo
import com.google.gson.Gson
import com.procedure.mobile.psTest.api.ExamItem
import com.procedure.mobile.psTest.api.ExamJsonResponse
import com.procedure.mobile.psTest.api.ExamResponse
import com.procedure.mobile.psTest.api.createRetrofitService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PSPdfListViewModel : ViewModel() {

    // ======================
    // LiveData
    // ======================
    private val _items = MutableLiveData<List<ExamItem>>(emptyList())
    val items: LiveData<List<ExamItem>> = _items

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _downloadedPdfFile = MutableLiveData<File>()
    val downloadedPdfFile: LiveData<File> = _downloadedPdfFile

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

                val apiService = createRetrofitService()

                val response = apiService.examSearchM()
                if (!response.isSuccessful){
                    _errorMessage.value = "데이터를 불러오는데 실패했습니다."
                    return@launch
                }
                val responsebody = response.body()
                val examList = jsonToExamItemList(responsebody.toString())
                _items.value = examList

            } catch (e: Exception) {
                _errorMessage.value = "데이터를 불러오는데 실패했습니다.\n${e.message}"
            } finally {
                showLoading.value = false
            }
        }
    }

    private fun jsonToExamItemList(json: String): List<ExamItem> {
        val response = Gson().fromJson(json, ExamResponse::class.java)
        return response.examList
    }

    fun getItemInfo(application: Application, item: ExamItem) {
        viewModelScope.launch {
            try {
                val apiService = createRetrofitService()
                val response = apiService.examJsonM(item.TST_UNQ_KY_VAL ?: 0)
                if (!response.isSuccessful) {
                    _errorMessage.value = "데이터를 불러오는데 실패했습니다."
                    return@launch
                }
                val jsonResponse: ExamJsonResponse =
                    Gson().fromJson(response.body(), ExamJsonResponse::class.java)
                overlayInfo = Gson().fromJson(jsonResponse.FRM_OVER_JSON, OverlayInfo::class.java)
                constraintsInfo =
                    Gson().fromJson(jsonResponse.FRM_CONS_JSON, ConstraintsForTemplate::class.java)
                val pdfPath = jsonResponse.PDF_PATH
                //val newPath = pdfPath.replace("211.248.231.206", "218.157.239.4") //임시
                //downloadPdf(newPath)
                downloadPdf(pdfPath)

//            val pdfresponse = apiService.downloadFile(
//                "http://211.248.231.206:18080/GE_MP_FRM_M/20260108141108507_20260108141153108_936.pdf"
//            )
//
//            if (pdfresponse.isSuccessful) {
//                val file = File(
//                    application.getExternalFilesDir(null),
//                    "20260108141108507_20260108141153108_936.pdf"
//                )
//                pdfresponse.body()?.byteStream()?.use { input ->
//                    FileOutputStream(file).use { output ->
//                        input.copyTo(output)
//                    }
//                }
//            }
            }catch(e: Exception){
                _errorMessage.value = "데이터를 불러오는데 실패했습니다.\n${e.message}"
            }
        }
    }

    // ======================
    // PDF 다운로드
    // ======================
    fun downloadPdf(pdfuri: String) {
        viewModelScope.launch {
            showLoading.value = true
            isDownloading.value = true
            downloadProgress.value = 0

            try {
                val file = File(
                    application?.getExternalFilesDir(null),
                    findFileName(pdfuri)
                )

                if (file.exists() && file.length() > 0) {
                    _downloadedPdfFile.postValue(file)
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

                _downloadedPdfFile.postValue( file)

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
