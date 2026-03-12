package com.procedure.mobile.data

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import kotlinx.coroutines.coroutineScope
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class PdfOCRParser(
    private val lifecycleOwner: LifecycleOwner,
    private val pdfFile: File
) {
    private val fileDescriptor: ParcelFileDescriptor =
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)

    private val renderer: PdfRenderer = PdfRenderer(fileDescriptor)
    var finishedPaserPage = MutableLiveData<Unit>()

    val pdfCount get() = renderer.pageCount

    suspend fun startParserPage(pageIndex: Int) = coroutineScope {
        val bitmap = renderPdfPage(pageIndex)
        Log.d("OCR", "=== page $pageIndex ===")
        // OCR을 suspend 구조로 실행
        recognizeTextSuspend(bitmap)
    }

    private fun renderPdfPage(index: Int): Bitmap {
        val page = renderer.openPage(index)
        lateinit var bitmap: Bitmap
        try {
            val scale = 10f // 고해상도 렌더링
            val width = (page.width * scale).toInt()
            val height = (page.height * scale).toInt()

            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

            page.render(
                bitmap,
                null,
                Matrix().apply { setScale(scale, scale) },
                PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
            )
        } finally {
            page.close()
        }

        return bitmap
    }

    // MLKit OCR을 suspend 로 감싸서 사용
    private suspend fun recognizeTextSuspend(bitmap: Bitmap): Unit =
        suspendCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            val recognizer =
                TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())

            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    for (block in visionText.textBlocks) {
                        val blockBox = block.boundingBox
                        val blockText = block.text
                        Log.d("OCR", "Block Text = $blockText  | box = $blockBox")

//                        for (line in block.lines) {
//                            val lineBox = line.boundingBox
//                            val lineText = line.text
//                            Log.d("OCR", " Line Text = $lineText | lineBox = $lineBox")
//
//                            for (elem in line.elements) {
//                                val wordBox = elem.boundingBox
//                                val wordText = elem.text
//                                Log.d("OCR", "   Word = $wordText | wordBox = $wordBox")
//                            }
//                        }
                    }

                    cont.resume(Unit)
                    finishedPaserPage.postValue(Unit)
                }
                .addOnFailureListener { e ->
                    Log.e("OCR", "OCR Error = ${e.message}")
                    cont.resume(Unit) // 실패해도 다음 페이지 진행
                    finishedPaserPage.postValue(Unit)
                }
        }

}