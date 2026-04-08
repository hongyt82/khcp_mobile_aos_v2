package com.pels.mobile.utils.camera.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.File

/**
 * 이미지 디코딩 + EXIF 회전 보정 공용 유틸.
 */
object PelsImageDecodeUtils {

    /**
     * 로컬 파일을 Bitmap으로 디코딩하고 EXIF 회전을 반영한다.
     */
    fun decodeBitmapFileWithExifRotation(file: File): Bitmap? =
        runCatching {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
            val exif = ExifInterface(file.absolutePath)
            rotateBitmapByExif(bitmap, exif)
        }.getOrNull()

    /**
     * 이미지 바이트를 Bitmap으로 디코딩하고 EXIF 회전을 반영한다.
     */
    fun decodeBitmapWithExifRotation(bytes: ByteArray): Bitmap? {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val exif = runCatching { ExifInterface(ByteArrayInputStream(bytes)) }.getOrNull() ?: return bitmap
        return rotateBitmapByExif(bitmap, exif)
    }

    /**
     * EXIF orientation 값을 기준으로 Bitmap 회전을 보정한다.
     */
    fun rotateBitmapByExif(bitmap: Bitmap, exif: ExifInterface): Bitmap {
        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
        val degree = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degree == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degree) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
