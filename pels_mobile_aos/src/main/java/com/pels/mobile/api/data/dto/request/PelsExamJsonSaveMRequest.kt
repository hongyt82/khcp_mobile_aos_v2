package com.pels.mobile.api.data.dto.request

/**
 * Exam_JsonSave_M.do 요청 DTO.
 *
 * - request:
 *   - TST_UNQ_KY_VAL: 시험고유키 (필수)
 *   - FRM_OVER_JSON: 시험 JSON (필수)
 */
data class PelsExamJsonSaveMRequest(
    val tstUnqKyVal: Long,
    val frmOverJson: String
)

