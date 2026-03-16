package com.pels.mobile.datas

import com.daon.pdf_frame.data.ConstraintsForTemplate
import com.daon.pdf_frame.data.OverlayInfo
import java.io.File

data class OpenDocumentInfo(
    val File: File,
    val pdfInfo: ExamItem,
    val overlayInfo: OverlayInfo? = null,
    val constraintsInfo: ConstraintsForTemplate? = null
)
