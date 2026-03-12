package com.procedure.mobile.data

import org.json.JSONObject
import java.io.Serializable

data class SignItem(
    val APLPR_NM: String,
    val APLPR_ID: String,
    val SIGN_DATA1: String,
    val SIGN_DATA2: String,
    val SIGN_DATA3: String,
    val SIGN_DATA4: String,
    val SIGN_DATA5: String,
    val SIGN_DATA6: String,
    val SIGN_DATA7: String,
    val SIGN_DATA8: String,
    val SIGN_DATA9: String,
    val SIGN_DATA10: String,
    val OZR_SIGN: String) : Serializable

fun parseSignList(jsonData:String): List<SignItem> {
    val jsonObject = JSONObject(jsonData)

    val jsonArray = jsonObject.getJSONArray("signList")

    val items = mutableListOf<SignItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = SignItem(
            APLPR_NM = jsonObject.optString("APLPR_NM"),
            APLPR_ID = jsonObject.optString("APLPR_ID"),
            SIGN_DATA1 = jsonObject.optString("SIGN_DATA1"),
            SIGN_DATA2 = jsonObject.optString("SIGN_DATA2"),
            SIGN_DATA3 = jsonObject.optString("SIGN_DATA3"),
            SIGN_DATA4 = jsonObject.optString("SIGN_DATA4"),
            SIGN_DATA5 = jsonObject.optString("SIGN_DATA5"),
            SIGN_DATA6 = jsonObject.optString("SIGN_DATA6"),
            SIGN_DATA7 = jsonObject.optString("SIGN_DATA7"),
            SIGN_DATA8 = jsonObject.optString("SIGN_DATA8"),
            SIGN_DATA9 = jsonObject.optString("SIGN_DATA9"),
            SIGN_DATA10 = jsonObject.optString("SIGN_DATA10"),
            OZR_SIGN = jsonObject.optString("OZR_SIGN"),
        )


        items.add(item)
    }

    return items
}