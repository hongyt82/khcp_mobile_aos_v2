package com.pels.mobile.utils.camera.image

/**
 * 업로드 전 이미지 리사이즈/압축 옵션.
 *
 * - maxWidth/maxHeight: "표시 기준"(EXIF 회전 반영)으로 최대 크기 제한
 * - jpegQuality: 0..100
 * - enabled: false면 원본 그대로 업로드
 */
data class PelsImageResizeOptions(
    val enabled: Boolean = false,
    val maxWidth: Int = 1280,
    val maxHeight: Int = 1280,
    val jpegQuality: Int = 85,
)

