package com.daon.pdf_frame.data

data class DrawingInfosForPage(
    val pageNo:Int,
    val paths:List<StrokeData>,
    val pageDataSeq:Long
)
