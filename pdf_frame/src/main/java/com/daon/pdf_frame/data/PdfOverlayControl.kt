package com.daon.pdf_frame.data

import android.view.View

data class PdfOverlayControl (
    val pageNo:Int,
    val id:String,
    val type: DOControlType,
    val controller: View
)


