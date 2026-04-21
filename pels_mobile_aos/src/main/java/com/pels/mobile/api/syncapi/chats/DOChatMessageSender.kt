package com.pels.mobile.api.syncapi.chats

import android.util.Log
import com.pels.mobile.adapters.ChatMessage
import com.pels.mobile.adapters.MessageType
import com.pels.mobile.api.syncapi.websocket.DOWebSocketMessageBuilder
import com.pels.mobile.api.syncapi.websocket.DOWebSocketSender
import com.pels.mobile.api.syncapi.websocket.DOWebSocketUserInfo
import com.pels.mobile.frame.config.PelsAppLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * DO 전용 채팅 메시지 송신부.
 * 페이로드 생성·전송·로컬용 ChatMessage 생성을 한 곳에서 담당한다.
 * 현재 사용자 정보는 getCurrentUser로 주입받는다 (Fragment에서 DOWebSocketUserInfo 전달).
 */
class DOChatMessageSender(
    private val webSocketSender: DOWebSocketSender,
    private val messageBuilder: DOWebSocketMessageBuilder,
    private val getCurrentUser: () -> DOWebSocketUserInfo,
) {

    private fun formatChatTimestamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

    private fun createOutgoingChatMessage(
        content: String,
        datetime: String,
        user: DOWebSocketUserInfo,
    ): ChatMessage = ChatMessage(
        content,
        MessageType.USER,
        datetime,
        user.deptName,
        user.userId,
        user.userName,
    )

    /** 채팅 페이로드를 WebSocket으로 전송한다. 연결 실패 시 false. */
    private fun sendChatPayload(payload: String): Boolean =
        webSocketSender.sendRaw(payload, purpose = "chat")

    /**
     * 채팅 메시지를 전송하고, 성공 시 로컬에 표시할 ChatMessage를 반환한다.
     * @return 성공 시 Result.success(chatMessage), 실패 시 Result.failure
     */
    fun sendMessage(roomId: String, message: String): Result<ChatMessage> {
        return try {
            val user = getCurrentUser()
            val currentTime = formatChatTimestamp()

            // 1. 전송용 페이로드 생성
            val chatPayload = messageBuilder.buildChat(
                roomId = roomId,
                senderDept = user.deptName,
                senderId = user.userId,
                senderName = user.userName,
                message = message,
                createdAt = currentTime,
            )

            // 2. WebSocket 전송
            if (!sendChatPayload(chatPayload)) {
                return Result.failure(IllegalStateException("WebSocket send failed"))
            }

            // 3. 로컬 목록에 반영할 ChatMessage 생성 (서버는 송신자에게 브로드캐스트하지 않음)
            val chatMessage = createOutgoingChatMessage(message, currentTime, user)
            Log.d("DO_WS", "✓ added sent message to local list")
            Result.success(chatMessage)
        } catch (e: Exception) {
            Log.e("DO_WS", "sendMessage error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "sendMessage error: ${e.message}", e)
            Result.failure(e)
        }
    }
}
