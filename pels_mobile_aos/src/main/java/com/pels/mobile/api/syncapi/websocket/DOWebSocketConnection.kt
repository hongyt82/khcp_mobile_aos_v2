package com.pels.mobile.api.syncapi.websocket

import android.util.Log
import com.pels.mobile.utils.config.PelsAppLog
import kotlinx.coroutines.CoroutineScope
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket

/**
 * DO 전용 WebSocket 연결/해제 담당.
 * 소켓 보관·start/stop·getSocket을 한 곳에서 관리한다.
 * newClient 전송 시 사용할 사용자 정보는 getCurrentUser로 주입받는다.
 */
class DOWebSocketConnection(
    private val getRoomId: () -> String?,
    private val eventHandler: DOWebSocketEventHandler,
    private val onSyncConnectedChange: (Boolean) -> Unit,
    private val coroutineScope: CoroutineScope,
    private val getCurrentUser: () -> DOWebSocketUserInfo,
    /** 같은 roomId + clientKey 중복으로 서버에서 거절(4000 close) 됐을 때 호출되는 콜백. */
    private val onDuplicateRoom: (String) -> Unit = {},
    private val wsUrl: String = "ws://192.168.0.83:8600", //"ws://218.157.239.4:8600",//
) {
    private var webSocket: WebSocket? = null

    /** 현재 소켓 참조. DOWebSocketSender 등에서 전송 시 사용. */
    fun getSocket(): WebSocket? = webSocket

    /** WebSocket 연결을 시도한다. roomId가 없으면 아무 작업도 하지 않는다. */
    fun start() {
        val roomId = getRoomId() ?: return
        try {
            Log.i("DO_WS", "→ startWebSocket: url=$wsUrl roomId=$roomId")
            val client = OkHttpClient()
            val request = Request.Builder().url(wsUrl).build()
            val listener = DOAndornotWebSocketListener(
                eventHandler = eventHandler,
                coroutineScope = coroutineScope,
                createWebSocket = { start() },
                chckSno = roomId,
                syncMode = { connected ->
                    Log.i("DO_WS", "syncMode callback: connected=$connected roomId=$roomId")
                    onSyncConnectedChange(connected)
                },
                onDuplicateRoom = { dupRoomId ->
                    Log.i("DO_WS", "duplicate room closed by server roomId=$dupRoomId")
                    onDuplicateRoom(dupRoomId)
                },
                getCurrentUser = getCurrentUser,
            )
            webSocket = client.newWebSocket(request, listener)
            Log.d("DO_WS", "WebSocket connection initiated, waiting for onOpen...")
        } catch (e: Exception) {
            Log.e("DO_WS", "startWebSocket failed: ${e.message}")
            PelsAppLog.captureError("DO_WS", "startWebSocket failed: ${e.message}", e)
            onSyncConnectedChange(false)
        }
    }

    /** WebSocket을 닫고 상태를 해제한다. */
    fun stop() {
        try {
            val roomId = getRoomId() ?: "unknown"
            Log.i("DO_WS", "→ stopWebSocket: roomId=$roomId")
            webSocket?.close(1000, null)
            webSocket = null
            onSyncConnectedChange(false)
            Log.d("DO_WS", "WebSocket closed and syncConnected set to false")
        } catch (e: Exception) {
            Log.e("DO_WS", "stopWebSocket: ${e.message}")
            PelsAppLog.captureError("DO_WS", "stopWebSocket: ${e.message}", e)
        }
    }
}
