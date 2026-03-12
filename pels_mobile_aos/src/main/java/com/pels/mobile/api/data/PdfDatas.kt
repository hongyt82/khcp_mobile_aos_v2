package com.pels.mobile.api.data

import java.io.File

/** PDF 문서 정보 (목록/상세 화면 등 앱 내 사용) */
data class PdfItemInfo(
    val id: Int,
    val doc_id: String,
    val doc_type: String?,
    val doc_name: String?,
    val doc_number: String?,
    val original_name: String,
    val file_name: String,
    val file_size: Long,
    val file_path: String?,
    val department: Int?,
    val created_at: String,
    val fileExists: Boolean? = null,
    val is_atct: String?,
    val atct_page_count: Int?,
    val atct_nm: String?,
    val atct_type: String?
)

/** 열린 문서 정보 (파일 + 메타) */
data class OpenDocumentInfo(
    val file: File,
    val pdfInfo: PdfItemInfo
)
