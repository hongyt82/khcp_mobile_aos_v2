package com.pels.mobile.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.manager.UPDATE_DOC_QUEUE_STATUS

class PelsSharedViewModel : ViewModel() {
    val downloadList:MutableList<DownloadedDocumentInfo> = mutableListOf()
    val pendingList:MutableList<DownloadedDocumentInfo> = mutableListOf()
    val progressList:MutableList<DownloadedDocumentInfo> = mutableListOf()
    val completeList:MutableList<DownloadedDocumentInfo> = mutableListOf()

    val updateQueueStatusEvent = MutableLiveData<UPDATE_DOC_QUEUE_STATUS>()

    val eventChangeLists:MutableLiveData<Unit> = MutableLiveData()

    val eventOpenDocument = MutableLiveData<DownloadedDocumentInfo>(null)
    val eventDeleteDocument = MutableLiveData<List<DownloadedDocumentInfo>>(null)
    val eventRequestUpdatedDocument = MutableLiveData<List<DownloadedDocumentInfo>>(null)

    fun findDocument(chckSno:Long): DownloadedDocumentInfo?{
        return downloadList.find { it.docInfo.CHCK_SNO == chckSno }
    }

    fun loadDownloadList() {
        downloadList.clear()
        downloadList.addAll(DOFileManager.getInstance().getDocumentList() )
        pendingList.clear()
        progressList.clear()
        completeList.clear()

        downloadList.forEach { downDocInfo->
            if(downDocInfo.docInfo.STATUS.isNullOrEmpty()) {
                downDocInfo.docInfo.STATUS = downDocInfo.docInfo.PRSTS_CFY
            }
            if (downDocInfo.docInfo.STATUS == "C") {
                downDocInfo.updateStatus = "W"
            }
            when(downDocInfo.docInfo.STATUS){
                "R"->pendingList.add(downDocInfo)
                "F"->progressList.add(downDocInfo)
                "C"->completeList.add(downDocInfo)
            }
        }
        eventChangeLists.postValue(Unit)
    }
}
