package com.procedure.mobile.apiTest.chats

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.procedure.mobile.adapter.ChatMessage

/**
 * DO 전용 채팅 ViewModel.
 * Room별 메시지 목록·읽지 않음 개수만 in-memory로 관리 (WebSocket 기반 DO 채팅용).
 */
class DOChatViewModel : ViewModel() {
    private val _messagesMap =
        MutableLiveData<MutableMap<String, MutableLiveData<MutableList<ChatMessage>>>>(mutableMapOf())
    private val _unreadCountMap =
        MutableLiveData<MutableMap<String, MutableLiveData<Int>>>(mutableMapOf())

    init {
        _messagesMap.value = mutableMapOf()
        _unreadCountMap.value = mutableMapOf()
    }

    /**
     * 해당 Room에 채팅 메시지를 추가한다.
     * didShowChatSheet가 false이면 읽지 않음 개수를 1 증가시킨다.
     * 동일 content+userId+datetime 메시지는 중복 추가하지 않는다 (탭별 WebSocket 중복 수신 대응).
     */
    fun addMessage(roomId: String, message: ChatMessage, didShowChatSheet: Boolean = false) {
        val messages = _messagesMap.value?.get(roomId) ?: MutableLiveData(mutableListOf())
        val currentMessages = messages.value ?: mutableListOf()

        // 동일 메시지 중복 추가 방지: 마지막 메시지와 content, userId, datetime 이 같으면 스킵
        val last = currentMessages.lastOrNull()
        val isDuplicate = last != null &&
            last.content == message.content &&
            last.userId == message.userId &&
            last.datetime == message.datetime
        if (isDuplicate) {
            Log.i("DO_WS", "[ViewModel] addMessage 중복 스킵 roomId=$roomId content=${message.content.take(20)}... size=${currentMessages.size}")
            return
        }

        currentMessages.add(message)
        messages.value = currentMessages
        Log.d("DO_WS", "[ViewModel] addMessage 추가됨 roomId=$roomId size=${currentMessages.size} content=${message.content.take(20)}...")

        _messagesMap.value = _messagesMap.value?.apply { put(roomId, messages) }

        if (!didShowChatSheet) {
            val unreadCount = _unreadCountMap.value?.get(roomId) ?: MutableLiveData(0)
            unreadCount.value = (unreadCount.value ?: 0) + 1
            _unreadCountMap.value = _unreadCountMap.value?.apply { put(roomId, unreadCount) }
        }
    }

    /**
     * 해당 Room의 읽지 않음 개수를 0으로 초기화한다.
     * 채팅 바텀시트를 열었을 때 호출하여 배지 등을 갱신할 때 사용한다.
     */
    fun clearUnreadCount(roomId: String) {
        val unreadCount = _unreadCountMap.value?.get(roomId)
        if (unreadCount == null) {
            val newUnreadCount = MutableLiveData(0)
            _unreadCountMap.value = _unreadCountMap.value?.apply { put(roomId, newUnreadCount) }
        } else {
            unreadCount.value = 0
        }
    }

    /**
     * Room별 메시지 목록을 구독할 수 있는 LiveData를 반환한다.
     * UI(RecyclerView 등)에서 해당 Room의 채팅 목록을 표시할 때 사용한다.
     */
    fun getMessagesForRoom(roomId: String): LiveData<MutableList<ChatMessage>> {
        if (_messagesMap.value?.containsKey(roomId) == false) {
            _messagesMap.value?.put(roomId, MutableLiveData(mutableListOf()))
        }
        return _messagesMap.value?.get(roomId) ?: MutableLiveData(mutableListOf())
    }

    /**
     * Room별 읽지 않음 개수를 구독할 수 있는 LiveData를 반환한다.
     * 배지·알림 등에 표시할 때 사용한다.
     */
    fun getUnreadCountForRoom(roomId: String): LiveData<Int> {
        if (_unreadCountMap.value?.containsKey(roomId) == false) {
            _unreadCountMap.value?.put(roomId, MutableLiveData(0))
        }
        return _unreadCountMap.value?.get(roomId) ?: MutableLiveData(0)
    }
}