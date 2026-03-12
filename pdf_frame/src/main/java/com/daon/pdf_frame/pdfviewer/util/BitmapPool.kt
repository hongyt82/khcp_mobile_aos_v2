package com.daon.pdf_frame.pdfviewer.util

import android.graphics.Bitmap
import java.util.LinkedList

class BitmapPool(
    private val maxPoolSizeProvider: () -> Int = { (Runtime.getRuntime().maxMemory() / (1024 * 20)).toInt() }
) {
    private val pool = LinkedList<Bitmap>()

    fun getBitmap(width: Int, height: Int, config: Bitmap.Config = Bitmap.Config.ARGB_8888): Bitmap {
        synchronized(pool) {
            val iterator = pool.iterator()
            while (iterator.hasNext()) {
                val bitmap = iterator.next()
                if (!bitmap.isRecycled && bitmap.width == width && bitmap.height == height && bitmap.config == config) {
                    iterator.remove()
                    return bitmap
                }
            }
        }
        return Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), config)
    }

    fun recycleBitmap(bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            synchronized(pool) {
                if (pool.size < maxPoolSizeProvider()) {
                    pool.add(bitmap)
                } else {
                    bitmap.recycle()
                }
            }
        }
    }

    fun clear() {
        synchronized(pool) {
            pool.forEach { it.recycle() }
            pool.clear()
        }
    }
}