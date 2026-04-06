package com.procedure.mobile.data

sealed class ChatItem {
    data class Message(
        val id: String,
        val name: String,
        val message: String,
        val time: String
    ) : ChatItem()

    data class MemberEvent(
        val id: String,
        val name: String,
        val type: Type,
        val time: String
    ) : ChatItem() {
        enum class Type { ENTER, LEAVE }
    }
}