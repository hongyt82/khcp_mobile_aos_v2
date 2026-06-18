package com.daon.pdf_frame.pdfviewer


import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import android.util.Size
import com.daon.pdf_frame.pdfviewer.util.BitmapCache
import com.daon.pdf_frame.pdfviewer.util.BitmapOrientationUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import androidx.core.graphics.createBitmap

class PdfRendererCore private constructor(
    private val pdfRenderer: PdfRenderer, private val cache: BitmapCache,
    // PDFBox 기준 페이지별 Rotate (0,90,180,270) null 이면 보정 없음
    private val pageRotations: IntArray?
) {

    companion object {
        private const val LOG_TAG = "PdfRendererCore"
        private const val PREFETCH_DISTANCE = 1

        fun create(
            fd: ParcelFileDescriptor, pageRotations: IntArray? = null
        ): PdfRendererCore {
            return PdfRendererCore(
                PdfRenderer(fd), BitmapCache(64), // 64MB
                pageRotations
            )
        }
    }

    private val renderJobs = ConcurrentHashMap<Int, Job>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** PdfRenderer 는 동시에 한 페이지만 open 가능 — 모든 open/render 를 직렬화 */
    private val rendererMutex = Mutex()

    fun pageCount(): Int = pdfRenderer.pageCount

    fun cancel(page: Int) {
        renderJobs.remove(page)?.cancel()
    }

    fun destroy() {
        renderJobs.values.forEach { it.cancel() }
        renderJobs.clear()
        scope.cancel()
        cache.clear()
        runCatching { pdfRenderer.close() }
    }

    fun requestBitmap(
        page: Int, width: Int, callback: (Bitmap?) -> Unit
    ) {
        if (width <= 0) {
            scope.launch(Dispatchers.Main) { callback(null) }
            return
        }
        if (page !in 0 until pageCount()) {
            scope.launch(Dispatchers.Main) { callback(null) }
            return
        }

        val key = cacheKey(page, width)

        cache.get(key)?.let {
            callback(it)
            return
        }

        cancel(page)

        renderJobs[page] = scope.launch {
            try {
                cache.get(key)?.let {
                    withContext(Dispatchers.Main) { callback(it) }
                    return@launch
                }

                val bmp = rendererMutex.withLock {
                    if (!isActive) return@withLock null
                    cache.get(key) ?: renderPageLocked(page, width)
                }

                withContext(Dispatchers.Main) { callback(bmp) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(LOG_TAG, "requestBitmap failed page=$page width=$width", e)
                withContext(Dispatchers.Main) { callback(null) }
            } finally {
                renderJobs.remove(page)
            }
        }
    }

    /**
     * 레이아웃용: PDF 원본 페이지 크기(포인트) => 렌더 캐시와 분리
     */
    fun getPageDimensionsAsync(pageNo: Int, callback: (Size) -> Unit) {
        if (pageNo !in 0 until pageCount()) {
            callback(Size(1, 1))
            return
        }
        scope.launch {
            val size = withPdfPage(pageNo) { Size(it.width, it.height) } ?: Size(1, 1)
            withContext(Dispatchers.Main) { callback(size) }
        }
    }

    private suspend fun <T> withPdfPage(pageNo: Int, block: (PdfRenderer.Page) -> T): T? {
        if (pageNo !in 0 until pageCount()) return null
        return rendererMutex.withLock {
            try {
                pdfRenderer.openPage(pageNo).use(block)
            } catch (e: Exception) {
                Log.w(LOG_TAG, "withPdfPage failed page=$pageNo", e)
                null
            }
        }
    }

    /**
     * Prefetch 시 Lock 을 걸 상황과 아닐경우의 사항을 분리하여 처리
     */
    fun schedulePrefetch(currentPage: Int, width: Int, height: Int, direction: Int) {
        if (width <= 0) return
        scope.launch {
            delay(100)
            if (!isActive) return@launch
            val count = pageCount()
            val range = (currentPage - PREFETCH_DISTANCE)..(currentPage + PREFETCH_DISTANCE)
            for (pageNo in range) {
                if (pageNo !in 0 until count) continue
                if (cache.get(cacheKey(pageNo, width)) != null) continue
                if (renderJobs.containsKey(pageNo)) continue
                try {
                    rendererMutex.withLock {
                        if (!isActive) return@withLock
                        if (cache.get(cacheKey(pageNo, width)) != null) return@withLock
                        renderPageLocked(pageNo, width)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // prefetch 실패는 무시 (본 렌더 경로에서 재시도)
                }
            }
        }
    }

    private fun cacheKey(page: Int, width: Int): String = "p${page}_w$width"

    private fun renderPageLocked(page: Int, width: Int): Bitmap? {
        val pdfPage = pdfRenderer.openPage(page)
        try {
            val pageWidth = max(1, pdfPage.width)
            val height = max(1, width * pdfPage.height / pageWidth)
            val bmp = createBitmap(width, height)
            pdfPage.render(
                bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
            )
            val oriented = applyPageOrientationFix(bmp, page)
            cache.put(cacheKey(page, width), oriented)
            return oriented
        } finally {
            pdfPage.close()
        }
    }

    /**
     * PDF Rotate 180 페이지가 Android PdfRenderer 에서 거꾸로 나오는 경우 보정.
     * rotation 0,90,270 페이지는 변경하지 않는다.
     */
    private fun applyPageOrientationFix(bitmap: Bitmap, page: Int): Bitmap {
        val rotation = pageRotations?.getOrNull(page) ?: return bitmap
        if (rotation != 180) return bitmap

        Log.d(LOG_TAG, "applyPageOrientationFix: page=$page rotation=180")
        val fixed = BitmapOrientationUtils.rotateBitmap180(bitmap)
        if (fixed !== bitmap) bitmap.recycle()
        return fixed
    }
}
