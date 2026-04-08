package com.pels.mobile.api.data.dto.request

import com.squareup.moshi.Json

/**
 * Exam_JsonSave_M.do 요청 DTO.
 *
 * - request:
 *   - CHCK_SNO: 시험고유키 (필수)
 *   - FRM_OVER_JSON: 시험 JSON (필수)
 */
data class PelsExamJsonSaveMRequest(
    val chckSno: Long,
    val frmOverJson: String
)

