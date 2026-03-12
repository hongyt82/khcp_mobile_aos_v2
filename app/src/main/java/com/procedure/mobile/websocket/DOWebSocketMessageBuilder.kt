package com.procedure.mobile.apiTest.websocket

import org.json.JSONObject

/**
 * DO 전용 WebSocket 전송 메시지 빌더.
 *
 * - WebSocketSender와는 별도로, 전송할 JSON payload를 유형별로 생성하는 책임만 가진다.
 * - 문자열/JSONObject 포맷을 한 곳에 모아두어, 프로토콜 변경 시 수정 범위를 줄인다.
 *
 * 1단계에서는 현재 사용 중인 네 가지 유형만 지원:
 * - request
 * - broadcast movePage
 * - broadcast setForm
 * - chat
 */
class DOWebSocketMessageBuilder {

    fun buildRequest(roomId: String): String =
        """
            {
                "roomId": "$roomId",
                "type": "request"
            }
        """.trimIndent()

    fun buildBroadcastMovePage(roomId: String, page: Int): String =
        """
            {
                "roomId": "$roomId",
                "type": "broadcast",
                "value": {
                    "event": "movePage",
                    "page": "$page"
                }
            }
        """.trimIndent()

    /**
     * @param ctrlType 컨트롤 타입 구분값 (예: checkbox, text, calendar). 서버 로그 및 수신 측에서 어떤 type으로 전송되었는지 식별용.
     */
    fun buildBroadcastSetForm(
        roomId: String,
        formId: String,
        value: String,
        page: Int,
        ctrlType: String = "",
    ): String {
        val valueObj = JSONObject()
            .put("event", "setForm")
            .put("formId", formId)
            .put("value", value)
            .put("page", page)
        if (ctrlType.isNotBlank()) {
            valueObj.put("type", ctrlType)
        }

        val msg = JSONObject()
            .put("roomId", roomId)
            .put("type", "broadcast")
            .put("value", valueObj)

        return msg.toString()
    }

    fun buildChat(
        roomId: String,
        senderDept: String?,
        senderId: String?,
        senderName: String?,
        message: String,
        createdAt: String,
    ): String =
        """
            {
                "roomId": "$roomId",
                "type": "chat",
                "value": {
                    "senderDept": ${senderDept?.let { "\"$it\"" } ?: "null"},
                    "senderId": ${senderId?.let { "\"$it\"" } ?: "null"},
                    "senderName": ${senderName?.let { "\"$it\"" } ?: "null"},
                    "message": "${message.replace("\n", "<br>")}",
                    "createdAt": "$createdAt"
                }
            }
        """.trimIndent()
}

