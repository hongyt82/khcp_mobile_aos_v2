package com.pels.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pels.mobile.api.data.PdfItemInfo
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.manager.DOFileManager
import kotlinx.coroutines.launch
import java.io.File

/**
 * PDF 목록 화면용 ViewModel.
 * API 연동이 필요하면 [com.pels.mobile.api.PelsApiClient.getService] 등으로 연동한다.
 */
class PelsPdfListViewModel(
    private val application: Application
) : ViewModel() {

    private val _items = MutableLiveData<MutableList<DownloadedDocumentInfo>>(emptyArray<DownloadedDocumentInfo>().toMutableList())
    val items: LiveData<MutableList<DownloadedDocumentInfo>> = _items

    private val _eventUpdateDocument = MutableLiveData<Unit>()
    val eventUpdateDocument: LiveData<Unit> = _eventUpdateDocument

    private val _eventDeleteDocument = MutableLiveData<Unit>()
    val eventDeleteDocument: LiveData<Unit> = _eventDeleteDocument


    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    val showLoading = MutableLiveData(false)

    fun setDocList(docList: List<DownloadedDocumentInfo>){
        _items.value = docList.toMutableList()
    }

    fun refresh() {
        viewModelScope.launch {
            showLoading.value = true

            showLoading.value = false
        }
    }

    fun onClickedUpdate(){
        refresh()
    }

    fun onClickedDelete(){
        _eventDeleteDocument.postValue(Unit)
    }

    fun deleteDocument(delListDocInfo: List<DownloadedDocumentInfo>) {
        delListDocInfo.forEach { (docInfo, docSession) ->
            docInfo.TST_UNQ_KY_VAL?.let { tstKey ->
                DOFileManager.getInstance().deleteDocument(tstKey)
            }
        }
    }
}
