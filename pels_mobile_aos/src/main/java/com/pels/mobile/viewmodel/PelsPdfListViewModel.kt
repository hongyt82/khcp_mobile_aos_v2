package com.pels.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pels.mobile.api.data.PdfItemInfo
import com.pels.mobile.datas.DownloadedDocumentInfo
import kotlinx.coroutines.launch
import java.io.File

/**
 * PDF 목록 화면용 ViewModel.
 * API 연동이 필요하면 [com.pels.mobile.api.PelsApiClient.getService] 등으로 연동한다.
 */
class PelsPdfListViewModel(
    private val application: Application
) : ViewModel() {

    private val _items = MutableLiveData<List<DownloadedDocumentInfo>>(emptyList())
    val items: LiveData<List<DownloadedDocumentInfo>> = _items

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    val showLoading = MutableLiveData(false)
    val eventSelectedItem = MutableLiveData<DownloadedDocumentInfo>()

    fun setDocList(docList: List<DownloadedDocumentInfo>){
        _items.value = docList
    }

    fun refresh() {
        viewModelScope.launch {
            showLoading.value = true
            _items.value = emptyList()
            showLoading.value = false
        }
    }
}
