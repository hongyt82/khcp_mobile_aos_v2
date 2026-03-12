package com.daon.pdf_frame.pdfviewer.util

import android.graphics.Bitmap
import java.util.*

class CommonUtils {

    companion object {
        const val MAX_CACHED_PDFS = 9
    }

    object BitmapPool {
        private val pool = LinkedList<Bitmap>()
        private val maxPoolSize: Int
            get() = calculateMaxPoolSize()

        private val inUseBitmaps = Collections.synchronizedSet(mutableSetOf<Bitmap>())

        private fun calculateMaxPoolSize(): Int {
            val maxMemory = Runtime.getRuntime().maxMemory() / 1024 // KB
            return (maxMemory / (1024 * 20)).toInt() // 약 5% 힙
        }

        fun getBitmap(
            width: Int,
            height: Int,
            config: Bitmap.Config = Bitmap.Config.ARGB_8888
        ): Bitmap {
            synchronized(pool) {
                val iterator = pool.iterator()
                while (iterator.hasNext()) {
                    val bitmap = iterator.next()
                    if (!bitmap.isRecycled && bitmap.width == width && bitmap.height == height && bitmap.config == config) {
                        iterator.remove()
                        inUseBitmaps.add(bitmap)
                        return bitmap
                    }
                }
            }
            val bitmap = Bitmap.createBitmap(width, height, config)
            inUseBitmaps.add(bitmap)
            return bitmap
        }

        fun recycleBitmap(bitmap: Bitmap) {
            if (bitmap.isRecycled) return

            synchronized(pool) {
                inUseBitmaps.remove(bitmap)
                if (pool.size < maxPoolSize) {
                    pool.add(bitmap)
                } else {
                    bitmap.recycle()
                }
            }
        }

        fun recycleAllInUse() {
            synchronized(pool) {
                val iterator = inUseBitmaps.iterator()
                while (iterator.hasNext()) {
                    val bmp = iterator.next()
                    if (!bmp.isRecycled) {
                        bmp.recycle()
                    }
                    iterator.remove()
                }
            }
        }
    }
}