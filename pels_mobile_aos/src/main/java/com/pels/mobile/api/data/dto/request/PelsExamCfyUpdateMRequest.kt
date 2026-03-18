package com.pels.mobile.api.data.dto.request

/**
 * Exam_CFY_Update_M.do 요청 DTO.
 *
 * - request:
 *   - TST_UNQ_KY_VAL: 시험 고유키
 *   - PRSTS_CFY: 진행 상태 (R/F/C)
 */
data class PelsExamCfyUpdateMRequest(
    val tstUnqKyVal: Long,
    val prstsCfy: PelsPrstsCfy
)

