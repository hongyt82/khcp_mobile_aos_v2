package com.pels.mobile.datas

import java.io.File

data class DocumentSession(

    val tstKey: Int,

    val pdfFile: File,

    val overlayFile: File,

    val constantsFile: File,

    val imageDir: File
)
