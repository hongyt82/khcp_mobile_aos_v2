package com.pels.mobile.datas

import android.os.Parcelable
import com.pels.mobile.db.dao.DocumentFile
import kotlinx.parcelize.Parcelize

@Parcelize
data class DownloadedDocumentInfo (
    val docInfo: ExamItem,
    val docSession: DocumentSession,
    var updateStatus: String = "" //"S":전송중, "E":에러, "":전송완료, "W":대기중
) : Parcelable

