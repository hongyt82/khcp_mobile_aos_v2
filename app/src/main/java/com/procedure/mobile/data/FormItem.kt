package com.procedure.mobile.data

import org.apache.commons.text.StringEscapeUtils
import org.json.JSONObject

data class FormItem(
    val REGPR_ID: String,
    val FM_RG_DT: String,
    val DIVS_CD: String,
    val FRM_CFY: String,
    val PPCD: String,
    val FRM_CFY_NM: String,
    val FRM_UNQ_KY_VAL: Int,
    val FRM_NM: String,
    val ATFL_PHCL_NM: String,
    val REGPR_NM: String,
    val RG_DT: String,
    val OZD_FNAME1: String
)

fun parseJsonFormList(jsonData: String): List<FormItem> {
    val jsonObject = JSONObject(jsonData)

    val jsonArray = jsonObject.getJSONArray("etcFormList")

    val items = mutableListOf<FormItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = FormItem(
            REGPR_ID = jsonObject.optString("REGPR_ID"),
            FM_RG_DT = jsonObject.optString("FM_RG_DT"),
            DIVS_CD = jsonObject.optString("DIVS_CD"),
            FRM_CFY = jsonObject.optString("FRM_CFY"),
            PPCD = StringEscapeUtils.unescapeHtml4(jsonObject.optString("PPCD")),
            FRM_CFY_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FRM_CFY_NM")),
            FRM_UNQ_KY_VAL = jsonObject.getInt("FRM_UNQ_KY_VAL"),
            FRM_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FRM_NM")),
            ATFL_PHCL_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("ATFL_PHCL_NM")),
            REGPR_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("REGPR_NM")),
            RG_DT = jsonObject.optString("RG_DT"),
            OZD_FNAME1 = jsonObject.optString("OZD_FNAME1"),
        )
        items.add(item)
    }

    return items
}