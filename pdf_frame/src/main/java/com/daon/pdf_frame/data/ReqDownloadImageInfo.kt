package com.daon.pdf_frame.data

data class ReqDownloadImageInfo(
    val CHCK_SNO: Long,
    val ovelayFilePath: String,
    val pageNo: Int,
    val attachmentId: String,
    var url: String
)
