package com.procedure.mobile.data

import org.json.JSONObject
import java.io.Serializable

data class OutcomeHistoryItem(
    val FM_RG_DT: String,
    val AGMST_VAL: String
) : java.io.Serializable

data class OutcomeItem(
    val REGPR_ID: String,
    val TST_UNQ_KY_VAL: Int,
    val RMK_NM: String,
    val TH1_ITM_NM: String,
    val REGPR_NM: String,
    val UNQ_KY_VAL: Int,
    val FM_RG_DT: String,
    val OZD_FNAME1: String,
    val CHCK_YN: String,
    val FRM_UNQ_KY_VAL: Int,
    val CHCK_YN_NM: String,
    val FNAME1: String?,
    val FNAME2: String?,
    val UNQ_ID: String,
    val RG_DT: String
) : Serializable

fun parseJsonOutcomeHistoryList(jsonData: String): List<OutcomeHistoryItem> {
    val jsonObject = JSONObject(jsonData)

    val jsonArray = jsonObject.getJSONArray("OutcomeItemHistoryList")

    val items = mutableListOf<OutcomeHistoryItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = OutcomeHistoryItem(
            FM_RG_DT = jsonObject.optString("FM_RG_DT"),
            AGMST_VAL = jsonObject.optString("AGMST_VAL"),
        )
        items.add(item)
    }

    return items
}

fun parseJsonOutcomeList(jsonData: String): List<OutcomeItem> {
    val jsonObject = JSONObject(jsonData)

    val jsonArray = jsonObject.getJSONArray("OutcomeItemList")

    val items = mutableListOf<OutcomeItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = OutcomeItem(
            REGPR_ID = jsonObject.optString("REGPR_ID"),
            TST_UNQ_KY_VAL = jsonObject.optInt("TST_UNQ_KY_VAL"),
            RMK_NM = jsonObject.optString("RMK_NM"),
            TH1_ITM_NM = jsonObject.optString("TH1_ITM_NM"),
            REGPR_NM = jsonObject.optString("REGPR_NM"),
            UNQ_KY_VAL = jsonObject.optInt("UNQ_KY_VAL"),
            FM_RG_DT = jsonObject.optString("FM_RG_DT"),
            OZD_FNAME1 = jsonObject.optString("OZD_FNAME1"),
            CHCK_YN = jsonObject.optString("CHCK_YN"),
            FRM_UNQ_KY_VAL = jsonObject.optInt("FRM_UNQ_KY_VAL"),
            CHCK_YN_NM = jsonObject.optString("CHCK_YN_NM"),
            FNAME1 = jsonObject.optString("FNAME1"),
            FNAME2 = jsonObject.optString("FNAME2"),
            UNQ_ID = jsonObject.optString("UNQ_ID"),
            RG_DT = jsonObject.optString("RG_DT"),
        )

        items.add(item)
    }

    return items
}