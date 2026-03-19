package com.pels.mobile.api.data.dto.response

import com.google.gson.annotations.SerializedName
import com.pels.mobile.datas.ExamItem

/**
 * Exam_Search_M.do 단일 Row 응답 DTO.
 *
 * 응답은 JSON 배열로 내려온다.
 */
data class PelsExamSearchMItemResponse(
    @SerializedName("PRT_NO")
    val prtNo: String? = null,

    @SerializedName("TST_UNQ_KY_VAL")
    val tstUnqKyVal: Long? = null,

    @SerializedName("PRCDOC_RVSN_NO")
    val prcDocRvsnNo: String? = null,

    @SerializedName("PRSTS_CFY_NM")
    val prstsCfyNm: String? = null,

    @SerializedName("CHKPR_ID")
    val chkprId: String? = null,

    @SerializedName("CHKPR_FNM")
    val chkprFnm: String? = null,

    @SerializedName("LISTNUM")
    val listnum: Long? = null,

    @SerializedName("PRCDOC_NO")
    val prcDocNo: String? = null,

    @SerializedName("PRCDOC_TITL")
    val prcDocTitl: String? = null,

    @SerializedName("CHCK_DT")
    val chckDt: String? = null,

    @SerializedName("TITL_NM")
    val titlNm: String? = null,

    @SerializedName("PRCDOC_UNQ_KY_VAL")
    val prcDocUnqKyVal: Long? = null,

    @SerializedName("CHCK_STRT_DT")
    val chckStrtDt: String? = null,

    @SerializedName("PRSTS_CFY")
    val prstsCfy: String? = null,

    @SerializedName("CHCK_END_DT")
    val chckEndDt: String? = null,

    @SerializedName("DOC_TYP_CD")
    val docTypCd: String? = null
)

fun PelsExamSearchMItemResponse.toExamItem(): ExamItem {
    return ExamItem(
        /* =========================
         * 절차서 / 문서 기본 정보
         * ========================= */
        PRCDOC_NO = prcDocNo,
        PRCDOC_NM = prcDocTitl,          // 제목을 문서명으로 매핑
        PRCDOC_RVSN_NO = prcDocRvsnNo,
        PRCDOC_TYP = null,
        PRCDOC_CFY = null,
        PRCDOC_CFY_NM = null,
        DOC_TYP = docTypCd,
        DOC_PART_NO = prtNo,
        FRM_UNQ_KY_VAL = null,
        TST_UNQ_KY_VAL = tstUnqKyVal,

        /* =========================
         * 시험 / 점검 정보
         * ========================= */
        TITL_NM = titlNm,
        PRSTS_CFY = prstsCfy,
        PRSTS_CFY_NM = prstsCfyNm,
        ATWT_RQST_YN = null,
        MNTRG_YN = null,
        LISTNUM = listnum?.toInt(),

        /* =========================
         * 점검 시간 정보
         * ========================= */
        CHCK_DT = chckDt,
        CHCK_STRT_DT = chckStrtDt,
        CHCK_END_DT = chckEndDt,

        /* =========================
         * 담당자 정보
         * ========================= */
        CHKPR_ID = chkprId,
        CHKPR_FNM = chkprFnm,
        CNMR_ID = null,
        CNMR_FNM = null,
        WRKOR_NO = null,

        /* =========================
         * 등록 / 시스템 정보
         * ========================= */
        RG_DT = null,
        FM_RG_DT = chckDt,   // 일단 점검일로 대체
        FNAME1 = null,

        /* =========================
         * 일부 Row 전용 필드
         * ========================= */
        REGPR_ID = null,
        REGPR_NM = null,

        /* =========================
         * 내부 상태
         * ========================= */
        STATUS = null
    )
}


fun List<PelsExamSearchMItemResponse>.toExamList(): List<ExamItem> {
    return this.map { item ->
        item.toExamItem()
    }
}