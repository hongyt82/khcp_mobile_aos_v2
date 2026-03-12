package com.procedure.mobile.data

import org.apache.commons.text.StringEscapeUtils
import org.json.JSONObject

data class FormNoteItem(
    val REGPR_ID: String,
    val TITL_NM: String,
    val FM_RG_DT: String,
    val DIVS_CD: String,
    val FRM_CFY: String,
    val PPCD: String,
    val FRM_CFY_NM: String,
    val FRM_UNQ_KY_VAL: Int,
    val UNQ_KY_VAL: Int,
    val FRM_NM: String,
    val REGPR_NM: String,
    val RG_DT: String,
    val OZD_FNAME1: String,
    val PDF_FNAME1: String
)

fun parseJsonFormNoteList(jsonData: String): List<FormNoteItem> {
    val jsonObject = JSONObject(jsonData)

    val jsonArray = jsonObject.getJSONArray("etcOutcomeList")

    val items = mutableListOf<FormNoteItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = FormNoteItem(
            REGPR_ID = jsonObject.optString("REGPR_ID"),
            TITL_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("TITL_NM")),
            FM_RG_DT = jsonObject.optString("FM_RG_DT"),
            DIVS_CD = jsonObject.optString("DIVS_CD"),
            FRM_CFY = jsonObject.optString("FRM_CFY"),
            PPCD = jsonObject.optString("PPCD"),
            FRM_CFY_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FRM_CFY_NM")),
            FRM_UNQ_KY_VAL = jsonObject.getInt("FRM_UNQ_KY_VAL"),
            FRM_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FRM_NM")),
            REGPR_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("REGPR_NM")),
            RG_DT = jsonObject.optString("RG_DT"),
            OZD_FNAME1 = jsonObject.optString("OZD_FNAME1"),
            PDF_FNAME1 = jsonObject.optString("PDF_FNAME1"),
            UNQ_KY_VAL = jsonObject.optInt("UNQ_KY_VAL"),
        )
        items.add(item)
    }

    return items
}