package com.procedure.mobile.fragment

import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import com.procedure.mobile.adapter.ChatMessage
import com.procedure.mobile.adapter.MessageType
import com.procedure.mobile.data.parseJsonChatMessages
import com.procedure.mobile.network.createRetrofitService
import kotlinx.coroutines.launch

class MessageViewModel : ViewModel() {
    private val _messagesMap =
        MutableLiveData<MutableMap<String, MutableLiveData<MutableList<ChatMessage>>>>(mutableMapOf())
    private val _unreadCountMap =
        MutableLiveData<MutableMap<String, MutableLiveData<Int>>>(mutableMapOf())

    init {
        _messagesMap.value = mutableMapOf()
        _unreadCountMap.value = mutableMapOf()
    }

    suspend fun refreshChat(roomId: String) {
        try {
            val roomType = roomId.substring(0, 3)
            val roomNumber = roomId.substring(3)

            val service = createRetrofitService()
            val xmlData = service.getChatMessage(roomNumber, roomType)

            val messages = parseJsonChatMessages(xmlData.string().trim())

            _messagesMap.value?.remove(roomId)

            val messagesLiveData = MutableLiveData(messages.map {
                ChatMessage(
                    it.MSG_CTT,
                    MessageType.USER,
                    it.RG_DT,
                    it.RELTN_SCTN_NM,
                    it.REGPR_ID,
                    it.REGPR_NM
                )
            } .toMutableList())

            _messagesMap.value = _messagesMap.value?.apply { put(roomId, messagesLiveData) }
        } catch (e: Exception) {
            Log.e("DAON ws-exp", e.toString())
        }
    }

    fun addMessage(roomId: String, message: ChatMessage, didShowChatSheet: Boolean = false) {
        val messages = _messagesMap.value?.get(roomId) ?: MutableLiveData(mutableListOf())
        val currentMessages = messages.value ?: mutableListOf()
        currentMessages.add(message)
        messages.value = currentMessages

        _messagesMap.value = _messagesMap.value?.apply { put(roomId, messages) }

        if (!didShowChatSheet) {
            val unreadCount = _unreadCountMap.value?.get(roomId) ?: MutableLiveData(0)
            unreadCount.value = (unreadCount.value ?: 0) + 1
            _unreadCountMap.value = _unreadCountMap.value?.apply { put(roomId, unreadCount) }
        }
    }

    fun clearUnreadCount(roomId: String) {
        val unreadCount = _unreadCountMap.value?.get(roomId)
        if (unreadCount == null) {
            val newUnreadCount = MutableLiveData(0)
            _unreadCountMap.value = _unreadCountMap.value?.apply { put(roomId, newUnreadCount) }
        } else {
            unreadCount.value = 0
        }
    }

    fun getMessagesForRoom(roomId: String): LiveData<MutableList<ChatMessage>> {
        if (_messagesMap.value?.containsKey(roomId) == false) {
            _messagesMap.value?.put(roomId, MutableLiveData(mutableListOf()))
        }
        return _messagesMap.value?.get(roomId) ?: MutableLiveData(mutableListOf())
    }

    fun getUnreadCountForRoom(roomId: String): LiveData<Int> {
        if (_unreadCountMap.value?.containsKey(roomId) == false) {
            _unreadCountMap.value?.put(roomId, MutableLiveData(0))
        }
        return _unreadCountMap.value?.get(roomId) ?: MutableLiveData(0)
    }
}