package com.daon.pdf_frame.pdfviewer

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class HeaderData(val headers: Map<String, String> = emptyMap()) : Parcelable