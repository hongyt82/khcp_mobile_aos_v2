package com.procedure.mobile.data

import org.json.JSONObject
import java.io.Serializable

data class WordsItem(
    val PRCDOC_NM: String,
    val REGPR_ID: String,
    val DIVS_CD: String,
    val PPCD: String,
    val PRCDOC_RVSN_NO: String,
    val WRGD_CTT: String,
    val LISTNUM: Int,
    val DOC_PART_NO: String,
    val REGPR_NM: String,
    val RRD_CFY: String,
    val PRCDOC_CFY: String,
    val PRCDOC_NO: String,
    val FM_RG_DT: String,
    val PRCDOC_UNQ_KY_VAL: Int,
    val DOC_TYP: String,
    val ATCT_NM: String,
    val RG_DT: String,
): Serializable

fun parseJsonWordsList(jsonData: String): List<WordsItem> {
    val jsonObject = JSONObject(jsonData)
    val jsonArray = jsonObject.getJSONArray("wordsList")

    val items = mutableListOf<WordsItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = WordsItem(
            PRCDOC_NM = jsonObject.optString("PRCDOC_NM"),
            REGPR_ID = jsonObject.optString("REGPR_ID"),
            DIVS_CD = jsonObject.optString("DIVS_CD"),
            PPCD = jsonObject.optString("PPCD"),
            PRCDOC_RVSN_NO = jsonObject.optString("PRCDOC_RVSN_NO"),
            WRGD_CTT = jsonObject.optString("WRGD_CTT"),
            LISTNUM = jsonObject.optInt("LISTNUM"),
            DOC_PART_NO = jsonObject.optString("DOC_PART_NO"),
            REGPR_NM = jsonObject.optString("REGPR_NM"),
            RRD_CFY = jsonObject.optString("RRD_CFY"),
            PRCDOC_CFY = jsonObject.optString("PRCDOC_CFY"),
            PRCDOC_NO = jsonObject.optString("PRCDOC_NO"),
            FM_RG_DT = jsonObject.optString("FM_RG_DT"),
            PRCDOC_UNQ_KY_VAL = jsonObject.optInt("PRCDOC_UNQ_KY_VAL"),
            DOC_TYP = jsonObject.optString("DOC_TYP"),
            ATCT_NM = jsonObject.optString("ATCT_NM"),
            RG_DT = jsonObject.optString("RG_DT"),
        )
        items.add(item)
    }

    return items
}