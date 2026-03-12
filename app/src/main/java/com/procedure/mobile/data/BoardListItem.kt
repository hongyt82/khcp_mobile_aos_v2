package com.procedure.mobile.data

import org.json.JSONObject
import java.io.Serializable

data class BoardListItem(
    val GRUP_CFY_CD: String,
    val BLBR_TITL_NM: String,
    val BLBR_UNQ_KY_VAL: Int,
    val MDF_DT: String,
    val FIRST_INPPR_ID: String,
    val FIRST_INPT_DT: String,
    val BLBR_CTT: String,
    val FIRST_INPPR_NM: String,
    val UPDR_ID: String,
    val LISTNUM: Int,
    val FM_MDF_DT: String,
    val UPDR_NM: String
) : Serializable

fun parseBoardList(jsonData: String): List<BoardListItem> {
    val jsonObject = JSONObject(jsonData)
    val jsonArray = jsonObject.getJSONArray("boardList")

    val items = mutableListOf<BoardListItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = BoardListItem(
            GRUP_CFY_CD = jsonObject.optString("GRUP_CFY_CD"),
            BLBR_TITL_NM = jsonObject.optString("BLBR_TITL_NM"),
            BLBR_UNQ_KY_VAL = jsonObject.optInt("BLBR_UNQ_KY_VAL"),
            MDF_DT = jsonObject.optString("MDF_DT"),
            FIRST_INPPR_ID = jsonObject.optString("FIRST_INPPR_ID"),
            FIRST_INPT_DT = jsonObject.optString("FIRST_INPT_DT"),
            BLBR_CTT = jsonObject.optString("BLBR_CTT"),
            FIRST_INPPR_NM = jsonObject.optString("FIRST_INPPR_NM"),
            UPDR_ID = jsonObject.optString("UPDR_ID"),
            LISTNUM = jsonObject.optInt("LISTNUM"),
            FM_MDF_DT = jsonObject.optString("FM_MDF_DT"),
            UPDR_NM = jsonObject.optString("UPDR_NM")
        )
        items.add(item)
    }

    return items
}