package com.pels.mobile.utils.camera.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object PelsImageResizeUtils {

    /**
     * 파일을 읽어 EXIF 회전을 반영하고, [options]의 최대 크기에 맞게 리사이즈한 JPEG 파일을 생성한다.
     *
     * @return 생성된 파일 (outputFile)
     */
    fun resizeJpeg(
        inputFile: File,
        outputFile: File,
        options: PelsImageResizeOptions,
    ): File {
        require(options.jpegQuality in 0..100) { "jpegQuality must be 0..100" }

        val info = PelsImageInfoUtils.readImageInfo(inputFile)
            ?: throw IllegalStateException("invalid image: ${inputFile.absolutePath}")

        val rotation = info.rotationDegrees
        val displayW = info.displayWidth
        val displayH = info.displayHeight

        val scaleW = options.maxWidth.toFloat() / displayW.toFloat()
        val scaleH = options.maxHeight.toFloat() / displayH.toFloat()
        val scale = minOf(1f, scaleW, scaleH)

        val targetW = max(1, (displayW * scale).toInt())
        val targetH = max(1, (displayH * scale).toInt())

        val inSampleSize = calculateInSampleSize(
            srcWidth = info.rawWidth,
            srcHeight = info.rawHeight,
            reqWidth = if (rotation == 90 || rotation == 270) targetH else targetW,
            reqHeight = if (rotation == 90 || rotation == 270) targetW else targetH,
        )

        val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        val decoded = BitmapFactory.decodeFile(inputFile.absolutePath, decodeOpts)
            ?: throw IllegalStateException("decode failed: ${inputFile.absolutePath}")

        val matrix = Matrix().apply {
            if (rotation != 0) postRotate(rotation.toFloat())
            val currentW = if (rotation == 90 || rotation == 270) decoded.height else decoded.width
            val currentH = if (rotation == 90 || rotation == 270) decoded.width else decoded.height
            val sx = targetW.toFloat() / currentW.toFloat()
            val sy = targetH.toFloat() / currentH.toFloat()
            postScale(sx, sy)
        }

        val transformed = Bitmap.createBitmap(
            decoded,
            0,
            0,
            decoded.width,
            decoded.height,
            matrix,
            true
        )
        if (transformed != decoded) decoded.recycle()

        outputFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        FileOutputStream(outputFile).use { out ->
            transformed.compress(Bitmap.CompressFormat.JPEG, options.jpegQuality, out)
        }
        transformed.recycle()

        runCatching {
            val exif = ExifInterface(outputFile.absolutePath)
            exif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString()
            )
            exif.saveAttributes()
        }

        return outputFile
    }

    private fun calculateInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        var inSampleSize = 1
        val halfHeight = srcHeight / 2
        val halfWidth = srcWidth / 2

        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
        return max(1, inSampleSize)
    }
}

