package com.pels.mobile.api.data.dto.response

import com.google.gson.annotations.SerializedName
import com.pels.mobile.datas.ExamItem

/**
 * Exam_Search_M.do 단일 Row 응답 DTO.
 *
 * 응답은 JSON 배열로 내려온다.
 */
data class PelsExamSearchMItemResponse(
    @SerializedName("PRCDOC_NM")
    val prcDocTitl: String? = null,
    @SerializedName("PRCDOC_RVSN_NO")
    val prcDocRvsnNo: String? = null,
    @SerializedName("PRCDOC_SNO")
    val prcDocSno: Long? = null,
    @SerializedName("PRCDOC_NO")
    val prcDocNo: String? = null,

    @SerializedName("PRT_NO")
    val prtNo: String? = null,


    @SerializedName("CHKPR_ID")
    val chkprId: String? = null,
    @SerializedName("CHKPR_FNM")
    val chkprFnm: String? = null,

    @SerializedName("CHCK_TITL")
    val chckTitl: String? = null,
    @SerializedName("CHCK_DT")
    val chckDt: String? = null,
    @SerializedName("CHCK_SNO")
    val chckSno: Long,
    @SerializedName("FM_CHCK_STRT_DT")
    val fmChckStrtDt: String? = null,
    @SerializedName("CHCK_STRT_DT")
    val chckStrtDt: String? = null,
    @SerializedName("CHCK_END_DT")
    val chckEndDt: String? = null,

    @SerializedName("LISTNUM")
    val listnum: Long? = null,

    @SerializedName("PRSTS_CFY_NM")
    val prstsCfyNm: String? = null,
    @SerializedName("PRSTS_CFY")
    val prstsCfy: String? = null,

    @SerializedName("DOC_TYP_CD")
    val docTypCd: String? = null,

    @SerializedName("PWPL_ID")
    val pwplId: String? = null,

    @SerializedName("FM_RG_DT")
    val fmRgDt: String? = null,

    @SerializedName("FRM_NM")
    val frmNm: String? = null
)

fun PelsExamSearchMItemResponse.toExamItem(): ExamItem {
    return ExamItem(
        /* =========================
         * 절차서 / 문서 기본 정보
         * ========================= */
        PRCDOC_NO = prcDocNo,
        PRCDOC_NM = prcDocTitl,          // 제목을 문서명으로 매핑
        PRCDOC_RVSN_NO = prcDocRvsnNo,
        PRCDOC_SNO = prcDocSno,

        PRT_NO = prtNo,
        DOC_TYP_CD = docTypCd,

        /* =========================
         * 시험 / 점검 정보
         * ========================= */
        CHCK_TITL = chckTitl,
        CHCK_DT = chckDt,
        CHCK_SNO = chckSno,

        LISTNUM = listnum,

        PRSTS_CFY_NM = prstsCfyNm,
        PRSTS_CFY = prstsCfy,

        /* =========================
         * 점검 시간 정보
         * ========================= */
        FM_CHCK_STRT_DT = chckDt,
        CHCK_STRT_DT = chckStrtDt,
        CHCK_END_DT = chckEndDt,

        /* =========================
         * 담당자 정보
         * ========================= */
        CHKPR_ID = chkprId,
        CHKPR_FNM = chkprFnm,

        PWPL_ID = pwplId,
        FM_RG_DT = fmRgDt
    )
}


fun List<PelsExamSearchMItemResponse>.toExamList(): List<ExamItem> {
    return this.map { item ->
        item.toExamItem()
    }
}