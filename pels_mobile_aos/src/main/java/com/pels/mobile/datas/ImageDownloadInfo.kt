package com.pels.mobile.datas

data class ImageDownloadInfo (
    val CHCK_SNO: Long,
    val PWPL_ID: String,
    val pageNo: Int,
    val attachmentId: String,
    var filePath: String,
    var url: String
)
