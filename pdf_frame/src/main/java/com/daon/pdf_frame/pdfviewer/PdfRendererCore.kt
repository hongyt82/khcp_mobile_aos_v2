package com.daon.pdf_frame.pdfviewer


import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Size
import com.daon.pdf_frame.pdfviewer.util.BitmapCache
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap

class PdfRendererCore private constructor(
    private val pdfRenderer: PdfRenderer,
    private val cache: BitmapCache
) {

    companion object {
        fun create(fd: ParcelFileDescriptor): PdfRendererCore {
            return PdfRendererCore(
                PdfRenderer(fd),
                BitmapCache(64) // 64MB
            )
        }
    }

    private val renderJobs = ConcurrentHashMap<Int, Job>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun pageCount(): Int = pdfRenderer.pageCount

    fun cancel(page: Int) {
        renderJobs.remove(page)?.cancel()
    }

//    fun clear() {
//        renderJobs.values.forEach { it.cancel() }
//        cache.clear()
//        pdfRenderer.close()
//    }

    fun destroy() {
        // 1. 모든 렌더 Job 중단
        renderJobs.values.forEach { it.cancel() }
        renderJobs.clear()

        // 2. CoroutineScope 완전 종료
        scope.cancel()

        // 3. Bitmap 전부 제거
        cache.clear()

        // 4. PdfRenderer 닫기
        runCatching { pdfRenderer.close() }
    }

    fun requestBitmap(
        page: Int,
        width: Int,
        callback: (Bitmap?) -> Unit
    ) {
        val key = "p$page"

        cache.get(key)?.let {
            callback(it)
            return
        }

        cancel(page)

        renderJobs[page] = scope.launch {
            try {
                val pdfPage = pdfRenderer.openPage(page)
                val height = (width * pdfPage.height / pdfPage.width)
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                pdfPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                pdfPage.close()
                cache.put(key, bmp)
                withContext(Dispatchers.Main) { callback(bmp) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { callback(null) }
            }
        }
    }

    fun getPageDimensionsAsync(pageNo: Int, callback: (Size) -> Unit) {
        val key = "p$pageNo"

        cache.get(key)?.let {
            callback(Size(it.width, it.height))
            return
        }

        scope.launch {
            val size = withPdfPage(pageNo) { Size(it.width, it.height) } ?: Size(1,1)
            withContext(Dispatchers.Main) { callback(size) }
        }
    }

    private suspend fun <T> withPdfPage(pageNo: Int, block: (PdfRenderer.Page) -> T): T? =
        withContext(Dispatchers.IO) {
            try {
                pdfRenderer.openPage(pageNo).use(block)
            } catch (_: Exception) { null }
        }

    fun schedulePrefetch(currentPage: Int, width: Int, height: Int, direction: Int) {
//        prefetchJob?.cancel()
//        prefetchJob = scope.launch {
//            delay(100)
//            val range = when(direction) {
//                1 -> (currentPage+1)..(currentPage+prefetchDistance)
//                -1 -> (currentPage-prefetchDistance) until currentPage
//                else -> (currentPage-prefetchDistance)..(currentPage+prefetchDistance)
//            }
//            range.filter { it in 0 until getPageCount() }.forEach { pageNo ->
//                if (!cacheManager.pageExistsInCache(pageNo)) {
//                    val size = pageDimensionCache[pageNo] ?: Size(width, height)
//                    val aspectRatio = size.width.toFloat()/size.height.toFloat()
//                    val h = (width / aspectRatio).toInt()
//                    scope.launch { renderPageAwait(pageNo, width, h) }
//                }
//            }
//        }
    }
}
