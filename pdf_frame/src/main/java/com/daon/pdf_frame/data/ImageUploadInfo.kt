package com.daon.pdf_frame.data

data class ImageUploadInfo(
    val CHCK_SNO: Long,
    val pwplId: String,
    val pageNo: Int,
    val attachmentId: String,
    val filePath: String,
    var url: String? = null,
    var createImgDatetime: String? = null
)