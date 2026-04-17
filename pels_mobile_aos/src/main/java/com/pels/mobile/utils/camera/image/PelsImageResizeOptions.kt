package com.pels.mobile.utils.camera.image

/**
 * 업로드 전 이미지 리사이즈/압축 옵션.
 *
 * - maxWidth/maxHeight: "표시 기준"(EXIF 회전 반영)으로 최대 크기 제한
 * - jpegQuality: 0..100, 우선 적용 품질
 * - maxOutputBytes: 설정 시 해당 바이트 수 이하가 되도록 품질을 낮추고, 필요하면 픽셀을 추가 축소
 * - enabled: false면 원본 그대로 업로드(컨트롤러 레벨에서 리사이즈 스킵)
 */
data class PelsImageResizeOptions(
    val enabled: Boolean = false,
    val maxWidth: Int = 1280,
    val maxHeight: Int = 1280,
    val jpegQuality: Int = 85,
    val maxOutputBytes: Long? = null,
    val minJpegQuality: Int = 50,
    val qualityStep: Int = 5,
    /** 품질만으로 [maxOutputBytes]를 만족하지 못할 때 한 번에 곱하는 축소 비율 */
    val downscaleFactor: Float = 0.88f,
    /** [downscaleFactor] 적용 반복 상한 */
    val maxExtraDownscalePasses: Int = 16,
    /** 긴 변이 이 픽셀 이하로는 더 줄이지 않음(그 전에 최저 품질로 맞춤 시도) */
    val minLongEdgePx: Int = 320,
    /** [minLongEdgePx] 도달 후에도 용량 초과 시 허용할 JPEG 품질 하한 */
    val absoluteMinJpegQuality: Int = 12,
) {
    init {
        require(jpegQuality in 0..100) { "jpegQuality must be 0..100" }
        require(minJpegQuality in 0..100) { "minJpegQuality must be 0..100" }
        require(absoluteMinJpegQuality in 0..100) { "absoluteMinJpegQuality must be 0..100" }
        require(minJpegQuality <= jpegQuality) { "minJpegQuality must be <= jpegQuality" }
        require(absoluteMinJpegQuality <= minJpegQuality) {
            "absoluteMinJpegQuality must be <= minJpegQuality"
        }
        require(maxOutputBytes == null || maxOutputBytes > 0L) { "maxOutputBytes must be null or > 0" }
        require(qualityStep >= 1) { "qualityStep must be >= 1" }
        require(downscaleFactor in 0.5f..0.99f) { "downscaleFactor should be in (0.5, 0.99]" }
        require(maxExtraDownscalePasses >= 0)
        require(minLongEdgePx >= 64)
    }

    companion object {
        /** 서버 업로드 등에서 흔히 쓰는 4MB 상한 */
        const val DEFAULT_UPLOAD_MAX_BYTES: Long = 4L * 1024 * 1024

        /**
         * 서버 업로드용 기본 프리셋: EXIF 회전은 픽셀에 반영 후 정규(0)로 저장, 용량은 [maxOutputBytes] 이하로 맞춤.
         */
        fun forServerUpload(
            maxWidth: Int = 2048,
            maxHeight: Int = 2048,
            jpegQuality: Int = 88,
            maxOutputBytes: Long = DEFAULT_UPLOAD_MAX_BYTES,
        ): PelsImageResizeOptions = PelsImageResizeOptions(
            enabled = true,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            jpegQuality = jpegQuality,
            maxOutputBytes = maxOutputBytes,
            minJpegQuality = 52,
            qualityStep = 5,
            downscaleFactor = 0.88f,
            maxExtraDownscalePasses = 16,
            minLongEdgePx = 320,
            absoluteMinJpegQuality = 12,
        )
    }
}
