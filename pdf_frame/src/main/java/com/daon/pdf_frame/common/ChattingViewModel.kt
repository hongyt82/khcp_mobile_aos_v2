package com.daon.pdf_frame.common

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.data.ChatItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChattingViewModel : ViewModel() {

    // 입력 텍스트
    val editText = MutableLiveData("")

    // 채팅 리스트
    private val _chatItems = MutableStateFlow<List<ChatItem>>(emptyList())
    val chatItems = _chatItems.asStateFlow()

    // 닫기 이벤트 (Single Event)
    private val _closeEvent = MutableLiveData<Unit>()
    val closeEvent: LiveData<Unit> = _closeEvent

    var listenerSendChatItem: ((ChatItem) -> Unit)? = null

    fun onClickedClose() {
        _closeEvent.value = Unit
    }

    fun onClickedSend() {
        val text = editText.value.orEmpty()
        if (text.isBlank()) return

        val newItem = ChatItem.Message(
            id = "",
            name = "Me",
            message = text,
            time = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                .format(Date())
        )

        listenerSendChatItem?.invoke(newItem)

        editText.value = ""
    }

    fun addChatMessage(newItem: ChatItem.Message){
        _chatItems.update { current ->
            current + newItem
        }
    }

    fun addMemberEvent(newItem: ChatItem.MemberEvent) {
        _chatItems.update { current ->
            current + newItem
        }
    }
}

