package com.procedure.mobile.data

import org.json.JSONObject

data class EtcJobFormDetail(
    val WRK_TRGT_NM: String,
    val REGPR_ID: String,
    val FM_MTNG_DY: String,
    val PPCD: String,
    val PRCDOC_RVSN_NO: String,
    val MTNG_TITL: String,
    val MTNG_PLC_NM: String,
    val FRM_NM: String,
    val MTNG_HSMPR_ID: String,
    val HOGI: String,
    val ATFL_PHCL_NM: String,
    val REGPR_NM: String,
    val WRKOR_NO: String,
    val UNQ_KY_VAL: Int,
    val PRCDOC_NO: String,
    val FM_RG_DT: String,
    val FRM_CFY: String,
    val WRK_NM: String,
    val MTNG_DY: String,
    val WRK_SCTN_NM: String,
    val RG_DT: String
)

fun parsePjbData(jsonData: String): EtcJobFormDetail {
    val jsonObject = JSONObject(jsonData)
    val jsonObject2 = jsonObject.getJSONObject("EtcJobFormDetail")

    return EtcJobFormDetail(
        WRK_TRGT_NM = jsonObject2.optString("WRK_TRGT_NM"),
        REGPR_ID = jsonObject2.optString("REGPR_ID"),
        FM_MTNG_DY = jsonObject2.optString("FM_MTNG_DY"),
        PPCD = jsonObject2.optString("PPCD"),
        PRCDOC_RVSN_NO = jsonObject2.optString("PRCDOC_RVSN_NO"),
        MTNG_TITL = jsonObject2.optString("MTNG_TITL"),
        MTNG_PLC_NM = jsonObject2.optString("MTNG_PLC_NM"),
        FRM_NM = jsonObject2.optString("FRM_NM"),
        MTNG_HSMPR_ID = jsonObject2.optString("MTNG_HSMPR_ID"),
        HOGI = jsonObject2.optString("HOGI"),
        ATFL_PHCL_NM = jsonObject2.optString("ATFL_PHCL_NM"),
        REGPR_NM = jsonObject2.optString("REGPR_NM"),
        WRKOR_NO = jsonObject2.optString("WRKOR_NO"),
        UNQ_KY_VAL = jsonObject2.optInt("UNQ_KY_VAL"),
        PRCDOC_NO = jsonObject2.optString("PRCDOC_NO"),
        FM_RG_DT = jsonObject2.optString("FM_RG_DT"),
        FRM_CFY = jsonObject2.optString("FRM_CFY"),
        WRK_NM = jsonObject2.optString("WRK_NM"),
        MTNG_DY = jsonObject2.optString("MTNG_DY"),
        WRK_SCTN_NM = jsonObject2.optString("WRK_SCTN_NM"),
        RG_DT = jsonObject2.optString("RG_DT")
    )
}