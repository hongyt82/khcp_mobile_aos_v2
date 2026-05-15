package com.pels.mobile.api.data.dto.response

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken

/**
 * Exam_EtcFileList_M.do 단일 Row 응답 DTO.
 *
 * - PWPL_ID: 발전소 코드
 * - CHCK_SNO: 시험 고유키 (이후 시험상세조회 API로 PDF/JSON 다운로드에 사용)
 */
data class PelsExamEtcFileListMItemResponse(
    @SerializedName("PWPL_ID")
    val pwplId: String? = null,
    @SerializedName("CHCK_SNO")
    val chckSno: Long? = null
)

/**
 * 서버가 JSON 배열 또는 단일 객체로 내려줄 수 있어 둘 다 처리한다.
 */
fun parseExamEtcFileListMResponseJson(json: String): List<PelsExamEtcFileListMItemResponse> {
    val trimmed = json.trim()
    if (trimmed.isEmpty()) return emptyList()
    val gson = Gson()
    return when {
        trimmed.startsWith("[") -> {
            val type = object : TypeToken<List<PelsExamEtcFileListMItemResponse>>() {}.type
            gson.fromJson<List<PelsExamEtcFileListMItemResponse>>(trimmed, type) ?: emptyList()
        }
        trimmed.startsWith("{") -> listOf(
            gson.fromJson(trimmed, PelsExamEtcFileListMItemResponse::class.java)
        )
        else -> emptyList()
    }
}
