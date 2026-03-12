package com.daon.pdf_frame.data

data class ControlInfo(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val pageNo: Int,
    val type: DOControlType,
    val isAttachment: Boolean = false)
