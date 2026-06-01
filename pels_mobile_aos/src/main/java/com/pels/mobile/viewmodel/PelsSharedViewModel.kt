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

    val eventOpenDocumentes = MutableLiveData<List<DownloadedDocumentInfo>>(null)

    fun findDocument(chckSno:Long, pwplId:String): DownloadedDocumentInfo?{
        return downloadList.find { it.docInfo.CHCK_SNO == chckSno && it.docInfo.PWPL_ID == pwplId }
    }

    fun loadDownloadList() {
        downloadList.clear()
        downloadList.addAll(DOFileManager.getInstance().getDocumentList() )
        pendingList.clear()
        progressList.clear()
        completeList.clear()

        downloadList.forEach { downDocInfo->
            if(downDocInfo.docInfo.STATUS.isNullOrEmpty()) {
                downDocInfo.docInfo.STATUS = downDocInfo.docInfo.PRSTS_CFY?:"R"
            }
            if (downDocInfo.docInfo.STATUS == "C") {
                downDocInfo.updateStatus = "W"
            }
            when(downDocInfo.docInfo.STATUS){
                "R"->pendingList.add(downDocInfo)
                "F"->progressList.add(downDocInfo)
                "C"->{
                    if (downDocInfo.docInfo.COMPLETED_DT != null){
                        downDocInfo.updateStatus = "C"
                    }
                    completeList.add(downDocInfo)
                }
            }
        }
        eventChangeLists.postValue(Unit)
    }

    //수행완료한 후 상태값을 서버에 전송 성공한 문서 중 3일 이전 문서를 찾아서 삭제
    fun checkDeleteCompletedFiles(): Boolean{
        val deleteList = DOFileManager.getInstance().findStatusCompletedDeleteList()
        if (deleteList.isEmpty()) return false

        val listDocInfo: MutableList<DownloadedDocumentInfo> = mutableListOf()

        for (delItem in deleteList) {
            if (delItem.CHCK_SNO == null || delItem.PWPL_ID.isNullOrEmpty()) continue
            val dd = findDocument(delItem.CHCK_SNO, delItem.PWPL_ID) ?: continue
            listDocInfo.add(dd)
        }

        listDocInfo.forEach { (docInfo, docSession) ->
                docInfo.CHCK_SNO.let { chckSno ->
                    DOFileManager.getInstance().deleteDocument(chckSno, docInfo.PWPL_ID?:"")
                }
            }

        eventDeleteDocument.value = listDocInfo


        return true
    }
}
