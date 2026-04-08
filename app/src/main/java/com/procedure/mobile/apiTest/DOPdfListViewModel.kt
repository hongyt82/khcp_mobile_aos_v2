package com.procedure.mobile.apiTest

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.procedure.mobile.apiTest.api.DOApiClientPdf
import com.procedure.mobile.apiTest.api.data.DOPdfInfo
import com.procedure.mobile.apiTest.api.data.DOTemplateData
import com.procedure.mobile.apiTest.api.repository.DOApiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DOPdfListViewModel(
    private val repo: DOApiRepository
) : ViewModel() {

    // ======================
    // LiveData
    // ======================
    private val _items = MutableLiveData<List<DOPdfInfo>>(emptyList())
    val items: LiveData<List<DOPdfInfo>> = _items

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _downloadedPdfFile = MutableLiveData<File>()
    val downloadedPdfFile: LiveData<File> = _downloadedPdfFile

    val showLoading = MutableLiveData(false)

    val downloadProgress = MutableLiveData<Int>()   // 0 ~ 100
    val isDownloading = MutableLiveData(false)

    // ======================
    // PDF 리스트 조회
    // ======================
    fun refresh() {
        viewModelScope.launch {
            try {
                showLoading.value = true

                val response = repo.getPdfList()
                val list = response.body()

                if (list.isNullOrEmpty()) {
                    _errorMessage.value = "리스트가 비었습니다. ${response.message()}"
                } else {
                    _items.value = list
                }
            } catch (e: Exception) {
                _errorMessage.value = "데이터를 불러오는데 실패했습니다."
            } finally {
                showLoading.value = false
            }
        }
    }

    // ======================
    // PDF 다운로드
    // ======================
    fun downloadPdf(application: Application, pdfInfo: DOPdfInfo) {
        viewModelScope.launch {
            showLoading.postValue(true)
            isDownloading.postValue(true)
            downloadProgress.postValue(0)

            try {
                val file = File(
                    application.getExternalFilesDir(null),
                    pdfInfo.file_name ?: "document.pdf"
                )

                if (file.exists() && file.length() > 0) {
                    _downloadedPdfFile.postValue(file)
                    return@launch
                }

                withContext(Dispatchers.IO) {
                    val response = DOApiClientPdf.getService().downloadPdf(pdfInfo.id)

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
                    application.getExternalFilesDir(null),
                    pdfInfo.file_name ?: "document.pdf"
                )

                if (file.exists()) {
                    file.delete()
                }
            } finally {
                showLoading.postValue(false)
                isDownloading.postValue(false)
            }
        }
    }


}
