package com.pels.mobile.utils.camera.image

import android.graphics.BitmapFactory
import androidx.exifinterface.media.ExifInterface
import java.io.File

object PelsImageInfoUtils {

    /**
     * 이미지 파일의 width/height를 메모리 부담 없이 읽고(EXIF 회전 반영 포함) 반환한다.
     */
    fun readImageInfo(file: File): PelsImageInfo? {
        if (!file.exists() || file.length() <= 0) return null

        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        val rawW = opts.outWidth
        val rawH = opts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        val rotation = runCatching {
            val exif = ExifInterface(file.absolutePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_UNDEFINED
            )
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)

        val (displayW, displayH) =
            if (rotation == 90 || rotation == 270) rawH to rawW else rawW to rawH

        return PelsImageInfo(
            rawWidth = rawW,
            rawHeight = rawH,
            rotationDegrees = rotation,
            displayWidth = displayW,
            displayHeight = displayH
        )
    }
}

