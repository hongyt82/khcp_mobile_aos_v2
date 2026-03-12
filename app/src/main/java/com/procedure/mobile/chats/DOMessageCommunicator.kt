package com.procedure.mobile.apiTest.chats

/**
 * DO 전용 채팅 Communicator 인터페이스.
 * 기존 MessageCommunicator와 동일한 역할 (sendMessage, dismiss).
 */
interface DOMessageCommunicator {
    fun sendMessage(message: String)
    fun dismiss()
}

