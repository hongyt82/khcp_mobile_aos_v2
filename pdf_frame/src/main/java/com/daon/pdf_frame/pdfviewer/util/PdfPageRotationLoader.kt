package com.daon.pdf_frame.pdfviewer.util

import android.content.Context
import android.net.Uri
import android.util.Log
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import java.io.InputStream

/**
 * PDFBox으로 페이지별 Rotate 메타데이터(0,90,180,270)를 읽는다.
 * Android PdfRenderer 렌더 보정에 사용한다.
 */
object PdfPageRotationLoader {

    private const val LOG_TAG = "PdfPageRotationLoader"

    fun loadFromFile(context: Context, file: File): IntArray? {
        if (!file.exists()) return null
        return loadFromStream(context) { PDDocument.load(file) }
    }

    fun loadFromUri(context: Context, uri: Uri): IntArray? {
        return loadFromStream(context) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                PDDocument.load(input)
            } ?: throw IllegalStateException("Cannot open uri: $uri")
        }
    }

    private inline fun loadFromStream(
        context: Context,
        loader: () -> PDDocument
    ): IntArray? {
        ensurePdfBoxReady(context)
        return try {
            loader().use { doc ->
                IntArray(doc.numberOfPages) { index ->
                    normalizeRotation(doc.getPage(index).rotation)
                }
            }
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Failed to load page rotations", e)
            null
        }
    }

    private fun ensurePdfBoxReady(context: Context) {
        if (!PDFBoxResourceLoader.isReady()) {
            PDFBoxResourceLoader.init(context.applicationContext)
        }
    }

    private fun normalizeRotation(rotation: Int): Int = (rotation % 360 + 360) % 360
}
