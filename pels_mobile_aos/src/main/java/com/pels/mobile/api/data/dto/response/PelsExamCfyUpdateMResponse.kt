package com.pels.mobile.api.data.dto.response

import com.google.gson.annotations.SerializedName

/**
 * Exam_CFY_Update_M.do 응답 DTO.
 *
 * 응답 메시지 명세:
 * - callMethod: 메소드명 (예: Exam_CFY_Update)
 * - resultMsg: 결과메시지
 * - resultCd: 결과코드 (true/false)
 */
data class PelsExamCfyUpdateMResponse(
    @SerializedName("callMethod")
    val callMethod: String? = null,

    @SerializedName("resultMsg")
    val resultMsg: String? = null,

    @SerializedName("resultCd")
    val resultCd: Boolean? = null
)

