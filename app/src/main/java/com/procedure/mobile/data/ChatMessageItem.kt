package com.procedure.mobile.data

import org.apache.commons.text.StringEscapeUtils
import org.json.JSONObject

data class ChatMessageItem(
    val REGPR_ID: String,
    val TST_UNQ_KY_VAL: Int,
    val FRM_CFY: String,
    val MSG_CTT: String,
    val RELTN_SCTN_NM: String,
    val REGPR_NM: String,
    val RG_DT: String
)

fun parseJsonChatMessages(jsonData: String): List<ChatMessageItem> {
    val jsonObject = JSONObject(jsonData)
    val jsonArray = jsonObject.getJSONArray("MessageList")

    val items = mutableListOf<ChatMessageItem>()

    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        val item = ChatMessageItem(
            REGPR_ID = jsonObject.optString("REGPR_ID"),
            TST_UNQ_KY_VAL = jsonObject.optInt("TST_UNQ_KY_VAL"),
            FRM_CFY = StringEscapeUtils.unescapeHtml4(jsonObject.optString("FRM_CFY")),
            MSG_CTT = StringEscapeUtils.unescapeHtml4(jsonObject.optString("MSG_CTT")),
            RELTN_SCTN_NM = StringEscapeUtils.unescapeHtml4(jsonObject.optString("RELTN_SCTN_NM")),
            REGPR_NM = jsonObject.optString("REGPR_NM"),
            RG_DT = jsonObject.optString("RG_DT")
        )

        items.add(item)
    }

    return items
}