package com.procedure.mobile.apiTest.api.data

// models/PdfModels.kt
data class DOPdfInfo(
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

