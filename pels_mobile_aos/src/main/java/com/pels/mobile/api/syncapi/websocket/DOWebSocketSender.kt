package com.pels.mobile.api.syncapi.websocket

import android.util.Log
import com.pels.mobile.utils.config.PelsAppLog
import okhttp3.WebSocket

/**
 * DO 전용 WebSocket 전송 헬퍼.
 *
 * - 실제 send 실행부 + 공통 가드(연결 여부, null 체크, 예외 처리)를 한 곳에 모은다.
 * - 메시지 포맷(JSON 빌드)은 호출 측(Fragment)에서 그대로 유지한다.
 *
 * 단계적/안전한 분리를 위해 1차로 raw send만 중앙화한다.
 */
class DOWebSocketSender(
    private val getRoomId: () -> String?,
    private val isConnected: () -> Boolean,
    private val getSocket: () -> WebSocket?,
) {

    /**
     * @param payload 실제 전송할 문자열(JSON 등)
     * @param purpose 로깅용 목적 설명 (예: "request", "setForm", "movePage", "chat")
     * @param extraLog 추가 로깅 정보(선택, 예: "formId=..., page=...")
     * @return 전송 성공 여부
     */
    fun sendRaw(payload: String, purpose: String, extraLog: String? = null): Boolean {
        val roomId = getRoomId()
        if (roomId == null) {
            Log.w("DO_WS", "⚠ WebSocket not ready, skipping $purpose (roomId=null)")
            return false
        }

        val connected = isConnected()
        val socket = getSocket()
        val hasWebSocket = socket != null

        if (!connected || !hasWebSocket) {
            Log.w(
                "DO_WS",
                "⚠ WebSocket not ready, skipping $purpose roomId=$roomId " +
                    "(syncConnected=$connected, webSocket=${if (hasWebSocket) "exists" else "null"})" +
                    (extraLog?.let { " $it" } ?: "")
            )
            return false
        }

        return try {
            socket!!.send(payload)
            Log.i(
                "DO_WS",
                "✓ send $purpose roomId=$roomId" + (extraLog?.let { " $it" } ?: "")
            )
            true
        } catch (e: Exception) {
            Log.e("DO_WS", "send $purpose failed: ${e.message}")
            PelsAppLog.captureError("DO_WS", "send $purpose failed: ${e.message}", e)
            false
        }
    }
}

