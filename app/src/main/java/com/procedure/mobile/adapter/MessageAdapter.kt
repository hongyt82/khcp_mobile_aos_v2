package com.procedure.mobile.adapter

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.procedure.mobile.R

data class ChatMessage(
    val content: String,
    val type: MessageType,
    val datetime: String,
    val department: String?=null,
    val userId: String?=null,
    val userName: String?=null)

enum class MessageType {
    USER,
    SYSTEM
}


class MessageAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val messages = mutableListOf<ChatMessage>()

    companion object {
        private const val VIEW_TYPE_MESSAGE = 1
        private const val VIEW_TYPE_SYSTEM_MESSAGE = 2
    }

    override fun getItemViewType(position: Int): Int {
        return when (messages[position].type) {
            MessageType.USER -> VIEW_TYPE_MESSAGE
            MessageType.SYSTEM -> VIEW_TYPE_SYSTEM_MESSAGE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_MESSAGE -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false)
                MessageViewHolder(view)
            }
            VIEW_TYPE_SYSTEM_MESSAGE -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_system_message, parent, false)
                SystemMessageViewHolder(view)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is MessageViewHolder -> holder.bind(messages[position])
            is SystemMessageViewHolder -> holder.bind(messages[position])
        }
    }

    override fun getItemCount(): Int = messages.size

    fun setMessages(newMessages: List<ChatMessage>) {
        messages.clear()
        messages.addAll(newMessages)
        notifyDataSetChanged()
    }

    class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dept: TextView = itemView.findViewById(R.id.dept)
        private val userName: TextView = itemView.findViewById(R.id.user_name)
        private val dateTime: TextView = itemView.findViewById(R.id.createAt)
        private val messageTextView: TextView = itemView.findViewById(R.id.messageTextView)

        fun bind(message: ChatMessage) {
            messageTextView.text = message.content
            dept.text = message.department
            userName.text = message.userName
            dateTime.text = message.datetime
        }
    }

    class SystemMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val systemMessageTextView: TextView = itemView.findViewById(R.id.systemMessageTextView)
        fun bind(message: ChatMessage) {
            systemMessageTextView.text = message.content
        }
    }
}