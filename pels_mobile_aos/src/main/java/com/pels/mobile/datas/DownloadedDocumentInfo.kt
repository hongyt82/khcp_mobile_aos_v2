package com.pels.mobile.datas

import com.pels.mobile.db.dao.DocumentFile

data class DownloadedDocumentInfo (
    val docInfo: ExamItem,
    val docSession: DocumentSession
)

