package com.pels.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pels.mobile.api.data.PdfItemInfo
import kotlinx.coroutines.launch
import java.io.File

/**
 * PDF 목록 화면용 ViewModel.
 * API 연동이 필요하면 [com.pels.mobile.api.PelsApiClient.getService] 등으로 연동한다.
 */
class PelsPdfListViewModel(
    private val application: Application
) : ViewModel() {

    private val _items = MutableLiveData<List<PdfItemInfo>>(emptyList())
    val items: LiveData<List<PdfItemInfo>> = _items

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    val showLoading = MutableLiveData(false)
    val eventSelectedItem = MutableLiveData<PdfItemInfo>()

    /** 다운로드 완료 파일 (연동 제거로 미사용, Fragment 호환용) */
    val downloadedPdfFile: LiveData<File?> = MutableLiveData(null)

    /** 다운로드 중 여부 (연동 제거로 미사용, Fragment 호환용) */
    val isDownloading = MutableLiveData(false)

    /** 다운로드 진행률 (연동 제거로 미사용, Fragment 호환용) */
    val downloadProgress = MutableLiveData(0)

    fun refresh() {
        viewModelScope.launch {
            showLoading.value = true
            _items.value = emptyList()
            showLoading.value = false
        }
    }

    /** 다운로드 (연동 제거로 no-op, Fragment 호환용) */
    fun downloadPdf(app: Application, pdfInfo: PdfItemInfo) {
        showLoading.value = false
        (isDownloading as MutableLiveData).value = false
    }
}
