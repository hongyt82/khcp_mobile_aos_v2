package com.pels.mobile.datas

import java.io.File

data class DocInfoForImageDown(
    val overlayFile: File,
    val listDownList:MutableList<ImageDownloadInfo>
)
