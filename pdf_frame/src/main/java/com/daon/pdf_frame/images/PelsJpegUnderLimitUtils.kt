package com.daon.pdf_frame.images

import android.graphics.Bitmap
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.core.graphics.scale

/**
 * JPEG를 **바이트 상한(기본 4MB)** 이하가 되도록 재인코딩하는 유틸.
 *
 * ## 사용 경우
 * 카메라 촬영/갤러리 선택 등으로 얻은 이미지를 앱 내부에 먼저 저장한 뒤, 서버 업로드 전에
 * **파일 용량만 추가로 제한(예: 4MB 이하)** 하고 싶을 때 사용한다.
 *
 * - 기존 흐름(회전 보정, 1차 리사이즈, JPEG 저장 등)을 유지한 채
 * - 저장 결과가 너무 큰 경우에만 “추가 압축(품질 조정 + 필요 시 다운스케일)”을 적용하는 용도다.
 *
 * ## 동작 방식(요약)
 * 1) 품질(quality)을 `startQuality`에서 `minQuality`까지 낮추며 바이트 상한 이하가 되는지 시도
 * 2) 그래도 초과하면 `absoluteMinQuality`까지 더 낮춰 시도(extended sweep)
 * 3) 여전히 초과하면 픽셀을 `downscaleFactor` 비율로 축소(여러 번) 후 1)~2) 재시도
 * 4) 최소 긴 변(`minLongEdgePx`) 또는 패스 제한에 도달해도 초과하면 마지막 보루로 더 강하게 축소하며 재시도
 *
 * ## 주의/제약
 * - 이 유틸은 **EXIF 메타를 유지/정규화하지 않는다.** (픽셀 데이터 기준으로만 재인코딩)
 * - 따라서 호출부에서 이미 EXIF 회전/미러 보정이 끝난 `Bitmap`을 넘기는 전제에 적합하게 구성
 * - `Bitmap`을 파일로 여러 번 인코딩하므로, 큰 이미지의 경우 비용이 크다(가능하면 IO 스레드에서 호출 권장).
 */
object PelsJpegUnderLimitUtils {

    /**
     * 기본 바이트 상한: **4MB**
     * - 이미지의 해상도/노이즈/디테일에 따라 같은 quality라도 결과 용량은 상이하게 변형될 수 있음.
     * - 이 상한을 만족시키기 위해 quality를 더 낮추거나 픽셀을 추가 축소 하기 위함. (옵션 조정은 가능함)
     */
    const val DEFAULT_MAX_BYTES: Long = 4L * 1024 * 1024

    /**
     * [bitmap]을 JPEG로 인코딩해 [outputFile]에 저장하되, 결과가 [maxBytes] 이하가 되도록 시도한다.
     *
     * - 호출부는 대개 “이미 한 번 JPEG로 저장된 파일”이 있을 텐데,
     *   이 함수는 **같은 Bitmap을 다시 인코딩**하여 바이트 상한을 맞추는 형태다.
     * - 실패(예외) 시 호출부에서 `runCatching { ... }` 등으로 보호하는 사용을 권장한다.
     * - 각 옵션은 조정 가능
     * @param bitmap 이미 회전/미러 보정 및 1차 리사이즈가 끝난 Bitmap을 권장
     * @param outputFile 결과 JPEG 파일(기존 파일 overwrite 가능)
     * @param maxBytes 목표 최대 바이트(기본 4MB)
     * @param startQuality 최초 시도 품질(0..100)
     * @param minQuality 품질 스윕 최소값(일반 스윕)
     * @param qualityStep 품질 감소 폭
     * @param downscaleFactor 품질만으로 줄지 않으면 픽셀을 줄이는 비율(0.5..0.99 권장)
     * @param minLongEdgePx 이 픽셀 이하로는(대체로) 추가 축소를 제한하려는 기준
     * @param absoluteMinQuality 최후 수단 품질 하한(extended sweep)
     * @param maxExtraDownscalePasses downscale 반복 횟수 상한(성능/품질 trade-off)
     */
    fun writeJpegUnderByteLimit(
        bitmap: Bitmap,
        outputFile: File,
        maxBytes: Long = DEFAULT_MAX_BYTES,
        startQuality: Int = 85,
        minQuality: Int = 52,
        qualityStep: Int = 5,
        downscaleFactor: Float = 0.88f,
        minLongEdgePx: Int = 320,
        absoluteMinQuality: Int = 12,
        maxExtraDownscalePasses: Int = 16,
    ) {

        /**
         * startQuality → minQuality 까지 낮추며 바이트 상한 만족을 빠르게 시도한다.
         * (상한을 만족하면 즉시 반환)
         */
        fun compressWithQualitySweep(b: Bitmap, q0: Int, qMin: Int): ByteArray {
            var q = q0.coerceIn(0, 100)
            val floor = qMin.coerceIn(0, q)
            val step = qualityStep.coerceAtLeast(1)
            var last: ByteArray? = null
            while (q >= floor) {
                val bytes = compressToBytes(b, q)
                last = bytes
                if (bytes.size.toLong() <= maxBytes) return bytes
                if (q == floor) break
                q = max(floor, q - step)
            }
            return last ?: compressToBytes(b, floor)
        }

        /**
         * 일반 스윕으로도 줄지 않을 때, absoluteMinQuality까지 더 낮추며(더 공격적으로) 시도한다.
         */
        fun compressWithExtendedSweep(b: Bitmap): ByteArray {
            var q = minQuality.coerceIn(0, 100)
            val floor = absoluteMinQuality.coerceIn(0, q)
            var last = compressToBytes(b, q)
            while (last.size.toLong() > maxBytes && q > floor) {
                q = max(floor, q - qualityStep)
                last = compressToBytes(b, q)
            }
            return last
        }

        var b: Bitmap = bitmap
        var pass = 0

        while (true) {
            var bytes = compressWithQualitySweep(b, startQuality, minQuality)
            if (bytes.size.toLong() <= maxBytes) {
                //Log.d("PelsJpegUnderLimitUtils", "compressWithQualitySweep :: $maxBytes")
                FileOutputStream(outputFile).use { it.write(bytes) }
                return
            }

            bytes = compressWithExtendedSweep(b)
            if (bytes.size.toLong() <= maxBytes) {
                //Log.d("PelsJpegUnderLimitUtils", "compressWithExtendedSweep :: $maxBytes")
                FileOutputStream(outputFile).use { it.write(bytes) }
                return
            }

            val longEdge = max(b.width, b.height)
            if (longEdge <= minLongEdgePx || pass >= maxExtraDownscalePasses) {
                // 마지막 보루: 96px까지 더 줄이며 재시도 (현재의 사항은 조정 가능함.)
                var bb = b
                var lastBytes = bytes
                while (lastBytes.size.toLong() > maxBytes && max(bb.width, bb.height) > 96) {
                    val nw = max(1, (bb.width * 0.82f).roundToInt())
                    val nh = max(1, (bb.height * 0.82f).roundToInt())
                    val scaled2 = bb.scale(nw, nh)
                    if (scaled2 != bb && bb != bitmap) bb.recycle()
                    bb = scaled2
                    lastBytes = compressWithQualitySweep(bb, startQuality, minQuality)
                    if (lastBytes.size.toLong() <= maxBytes) break
                    lastBytes = compressWithExtendedSweep(bb)
                }
                FileOutputStream(outputFile).use { it.write(lastBytes) }
                if (bb != bitmap) bb.recycle()
                return
            }

            // 품질만으로 상한을 맞추기 어려운 경우, 픽셀을 줄여 “정보량” 자체를 낮춘다.
            val factor = downscaleFactor.coerceIn(0.5f, 0.99f)
            val nw = max(1, (b.width * factor).roundToInt())
            val nh = max(1, (b.height * factor).roundToInt())
            val scaled = b.scale(nw, nh)
            if (scaled != b && b != bitmap) b.recycle()
            b = scaled
            pass++
        }
    }

    /**
     * Compress 공통 함수
     */
    fun compressToBytes(b: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream(b.width * b.height / 8 + 1024)
        if (!b.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(0, 100), baos)) {
            throw IllegalStateException("JPEG compress failed at quality=$quality")
        }
        return baos.toByteArray()
    }
}

