package com.daon.pdf_frame.pdfviewer.util

import android.graphics.Bitmap
import android.util.LruCache
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

class BitmapCache(maxSizeMb: Int) {

    private val maxBytes = maxSizeMb * 1024 * 1024

    private val strongCache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    private val weakCache = ConcurrentHashMap<String, WeakReference<Bitmap>>()

    @Synchronized
    fun put(key: String, bitmap: Bitmap) {
        strongCache.put(key, bitmap)
        weakCache[key] = WeakReference(bitmap)
    }

    @Synchronized
    fun get(key: String): Bitmap? {
        strongCache.get(key)?.let { return it }
        return weakCache[key]?.get()?.also {
            strongCache.put(key, it)
        }
    }

    @Synchronized
    fun remove(key: String) {
        strongCache.remove(key)
        weakCache.remove(key)
    }

    @Synchronized
    fun clear() {
        strongCache.evictAll()
        weakCache.clear()
    }
}

enum class BitmapState {
    EMPTY,      // 요청 없음
    LOADING,    // 렌더 중
    READY,      // 사용 가능
    RECYCLED,   // 명시적 제거
    ERROR       // 실패
}