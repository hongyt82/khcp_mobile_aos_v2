package com.procedure.mobile.apiTest.websocket

import org.json.JSONObject

/**
 * broadcast / broadcastAll 메시지의 value(event)를 파싱하여 Action으로 변환한다.
 *
 * 안전한 단계적 분리를 위해:
 * - "파싱/분기"만 이 클래스로 이동
 * - 실제 적용(syncJumpToPage, setControlValue, 플래그/딜레이)은 Fragment에 남겨둔다.
 */
class DOBroadcastMessageParser {

    sealed interface Action {
        val event: String
    }

    data class MovePage(val page: Int) : Action {
        override val event: String = "movePage"
    }

    /** setForm 이벤트. ctrlType은 송신 측 컨트롤 타입(예: checkbox, text) — 로그/식별용. */
    data class SetForm(
        val formId: String,
        val value: String,
        val pageNum: Int,
        val ctrlType: String? = null,
    ) : Action {
        override val event: String = "setForm"
    }

    data class Unknown(override val event: String) : Action

    /**
     * @return Action 파싱 성공 시 Action, value/event가 없으면 null
     */
    fun parse(json: JSONObject): Action? {
        val msgData = json.optJSONObject("value") ?: return null
        val event = msgData.optString("event")?.takeIf { it.isNotBlank() } ?: return null

        return when (event) {
            "movePage" -> {
                val page = msgData.optString("page").toIntOrNull() ?: return null
                MovePage(page)
            }
            "setForm" -> {
                val formId = msgData.optString("formId")
                val value = msgData.optString("value")
                val pageNum = msgData.optInt("page", 1)
                val ctrlType = msgData.optString("type").takeIf { it.isNotBlank() }
                SetForm(formId = formId, value = value, pageNum = pageNum, ctrlType = ctrlType)
            }
            else -> Unknown(event)
        }
    }
}

