package com.daon.pdf_frame.data

data class SearchCharInfo(
    val char: Char,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val index: Int
)

data class PageTextInfo(
    val page: Int,
    val chars: List<SearchCharInfo>
)