package com.pels.mobile.datas

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.io.File

@Parcelize
data class DocumentSession(
    val chckSno: Long,
    val pwplId: String,
    val pdfFile: File,
    val overlayFile: File,
    val constraintsFile: File,
    val imageDir: File,
    val ownerId: String
) : Parcelable

fun DocumentSession.toDocumentFile(): DocumentFile {
    return DocumentFile(
        CHCK_SNO = chckSno,
        PWPL_ID = pwplId,
        pdf_path = pdfFile.absolutePath,
        overlay_path = overlayFile.absolutePath,
        constants_path = constraintsFile.absolutePath,
        OWNER_ID = ownerId
    )
}
