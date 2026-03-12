package com.procedure.mobile.data

import org.json.JSONObject
import java.io.Serializable

data class CheckFormTypeItem(
    val PRCDOC_NM: String,
    val REGPR_ID: String,
    val PRCDOC_RVSN_NO: String,
    val ATFL_CNT: Int,
    val ATFL_PHCL_NM: String,
    val LISTNUM: Int,
    val REGPR_NM: String,
    val PRCDOC_CFY: String,
    val PRCDOC_NO: String,
    val FM_RG_DT: String,
    val PRCDOC_UNQ_KY_VAL: Int,
    val FRM_UNQ_KY_VAL: Int,
    val DOC_TYP: String,
    val ATCT_NM: String,
    val PRCDOC_CFY_NM: String,
    val RG_DT: String
) : Serializable

fun parseCheckFormTypeList(jsonData: String): List<CheckFormTypeItem> {
    val jsonObject = JSONObject(jsonData)

    val jsonArray = jsonObject.getJSONArray("formList")

    val items = mutableListOf<CheckFormTypeItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = CheckFormTypeItem(
            PRCDOC_NM = jsonObject.optString("PRCDOC_NM"),
            REGPR_ID = jsonObject.optString("REGPR_ID"),
            PRCDOC_RVSN_NO = jsonObject.optString("PRCDOC_RVSN_NO"),
            ATFL_CNT = jsonObject.optInt("ATFL_CNT"),
            ATFL_PHCL_NM = jsonObject.optString("ATFL_PHCL_NM"),
            LISTNUM = jsonObject.optInt("LISTNUM"),
            REGPR_NM = jsonObject.optString("REGPR_NM"),
            PRCDOC_CFY = jsonObject.optString("PRCDOC_CFY"),
            PRCDOC_NO = jsonObject.optString("PRCDOC_NO"),
            FM_RG_DT = jsonObject.optString("FM_RG_DT"),
            PRCDOC_UNQ_KY_VAL = jsonObject.optInt("PRCDOC_UNQ_KY_VAL"),
            FRM_UNQ_KY_VAL = jsonObject.optInt("FRM_UNQ_KY_VAL"),
            DOC_TYP = jsonObject.optString("DOC_TYP"),
            ATCT_NM = jsonObject.optString("ATCT_NM"),
            PRCDOC_CFY_NM = jsonObject.optString("PRCDOC_CFY_NM"),
            RG_DT = jsonObject.optString("RG_DT")
        )
        items.add(item)
    }

    return items
}