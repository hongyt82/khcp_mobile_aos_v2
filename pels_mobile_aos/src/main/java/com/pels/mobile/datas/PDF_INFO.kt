package com.pels.mobile.datas

data class PDF_INFO(
    val CHCK_SNO: Long,
    val PWPL_ID: String
)


data class LIST_PDF_INFO(
    val listPdfInfo: List<PDF_INFO>
)