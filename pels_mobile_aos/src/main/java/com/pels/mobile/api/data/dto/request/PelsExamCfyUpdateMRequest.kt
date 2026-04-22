package com.pels.mobile.api.data.dto.request

/**
 * Exam_CFY_Update_M.do 요청 DTO.
 *
 * - request:
 *   - CHCK_SNO: 시험 고유키
 *   - PRSTS_CFY: 진행 상태 (R/F/C)
 */
data class PelsExamCfyUpdateMRequest(
    val chckSno: Long,
    val pwplId: String,
    val prstsCfy: PelsPrstsCfy
)

