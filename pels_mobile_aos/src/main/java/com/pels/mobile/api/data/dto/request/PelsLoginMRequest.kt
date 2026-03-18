package com.pels.mobile.api.data.dto.request

/**
 * Login_M.do 요청 모델
 *
 * - 이미지 기준 요청: USER_ID 쿼리 파라미터
 */
data class PelsLoginMRequest(
    val userId: String
)