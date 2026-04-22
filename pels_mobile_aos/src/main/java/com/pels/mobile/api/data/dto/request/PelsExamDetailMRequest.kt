package com.pels.mobile.api.data.dto.request

/**
 * Exam_Detail_M.do 요청 DTO.
 *
 * - request: CHCK_SNO query param
 */
data class PelsExamDetailMRequest(
    val chckSno: Long,
    val pwplId: String
)
