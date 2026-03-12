package com.procedure.mobile.apiTest.websocket

/**
 * DO 전용 WebSocket 이벤트 핸들러 인터페이스.
 * 기존 WebSocketEventHandler와 동일한 시그니처를 사용한다.
 */
interface DOWebSocketEventHandler {
    fun onMessageReceived(message: String)
}

