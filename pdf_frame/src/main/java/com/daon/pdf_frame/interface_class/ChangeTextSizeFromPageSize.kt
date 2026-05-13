package com.daon.pdf_frame.interface_class

import android.util.Size

interface ChangeTextSizeFromPageSize {
    val basePageHeight: Float
    val baseTextSize: Float
    fun changeTextSize(pageHeightPx: Double)
}