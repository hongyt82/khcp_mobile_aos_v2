package com.daon.pdf_frame.data

import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition


// ========================== 데이터 클래스 ==========================
data class CharInfo(
    val char: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val pageWidth: Float,
    val pageHeight: Float
)

data class SearchLineInfo(
    val page: Int,
    val lineText: String,
    //val chars: List<CharInfo>,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val pageWidth: Float,
    val pageHeight: Float,
    val columnIndex: Int = 0,
    var paragraphIndex: Int = 0
)

data class ParagraphInfo(
    val page: Int,
    val paragraphIndex: Int,
    val lines: List<SearchLineInfo>
)

// ========================== LineStripper ==========================
class LineStripper : PDFTextStripper() {

    val lines = mutableListOf<SearchLineInfo>()
    private val lineChars = mutableListOf<TextPosition>()
    private var lastY: Float? = null
    private var lastHeight: Float? = null
    private var pageWidth = 0f
    private var pageHeight = 0f
    private val GAP_THRESHOLD_X = 10f

    init { sortByPosition = true }

    override fun startPage(page: PDPage?) {
        super.startPage(page)
        page?.mediaBox?.let { box ->
            pageWidth = box.width
            pageHeight = box.height
        }
    }

    override fun processTextPosition(text: TextPosition) {
        val currentY = text.yDirAdj
        val currentH = text.heightDir

        if (lastY == null) {
            lastY = currentY
            lastHeight = currentH
        }

        val newLineByY = Math.abs(currentY - lastY!!) > currentH
        val newLineByHeight = Math.abs(currentH - (lastHeight ?: currentH)) > 1f

        if (newLineByY || newLineByHeight) {
            flushLine()
            lastY = currentY
            lastHeight = currentH
        }

        lineChars.add(text)
        lastHeight = currentH
    }

    override fun endPage(page: PDPage?) {
        flushLine()
        lineChars.clear()
        lastY = null
        lastHeight = null
        super.endPage(page)
    }

    private fun flushLine() {
        if (lineChars.isEmpty()) return

        val columns = groupCharsByColumn(lineChars)
        var columnIndex = 0

        for (group in columns) {
            if (group.isEmpty()) continue

            val sorted = group.sortedBy { it.xDirAdj }
            val text = sorted.joinToString("") { it.unicode }
            val chars = sorted.map {
                CharInfo(
                    char = it.unicode,
                    x = it.xDirAdj,
                    y = it.yDirAdj,
                    width = it.widthDirAdj,
                    height = it.heightDir,
                    pageWidth = pageWidth,
                    pageHeight = pageHeight
                )
            }

            val minX = sorted.minOf { it.xDirAdj }
            val minY = sorted.minOf { it.yDirAdj }
            val maxX = sorted.maxOf { it.xDirAdj + it.widthDirAdj }
            val maxH = sorted.maxOf { it.heightDir }

            lines.add(
                SearchLineInfo(
                    page = currentPageNo,
                    lineText = text,
                    //chars = chars,
                    x = minX,
                    y = minY,
                    width = maxX - minX,
                    height = maxH,
                    pageWidth = pageWidth,
                    pageHeight = pageHeight,
                    columnIndex = columnIndex
                )
            )
            columnIndex++
        }

        lineChars.clear()
    }

    // 글자 x좌표 기반 column 클러스터링
    private fun groupCharsByColumn(chars: List<TextPosition>): List<List<TextPosition>> {
        if (chars.isEmpty()) return emptyList()

        val sorted = chars.sortedBy { it.xDirAdj }
        val columns = mutableListOf<MutableList<TextPosition>>()
        var currentCol = mutableListOf<TextPosition>()
        currentCol.add(sorted.first())

        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val curr = sorted[i]
            val gap = curr.xDirAdj - (prev.xDirAdj + prev.widthDirAdj)
            if (gap > GAP_THRESHOLD_X) {
                columns.add(currentCol)
                currentCol = mutableListOf()
            }
            currentCol.add(curr)
        }
        columns.add(currentCol)

        return columns
    }
}
