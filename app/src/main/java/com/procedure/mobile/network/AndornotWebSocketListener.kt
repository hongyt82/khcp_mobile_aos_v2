package com.procedure.mobile.network

import android.util.Log
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.interface_class.WebSocketEventHandler
import com.procedure.mobile.syncActivate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class AndornotWebSocketListener(
    private val eventHandler: WebSocketEventHandler,
    private val coroutineScope: CoroutineScope,
    private val createWebSocket: () -> Unit,
    private val tstUnqKyVal: String,
    private val syncMode: (Boolean) -> Unit
) :
    WebSocketListener() {

    override fun onOpen(webSocket: WebSocket, response: Response) {
        if(!syncActivate) return

        try {
            syncMode(true)

            val message = """
                            {
                                "roomId": "$tstUnqKyVal",
                                "type": "newClient",
                                "user": { "USER_ID": "${UserInfo.USER_ID}", "USER_NAME": "${UserInfo.USER_NAME}", "DEPT_NM": "${UserInfo.DEPT_NM}" }
                            }
                        """.trimIndent()

            webSocket.send(message)
        } catch (e: Exception) {
            Log.e("DAON ws", "onOpen: ${e.message}")
        }
    }

    override fun onMessage(webSocket: WebSocket, text: String) {
        if(!syncActivate) return

        try {
            eventHandler.onMessageReceived(text)
        } catch (e: Exception) {
            Log.e("DAON ws", "onMessage: ${e.message}")
        }
    }

    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        if(!syncActivate) return

        try {
            syncMode(false)
        } catch (e: Exception) {
            Log.e("DAON ws", "onClosing: ${e.message}")
        }
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        if(!syncActivate) return

        try {
            syncMode(false)

            attemptReconnect()
        } catch (e: Exception) {
            Log.e("DAON ws", "onFailure: ${e.message}")
        }
    }

    private fun attemptReconnect() {
        if(!syncActivate) return

        coroutineScope.launch {
            try {
                delay(5000)
                createWebSocket()
            } catch (e: Exception) {
                Log.e("DAON ws", "attemptReconnect: ${e.message}")
            }
        }
    }
}
