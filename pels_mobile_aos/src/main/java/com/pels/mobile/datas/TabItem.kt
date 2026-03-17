package com.pels.mobile.datas

import com.daon.pdf_frame.fragment.PdfViewerFragment
import java.util.UUID

data class TabItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "탭",
    val fragment: PdfViewerFragment,
    val docInfo: DownloadedDocumentInfo? = null
)
