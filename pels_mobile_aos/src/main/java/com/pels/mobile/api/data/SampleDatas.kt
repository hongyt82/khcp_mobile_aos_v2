package com.pels.mobile.api.data

/**
 * [PelsApiService] 견본용 DTO. 실제 API 스펙에 맞게 클래스/패키지를 교체해 사용한다.
 */

/** GET 예시: 단건·목록 응답 */
data class SampleItem(
    val id: Int,
    val name: String,
    val type: String?
)

/** POST 예시용 요청 모델 */
data class SamplePostRequest(
    val name: String,
    val value: String? = null
)

/** POST 예시: 응답 */
data class SamplePostResponse(
    val success: Boolean,
    val id: Int? = null,
    val message: String? = null
)
