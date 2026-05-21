package com.pels.mobile.api.data.dto.response

import com.google.gson.annotations.SerializedName

/**
 * Exam_Detail_M.do 응답 DTO.
 *
 * JSON 예시(일부):
 * - PRT_NO, TITL_NM, FRM_OVER_JSON, CHKPR_ID, CHKPR_FNM, PDF_PATH, PRCDOC_NO, DOC_TYP_CD, PRCDOC_TITL ...
 *
 * FRM_OVER_JSON 은 큰 문자열(JSON string)로 내려온다.
 */
data class PelsExamDetailMResponse(
    @SerializedName("PRT_NO")
    val prtNo: String? = null,

    @SerializedName("TITL_NM")
    val titlNm: String? = null,

    @SerializedName("FRM_OVER_JSON")
    val frmOverJson: String? = null,

    @SerializedName("CHKPR_ID")
    val chkprId: String? = null,

    @SerializedName("CHKPR_FNM")
    val chkprFnm: String? = null,

    @SerializedName("PDF_PATH")
    val pdfPath: String? = null,

    @SerializedName("PRCDOC_NO")
    val prcDocNo: String? = null,

    @SerializedName("DOC_TYP_CD")
    val docTypCd: String? = null,

    @SerializedName("PRCDOC_NM")
    val prcDocNm: String? = null,

    @SerializedName("PWPL_ID")
    val pwplId: String? = null,

    @SerializedName("CHCK_TITLE")
    val chckTitle: String? = null,

    @SerializedName("PRSTS_CFY_NM")
    val prstsCfyNm: String? = null,

    @SerializedName("FRM_CONS_JSON")
    val frmConsJson: String? = null,

    @SerializedName("FM_CHCK_STRT_DT")
    val fmChckStrtDt: String? = null,

    @SerializedName("FM_CHCK_END_DT")
    val fmChckEndDt: String? = null,

    @SerializedName("PRSTS_CFY")
    val prstsCfy: String? = null

)

