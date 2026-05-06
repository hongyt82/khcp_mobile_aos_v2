package com.daon.pdf_frame.data

import android.content.Context
import android.util.Log
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/*
 * 1. pdf에서 문자를 추출해서 라인별로 정렬 후 파일로 저장 (추출 파일이 존재하면 생략)
 * 2. 검색 시 위의 파일을 읽어서 검색 결과 라인 추출
 * 3. 검색 종료 시 추출한 검색 결과를 메모리에서 삭제
 */
class PdfTextLineManager {
    val eventExtractorComplated = MutableLiveData<Unit>()
    val eventSearched = MutableLiveData<Unit>()

    val listSearchResult: MutableList<SearchLineInfo> = mutableListOf()
    var curSearchResultNum: Int = 0

    private var pdfTextLineFilePath: String? = null

    /*
    1. pdf파일에 매칭하는 textLine.xml 파일을 찾는다.
    2. 만약 매칭된 textLine.xml 파일이 없으면 pdf파일에서 문자를 추출한다.
    3. 추출 완료 되면 textLien.xml 파일을 저장하고 완료이벤트를 보낸다.
     */

    fun extractTextPdfFile(context: Context, pdfFile: File, documentDir: File?=null){
        val indexFile = buildIndexFile(context, pdfFile, documentDir)
        pdfTextLineFilePath = indexFile.absolutePath
        if (indexFile.exists()) {
            eventExtractorComplated.postValue(Unit)
            return
        }

        Thread {
            val extractor = PdfTextExtractor(context)
            Log.w("WORD", "extract start")

            val lines = extractor.extractLinesAndChars(pdfFile)
            saveBinary(indexFile, lines)

            Log.w("WORD", "extract end size=${lines.size}")
            eventExtractorComplated.postValue(Unit)
        }.start()
    }

    private fun buildIndexFile(context: Context, pdfFile: File, documentDir: File?=null): File {
        if (documentDir==null) {
            val pdfKey = pdfFile.absolutePath.hashCode().toString()
            val dir = File(context.filesDir, "textLine/$pdfKey")
            dir.mkdirs()
            return File(dir, "search_index.bin")
        }
        return File(documentDir, "search_index.bin")
    }


    private fun saveBinary(file: File, list: List<SearchLineInfo>) {
        file.parentFile?.mkdirs()

        DataOutputStream(
            BufferedOutputStream(FileOutputStream(file))
        ).use { out ->
            out.writeInt(list.size)
            for (l in list) {
                out.writeInt(l.page)
                out.writeUTF(l.lineText)
                out.writeFloat(l.x)
                out.writeFloat(l.y)
                out.writeFloat(l.width)
                out.writeFloat(l.height)
                out.writeFloat(l.pageWidth)
                out.writeFloat(l.pageHeight)
                out.writeInt(l.columnIndex)
                out.writeInt(l.paragraphIndex)
            }
        }
    }

    private fun searchInBinary(
        file: File,
        keyword: String,
        onMatch: (SearchLineInfo) -> Unit
    ) {
        if (!file.exists()) return

        val normalizedKeyword =
            keyword.replace(Regex("[\\s\\p{Cntrl}]+"), "")

        DataInputStream(
            BufferedInputStream(FileInputStream(file))
        ).use { input ->
            val size = input.readInt()
            repeat(size) {
                val page = input.readInt()
                val text = input.readUTF()
                val x = input.readFloat()
                val y = input.readFloat()
                val width = input.readFloat()
                val height = input.readFloat()
                val pageWidth = input.readFloat()
                val pageHeight = input.readFloat()
                val columnIndex = input.readInt()
                val paragraphIndex = input.readInt()

                val normalizedText =
                    text.replace(Regex("[\\s\\p{Cntrl}]+"), "")

                if (normalizedText.contains(normalizedKeyword)) {
                    onMatch(
                        SearchLineInfo(
                            page, text,
                            x, y, width, height,
                            pageWidth, pageHeight,
                            columnIndex, paragraphIndex
                        )
                    )
                }
            }
        }
    }

    fun doSearchLineBinaryAsync(
        searchText: String,
        scope: CoroutineScope
    ) {
        scope.launch(Dispatchers.IO) {
            doSearchLineBinary(searchText)
        }
    }

    fun doSearchLineBinary(searchText: String) {
        if (searchText.isBlank()) return
        if (pdfTextLineFilePath.isNullOrEmpty()) return

        listSearchResult.clear()
        curSearchResultNum = 0

        val indexFile = File(pdfTextLineFilePath!!)

        searchInBinary(indexFile, searchText) { match ->
            listSearchResult.add(match)   // 🔥 결과만 메모리에 저장
        }

        eventSearched.postValue(Unit)
    }

    fun previousSearchResult():Int{
        curSearchResultNum--
        if (curSearchResultNum < 0) {
            curSearchResultNum = 0
        }
        return curSearchResultNum
    }

    fun nextSearchResult():Int{
        curSearchResultNum++
        if (curSearchResultNum >= listSearchResult.size) {
            curSearchResultNum = listSearchResult.size - 1
        }
        return curSearchResultNum
    }

    fun clearSearchResult() {
        listSearchResult.clear()
        curSearchResultNum = 0
    }
}