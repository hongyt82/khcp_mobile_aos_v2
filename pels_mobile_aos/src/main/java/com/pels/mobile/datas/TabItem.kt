package com.pels.mobile.datas

import com.daon.pdf_frame.fragment.PdfViewerFragment
import com.pels.mobile.fragments.PelsDocTabContainerFragment
import java.util.UUID

data class TabItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "탭",
    val docInfo: DownloadedDocumentInfo? = null
)
