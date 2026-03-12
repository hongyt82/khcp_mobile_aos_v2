package com.procedure.mobile.data

import org.apache.commons.text.StringEscapeUtils
import org.json.JSONObject
import java.io.Serializable

data class DocItem(
    val PRCDOC_NM: String,
    val REGPR_ID: String,
    val TST_UNQ_KY_VAL: Int,
    val UNQ_KY_VAL: Int,
    val PRSTS_CFY_NM: String,
    val CHKPR_ID: String,
    val CHKPR_FNM: String,
    val CNMR_ID: String,
    val CNMR_FNM: String,
    val ATWT_ID: String,
    val ATWT_FNM: String,
    val ATWT_RQST_YN: String,
    val REGPR_NM: String,
    val WRKOR_NO: String,
    val PRCDOC_NO: String,
    val PRCDOC_CFY: String,
    val CHCK_DT: String,
    val TITL_NM: String,
    val FM_RG_DT: String,
    val FRM_UNQ_KY_VAL: Int,
    val CHCK_STRT_DT: String,
    val ATWT_PPL_CNT: Int,
    val ATCT_NM: String,
    val ATCT_CFY: String,
    val PRSTS_CFY: String,
    val CHCK_END_DT: String,
    val JOB_FNAME1: String,
    val OZD_FNAME1: String,
    val FNAME1: String?,
    val FNAME2: String?,
    val FNAME3: String?,
    val FNAME4: String?,
    val FNAME5: String?,
    val RG_DT: String,
    val DOC_TYP: String,
    val DOC_PART_NO: String
) : Serializable

fun parseJsonDocList(jsonData: String): List<DocItem> {
    val jsonObject = JSONObject(jsonData)

    val jsonArray = jsonObject.getJSONArray("examList")

    val items = mutableListOf<DocItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = DocItem(
            PRCDOC_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("PRCDOC_NM")),
            REGPR_ID = StringEscapeUtils.unescapeHtml4(jsonObject.optString("REGPR_ID")),
            TST_UNQ_KY_VAL = jsonObject.getInt("TST_UNQ_KY_VAL"),
            PRSTS_CFY_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("PRSTS_CFY_NM")),
            CHKPR_FNM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("CHKPR_FNM")),
            ATWT_RQST_YN = StringEscapeUtils.unescapeHtml4(jsonObject.optString("ATWT_RQST_YN")),
            REGPR_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("REGPR_NM")),
            WRKOR_NO = StringEscapeUtils.unescapeHtml4(jsonObject.optString("WRKOR_NO")),
            PRCDOC_NO = StringEscapeUtils.unescapeHtml4(jsonObject.optString("PRCDOC_NO")),
            PRCDOC_CFY = StringEscapeUtils.unescapeHtml4(jsonObject.optString("PRCDOC_CFY")),
            CHCK_DT = StringEscapeUtils.unescapeHtml4(jsonObject.optString("CHCK_DT")),
            TITL_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("TITL_NM")),
            FM_RG_DT = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FM_RG_DT")),
            FRM_UNQ_KY_VAL = jsonObject.getInt("FRM_UNQ_KY_VAL"),
            CHCK_STRT_DT = StringEscapeUtils.unescapeHtml4(jsonObject.optString("CHCK_STRT_DT")),
            ATWT_PPL_CNT = jsonObject.optInt("ATWT_PPL_CNT"),
            ATCT_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("ATCT_NM")),
            PRSTS_CFY = StringEscapeUtils.unescapeHtml4(jsonObject.optString("PRSTS_CFY")),
            CHCK_END_DT = StringEscapeUtils.unescapeHtml4(jsonObject.optString("CHCK_END_DT")),
            OZD_FNAME1 = StringEscapeUtils.unescapeHtml4(jsonObject.optString("OZD_FNAME1")),
            FNAME1 = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FNAME1")),
            FNAME2 = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FNAME2")),
            FNAME3 = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FNAME3")),
            FNAME4 = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FNAME4")),
            FNAME5 = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FNAME5")),
            RG_DT = StringEscapeUtils.unescapeHtml4(jsonObject.optString("RG_DT")),
            ATCT_CFY = StringEscapeUtils.unescapeHtml4(jsonObject.optString("ATCT_CFY")),
            JOB_FNAME1 = StringEscapeUtils.unescapeHtml4(jsonObject.optString("JOB_FNAME1")),
            UNQ_KY_VAL = jsonObject.optInt("UNQ_KY_VAL"),
            DOC_TYP = StringEscapeUtils.unescapeHtml4(jsonObject.optString("DOC_TYP")),
            DOC_PART_NO = StringEscapeUtils.unescapeHtml4(jsonObject.optString("DOC_PART_NO")),
            CHKPR_ID = StringEscapeUtils.unescapeHtml4(jsonObject.optString("CHKPR_ID")),
            CNMR_ID = StringEscapeUtils.unescapeHtml4(jsonObject.optString("CNMR_ID")),
            CNMR_FNM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("CNMR_FNM")),
            ATWT_ID = StringEscapeUtils.unescapeHtml4(jsonObject.optString("ATWT_ID")),
            ATWT_FNM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("ATWT_FNM")),
        )
        items.add(item)
    }

    return items
}