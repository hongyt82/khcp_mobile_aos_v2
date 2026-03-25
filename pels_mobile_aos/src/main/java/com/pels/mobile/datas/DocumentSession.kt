package com.pels.mobile.datas

import android.os.Parcelable
import com.pels.mobile.db.dao.DocumentFile
import kotlinx.parcelize.Parcelize
import java.io.File

@Parcelize
data class DocumentSession(
    val tstKey: Long,
    val pdfFile: File,
    val overlayFile: File,
    val constraintsFile: File,
    val imageDir: File,
    val ownerId: String
) : Parcelable

fun DocumentSession.toDocumentFile(): DocumentFile {
    return DocumentFile(
        TST_UNQ_KY_VAL = tstKey,
        pdf_path = pdfFile.absolutePath,
        overlay_path = overlayFile.absolutePath,
        constants_path = constraintsFile.absolutePath,
        OWNER_ID = ownerId
    )
}
