package com.daon.pdf_frame.data

import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition

class TextPositionStripper : PDFTextStripper() {

    data class CharInfo(
        val char: String,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val page: Int
    )

    val chars = mutableListOf<CharInfo>()

    override fun processTextPosition(text: TextPosition) {
        chars.add(
            CharInfo(
                text.unicode?: "",
                text.x,
                text.y,
                text.width,
                text.height,
                currentPageNo
            )
        )

        super.processTextPosition(text)
    }
}