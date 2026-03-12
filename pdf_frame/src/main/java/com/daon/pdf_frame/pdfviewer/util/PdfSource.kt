package com.daon.pdf_frame.pdfviewer.util

import android.net.Uri
import java.io.File

sealed interface PdfSource {
    data class Remote(val url: String) : PdfSource
    data class LocalFile(val file: File) : PdfSource
    data class LocalUri(val uri: Uri) : PdfSource
    data class PdfSourceFromAsset(val assetFileName: String) : PdfSource
}