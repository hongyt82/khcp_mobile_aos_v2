package com.pels.mobile.frame.camera.image

/**
 * 촬영된 이미지 파일의 메타 정보.
 *
 * - rawWidth/rawHeight: 파일 자체 픽셀 크기 (회전 미반영)
 * - rotationDegrees: EXIF 회전값(0/90/180/270)
 * - displayWidth/displayHeight: 회전 반영 후 "표시 기준" 크기
 */
data class PelsImageInfo(
    val rawWidth: Int,
    val rawHeight: Int,
    val rotationDegrees: Int,
    val displayWidth: Int,
    val displayHeight: Int,
)

