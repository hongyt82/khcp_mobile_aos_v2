package com.pels.mobile.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.pels.mobile.datas.DownloadedDocumentInfo

class PelsSharedViewModel : ViewModel() {
    val pendingList = MutableLiveData<List<DownloadedDocumentInfo>>()
    val progressList = MutableLiveData<List<DownloadedDocumentInfo>>()
    val completeList = MutableLiveData<List<DownloadedDocumentInfo>>()
}
