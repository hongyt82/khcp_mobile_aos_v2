package com.pels.mobile.datas

import java.io.File

data class DocumentFile(
    val id: Long? = null,
    val CHCK_SNO: Long,
    val PWPL_ID: String,
    val pdf_path: String?,
    val overlay_path: String?,
    val constants_path: String?,
    val OWNER_ID: String
)

fun DocumentFile.toSession(): DocumentSession {

    return DocumentSession(
        chckSno = CHCK_SNO,
        pwplId = PWPL_ID,
        pdfFile = File(pdf_path ?: ""),
        overlayFile = File(overlay_path ?: ""),
        constraintsFile = File(constants_path ?: ""),
        imageDir = File(pdf_path ?: "").parentFile!!.resolve("images"),
        ownerId = OWNER_ID
    )
}

