package com.pels.mobile.utils.camera.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object PelsImageResizeUtils {

    /**
     * 파일을 읽어 EXIF 회전을 반영하고, [options]의 최대 크기에 맞게 리사이즈한 JPEG 파일을 생성한다.
     *
     * 출력 파일의 EXIF orientation은 [ExifInterface.ORIENTATION_NORMAL] 로 맞춘다(회전 값 0에 해당).
     *
     * [options.maxOutputBytes]가 설정된 경우, 우선 [jpegQuality]에서 [minJpegQuality]까지 낮추며
     * 한도 이하가 되도록 시도하고, 불가하면 픽셀을 [downscaleFactor]만큼 반복 축소한 뒤 다시 시도한다.
     *
     * @return 생성된 파일 (outputFile)
     */
    fun resizeJpeg(
        inputFile: File,
        outputFile: File,
        options: PelsImageResizeOptions,
    ): File {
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

        var bitmap = Bitmap.createBitmap(
            decoded,
            0,
            0,
            decoded.width,
            decoded.height,
            matrix,
            true
        )
        if (bitmap != decoded) decoded.recycle()

        outputFile.parentFile?.let { if (!it.exists()) it.mkdirs() }

        val maxBytes = options.maxOutputBytes
        if (maxBytes == null) {
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, options.jpegQuality, out)
            }
            bitmap.recycle()
        } else {
            encodeUnderByteLimit(bitmap, outputFile, options, maxBytes)
        }

        normalizeOutputExif(outputFile)
        return outputFile
    }

    /**
     * [inputFile]을 서버 업로드용으로 한 번에 가공해 [outputFile]에 쓴다.
     * [PelsImageResizeOptions.forServerUpload] 프리셋과 동일한 정책.
     */
    fun resizeJpegForServerUpload(
        inputFile: File,
        outputFile: File,
        options: PelsImageResizeOptions = PelsImageResizeOptions.forServerUpload(),
    ): File = resizeJpeg(inputFile, outputFile, options)

    /**
     * [bitmap] 소유권: 성공/실패와 관계없이 이 함수가 [bitmap]을 recycle 한다.
     */
    private fun encodeUnderByteLimit(
        initial: Bitmap,
        outputFile: File,
        options: PelsImageResizeOptions,
        maxBytes: Long,
    ) {
        var bitmap = initial
        var pass = 0
        while (true) {
            var bytes = compressWithQualitySweep(bitmap, options, maxBytes)
            if (bytes.size <= maxBytes) {
                FileOutputStream(outputFile).use { it.write(bytes) }
                bitmap.recycle()
                return
            }

            bytes = compressWithExtendedQualitySweep(bitmap, options, maxBytes)
            if (bytes.size <= maxBytes) {
                FileOutputStream(outputFile).use { it.write(bytes) }
                bitmap.recycle()
                return
            }

            val longEdge = max(bitmap.width, bitmap.height)
            if (longEdge <= options.minLongEdgePx || pass >= options.maxExtraDownscalePasses) {
                var b = bitmap
                var lastBytes = bytes
                // 패스/최소 긴 변 한도에 도달했는데도 초과면, 긴 변이 극소(96px)까지 추가 축소 후 재인코딩
                while (lastBytes.size > maxBytes && max(b.width, b.height) > 96) {
                    val nw = max(1, (b.width * 0.82f).roundToInt())
                    val nh = max(1, (b.height * 0.82f).roundToInt())
                    val scaled2 = Bitmap.createScaledBitmap(b, nw, nh, true)
                    if (scaled2 != b) b.recycle()
                    b = scaled2
                    lastBytes = compressWithQualitySweep(b, options, maxBytes)
                    if (lastBytes.size <= maxBytes) break
                    lastBytes = compressWithExtendedQualitySweep(b, options, maxBytes)
                }
                FileOutputStream(outputFile).use { it.write(lastBytes) }
                b.recycle()
                return
            }

            val factor = options.downscaleFactor.coerceIn(0.5f, 0.99f)
            val nw = max(1, (bitmap.width * factor).roundToInt())
            val nh = max(1, (bitmap.height * factor).roundToInt())
            val scaled = Bitmap.createScaledBitmap(bitmap, nw, nh, true)
            if (scaled != bitmap) bitmap.recycle()
            bitmap = scaled
            pass++
        }
    }

    private fun compressWithQualitySweep(
        bitmap: Bitmap,
        options: PelsImageResizeOptions,
        maxBytes: Long,
    ): ByteArray {
        var q = options.jpegQuality.coerceIn(0, 100)
        val minQ = options.minJpegQuality.coerceIn(0, q)
        val step = options.qualityStep.coerceAtLeast(1)
        var last: ByteArray? = null
        while (q >= minQ) {
            val bytes = compressToBytes(bitmap, q)
            last = bytes
            if (bytes.size <= maxBytes) return bytes
            if (q == minQ) break
            q = max(minQ, q - step)
        }
        return last ?: compressToBytes(bitmap, minQ)
    }

    private fun compressWithExtendedQualitySweep(
        bitmap: Bitmap,
        options: PelsImageResizeOptions,
        maxBytes: Long,
    ): ByteArray {
        var q = options.minJpegQuality.coerceIn(0, 100)
        val floor = options.absoluteMinJpegQuality.coerceIn(0, q)
        var last = compressToBytes(bitmap, q)
        while (last.size > maxBytes && q > floor) {
            q = max(floor, q - options.qualityStep)
            last = compressToBytes(bitmap, q)
        }
        return last
    }

    private fun compressToBytes(bitmap: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream(bitmap.width * bitmap.height / 8 + 1024)
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(0, 100), baos)) {
            throw IllegalStateException("JPEG compress failed at quality=$quality")
        }
        return baos.toByteArray()
    }

    private fun normalizeOutputExif(outputFile: File) {
        runCatching {
            val exif = ExifInterface(outputFile.absolutePath)
            exif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString()
            )
            exif.saveAttributes()
        }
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
