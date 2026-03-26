package com.pels.mobile.api.data.dto.response

/**
 * FileUpload.do 응답.
 *
 * 문서 기준 응답 필드:
 * - FILE_PATH: 업로드된 파일 경로
 */
data class PelsFileUploadResponse(
    val FILE_PATH: String? = null
)

