package com.pels.mobile.api.syncapi.chats

import android.util.Log
import com.pels.mobile.adapters.ChatMessage
import com.pels.mobile.adapters.MessageType
import com.pels.mobile.frame.config.PelsAppLog
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * DO 전용 WebSocket 채팅 메시지 수신 핸들러.
 * - chat / clientLeft / newClient 타입을 처리한다.
 * - 실제 UI 업데이트(addMessage)는 콜백으로 위임한다.
 */
class DOChatMessageRecvHandler(
    private val addMessage: (ChatMessage) -> Unit,
) {

    /** chat 메시지 처리 */
    fun handleChatMessage(json: JSONObject) {
        try {
            val msgData = json.optJSONObject("value")
            // 향후 API에서 전달받은 값으로 대치될 예정이므로, null일 때는 빈 문자열로 처리
            val senderDept = msgData?.optString("senderDept")?.takeIf { it.isNotBlank() }
            val senderId = msgData?.optString("senderId")?.takeIf { it.isNotBlank() }
            val senderName = msgData?.optString("senderName")?.takeIf { it.isNotBlank() }
            val chatMessageText = msgData?.optString("message")?.replace("<br>", "\n") ?: ""
            val createdAt = msgData?.optString("createdAt") ?: ""

            Log.i(
                "DO_WS",
                "← [채팅수신] addMessage 호출 직전 senderId=$senderId senderName=$senderName content=${chatMessageText.take(30)}... createdAt=$createdAt"
            )
            addMessage(
                ChatMessage(
                    chatMessageText,
                    MessageType.USER,
                    createdAt,
                    senderDept,  // null 가능 (Adapter에서 처리)
                    senderId,    // null 가능 (Adapter에서 처리)
                    senderName   // null 가능 (Adapter에서 처리)
                )
            )
            Log.d(
                "DO_WS",
                "← recv chat message from ${senderName ?: senderId ?: "알 수 없음"}"
            )
        } catch (e: Exception) {
            Log.e("DO_WS", "chat message parse error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "chat message parse error: ${e.message}", e)
        }
    }

    /** clientLeft: Room 내 다른 클라이언트 퇴장 알림 → 채팅 영역에 시스템 메시지 표시 */
    fun handleClientLeftMessage(json: JSONObject) {
        try {
            val userInfo = json.optJSONObject("userInfo")
            val userName = userInfo?.optString("USER_NAME")?.takeIf { it.isNotBlank() }
                ?: userInfo?.optString("USER_ID")?.takeIf { it.isNotBlank() }
            val content = "out"
            val ts = json.optLong("timestamp", System.currentTimeMillis())
            val datetime =
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(ts))

            addMessage(
                ChatMessage(
                    content,
                    MessageType.SYSTEM,
                    datetime,
                    null,
                    userInfo?.optString("USER_ID"),
                    userName
                )
            )
            Log.d(
                "DO_WS",
                "← recv clientLeft clientId=${json.optString("clientId")} userName=$userName"
            )
        } catch (e: Exception) {
            Log.e("DO_WS", "clientLeft parse error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "clientLeft parse error: ${e.message}", e)
        }
    }

    /** newClient: Room 내 다른 클라이언트 입장 알림 → 채팅 영역에 시스템 메시지 표시 */
    fun handleNewClientMessage(json: JSONObject) {
        try {
            val user = json.optJSONObject("user")
            val userName = user?.optString("USER_NAME")?.takeIf { it.isNotBlank() }
                ?: user?.optString("USER_ID")?.takeIf { it.isNotBlank() }
            val content = "in"
            val datetime =
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

            addMessage(
                ChatMessage(
                    content,
                    MessageType.SYSTEM,
                    datetime,
                    null,
                    user?.optString("USER_ID"),
                    userName
                )
            )
            Log.d(
                "DO_WS",
                "← recv newClient clientId=${json.optString("clientId")} userName=$userName"
            )
        } catch (e: Exception) {
            Log.e("DO_WS", "newClient parse error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "newClient parse error: ${e.message}", e)
        }
    }
}
