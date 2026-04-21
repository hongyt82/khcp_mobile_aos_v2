package com.pels.mobile.api.syncapi.websocket

import android.util.Log
import com.pels.mobile.syncActivate
import com.pels.mobile.frame.config.PelsAppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/**
 * DO 전용 WebSocket 리스너.
 * OkHttp WebSocket 연결 생명주기(onOpen / onMessage / onClosing / onFailure)를 처리하고,
 * Room 입장(newClient) 전송·수신 메시지 위임·재연결 시도를 담당한다.
 *
 * @param eventHandler 수신 메시지를 전달할 핸들러 (예: chat, broadcast 처리)
 * @param coroutineScope 재연결 시 delay 후 createWebSocket 호출에 사용
 * @param createWebSocket 재연결 시 호출할 연결 생성 함수 (DOWebSocketConnection.start 등)
 * @param chckSno Room ID (연결/입장 요청에 사용)
 * @param syncMode 연결 상태 변경 시 호출 (true: 연결됨, false: 끊김)
 * @param getCurrentUser newClient 메시지에 넣을 사용자 정보 (Fragment에서 DOWebSocketUserInfo 전달)
 */
class DOAndornotWebSocketListener(
    private val eventHandler: DOWebSocketEventHandler,
    private val coroutineScope: CoroutineScope,
    private val createWebSocket: () -> Unit,
    private val chckSno: String,
    private val syncMode: (Boolean) -> Unit,
    private val onDuplicateRoom: (String) -> Unit,
    private val getCurrentUser: () -> DOWebSocketUserInfo,
) : WebSocketListener() {

    /**
     * WebSocket 연결이 열렸을 때 호출된다.
     * syncMode(true)로 연결 상태를 알리고, 서버에 newClient 메시지를 보내 Room에 입장한다.
     */
    override fun onOpen(webSocket: WebSocket, response: Response) {
        if (!syncActivate) return

        try {
            Log.i("DO_WS", "✓ onOpen connected roomId=$chckSno")
            syncMode(true)
            Log.d("DO_WS", "syncMode(true) called, waiting for room join...")

            // Room 입장 알림: type=newClient, getCurrentUser()로 받은 사용자 정보 사용
            val user = getCurrentUser()
            val message = """
                            {
                                "roomId": "$chckSno",
                                "type": "newClient",
                                "clientKey": "${user.clientKey}",
                                "user": { "USER_ID": "${user.userId}", "USER_NAME": "${user.userName}", "DEPT_NM": "${user.deptName}" }
                            }
                        """.trimIndent()

            webSocket.send(message)
            Log.i("DO_WS", "✓ send newClient roomId=$chckSno (room join request sent)")
        } catch (e: Exception) {
            Log.e("DO_WS", "onOpen error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "onOpen error: ${e.message}", e)
        }
    }

    /**
     * 서버에서 메시지를 받았을 때 호출된다.
     * 수신 문자열을 eventHandler에 넘겨 chat / broadcast 등 타입별 처리를 위임한다.
     */
    override fun onMessage(webSocket: WebSocket, text: String) {
        if (!syncActivate) return

        try {
            eventHandler.onMessageReceived(text)
        } catch (e: Exception) {
            Log.e("DO_WS", "onMessage: ${e.message}")
            PelsAppLog.captureError("DO_WS", "onMessage: ${e.message}", e)
        }
    }

    /**
     * 서버 또는 클라이언트가 연결 종료를 시작했을 때 호출된다.
     * syncMode(false)로 끊김 상태를 알려 UI(동기화/채팅 버튼 등)를 갱신한다.
     */
    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        if (!syncActivate) return

        try {
            Log.i("DO_WS", "onClosing roomId=$chckSno code=$code reason=$reason")
            // 서버에서 (roomId, clientKey) 중복으로 새 연결을 거절한 경우: code 4000
            if (code == 4000) {
                syncMode(false)
                onDuplicateRoom(chckSno)
                return
            }
            syncMode(false)
        } catch (e: Exception) {
            Log.e("DO_WS", "onClosing error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "onClosing error: ${e.message}", e)
        }
    }

    /**
     * 연결 실패 또는 예외 발생 시 호출된다.
     * syncMode(false) 후 5초 뒤 재연결(createWebSocket)을 시도한다.
     */
    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        if (!syncActivate) return

        try {
            Log.e("DO_WS", "onFailure roomId=$chckSno msg=${t.message}")
            PelsAppLog.captureError("DO_WS", "onFailure roomId=$chckSno msg=${t.message}", t)
            syncMode(false)

            attemptReconnect()
        } catch (e: Exception) {
            Log.e("DO_WS", "onFailure error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "onFailure error: ${e.message}", e)
        }
    }

    /**
     * 5초 대기 후 createWebSocket()을 호출하여 재연결을 시도한다.
     * onFailure에서만 호출되며, coroutineScope에서 비동기로 실행된다.
     */
    private fun attemptReconnect() {
        if (!syncActivate) return

        coroutineScope.launch {
            try {
                delay(5000)
                createWebSocket()
            } catch (e: Exception) {
                Log.e("DO_WS", "attemptReconnect: ${e.message}")
                PelsAppLog.captureError("DO_WS", "attemptReconnect: ${e.message}", e)
            }
        }
    }
}

