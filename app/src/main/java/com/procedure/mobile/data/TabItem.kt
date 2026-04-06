package com.procedure.mobile.data


import com.procedure.mobile.fragment.PdfViewerFragment
import com.procedure.mobile.fragment.tab_layout.TabLayoutContainerFragment
import java.util.UUID

data class TabItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "탭",
    val fragment: TabLayoutContainerFragment
)

data class SingleTabItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "탭",
    val fragment: PdfViewerFragment
)
