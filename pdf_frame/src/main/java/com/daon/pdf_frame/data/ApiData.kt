package com.daon.pdf_frame.data

data class DocInfo(
    val id: String, //문서번호
    var publishId: String, //사용번호
    val pageNo: Int,
    val addPageSeq: Int,
    val pdfPageNo: Int
)

data class CtrlInfo(
    val id: String,
    val type: String
)

data class CtrlLog(
    val doc: DocInfo,
    val ctrl: CtrlInfo,
    val userId: String,
    var value: String,
    var createTime: String? = null
)