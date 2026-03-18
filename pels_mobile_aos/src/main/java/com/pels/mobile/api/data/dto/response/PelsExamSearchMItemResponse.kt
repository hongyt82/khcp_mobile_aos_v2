package com.pels.mobile.api.data.dto.response

import com.google.gson.annotations.SerializedName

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