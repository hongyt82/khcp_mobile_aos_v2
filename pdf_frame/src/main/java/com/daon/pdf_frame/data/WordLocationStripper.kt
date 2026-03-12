package com.daon.pdf_frame.data

import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition

// ----------------------------
// 단어 정보 모델
// ----------------------------
data class WordInfo(
    val word: String,
    val page: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

// ----------------------------
// 위치 추적 PDFTextStripper
// ----------------------------
class WordLocationStripper : PDFTextStripper() {

    val wordList = mutableListOf<WordInfo>()

    private val charBuffer = StringBuilder()
    private val charPositions = mutableListOf<TextPosition>()

    init {
        sortByPosition = true
    }

    override fun processTextPosition(text: TextPosition) {
        val unicode = text.unicode

        // 번호, 영어, 한글 모두 허용
        // 단어를 공백/개행 기준으로 쪼갬
        if (unicode.isNullOrEmpty()) return

        if (unicode == " " || unicode == "\n" || unicode == "\r" || unicode == "\t" || unicode == ",") {
            flushWord()
        } else {
            charBuffer.append(unicode)
            charPositions.add(text)
        }
    }

    override fun endPage(page: PDPage?) {
        flushWord()
        super.endPage(page)
    }

    private fun flushWord() {
        if (charBuffer.isEmpty() || charPositions.isEmpty()) return

        val word = charBuffer.toString()

        // 단어의 bounding box 계산
        val first = charPositions.first()
        val last = charPositions.last()

        val x = first.xDirAdj
        val y = first.yDirAdj
        val width = (last.xDirAdj + last.widthDirAdj) - first.xDirAdj
        val height = charPositions.maxOf { it.heightDir }   // 가장 큰 height 사용

        val info = WordInfo(
            word = word,
            page = currentPageNo,
            x = x,
            y = y,
            width = width,
            height = height
        )

        wordList.add(info)

        charBuffer.clear()
        charPositions.clear()
    }
}