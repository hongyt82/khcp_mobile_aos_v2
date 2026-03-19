package com.pels.mobile.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.manager.DOFileManager

class PelsSharedViewModel : ViewModel() {
    val downloadList:MutableList<DownloadedDocumentInfo> = mutableListOf()
    val pendingList:MutableList<DownloadedDocumentInfo> = mutableListOf()
    val progressList:MutableList<DownloadedDocumentInfo> = mutableListOf()
    val completeList:MutableList<DownloadedDocumentInfo> = mutableListOf()

    val eventChangeLists:MutableLiveData<Unit> = MutableLiveData()

    fun loadDownloadList() {
        downloadList.clear()
        downloadList.addAll(DOFileManager.getInstance().getDocumentList() )
        pendingList.clear()
        progressList.clear()
        completeList.clear()

        downloadList.forEach { downDocInfo->
            when(downDocInfo.docInfo.PRSTS_CFY){
                "R"->pendingList.add(downDocInfo)
                "F"->progressList.add(downDocInfo)
                "C"->completeList.add(downDocInfo)
            }
        }
        eventChangeLists.postValue(Unit)
    }
}
