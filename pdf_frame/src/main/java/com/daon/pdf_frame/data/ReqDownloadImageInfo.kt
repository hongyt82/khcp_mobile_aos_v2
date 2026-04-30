package com.daon.pdf_frame.data

data class ReqDownloadImageInfo(
    val CHCK_SNO: Long,
    val PWPL_ID: String,
    val ovelayFilePath: String,
    val pageNo: Int,
    val attachmentId: String,
    var url: String
)
