package com.pels.mobile.datas

import com.pels.mobile.db.dao.DocumentFile

data class DownloadedDocumentInfo (
    val docInfo: ExamItem,
    val docSession: DocumentSession,
    var updateStatus: String = "" //"S":전송중, "E":에러, "":전송완료
)

