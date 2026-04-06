package com.procedure.mobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.procedure.mobile.R
import com.procedure.mobile.data.ChatItem

class ChattingAdapter : ListAdapter<ChatItem, RecyclerView.ViewHolder>(DiffCallback()) {

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is ChatItem.Message -> 0
            is ChatItem.MemberEvent -> 1
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int)
            : RecyclerView.ViewHolder {

        return when (viewType) {
            0 -> MessageViewHolder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.list_item_chatting, parent, false)
            )
            else -> MemberViewHolder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.list_item_chatting, parent, false)
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is ChatItem.Message ->
                (holder as MessageViewHolder).bind(item)
            is ChatItem.MemberEvent ->
                (holder as MemberViewHolder).bind(item)
        }
    }

    class MessageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        fun bind(item: ChatItem.Message) {
            itemView.findViewById<TextView>(R.id.tvNameChat).text = item.name
            itemView.findViewById<TextView>(R.id.tvTimeChat).text = item.time
            itemView.findViewById<TextView>(R.id.tvChatMessage).text = item.message

            itemView.findViewById<View>(R.id.layoutChatting).visibility = View.VISIBLE
            itemView.findViewById<View>(R.id.layoutChangeMember).visibility = View.GONE
        }
    }

    class MemberViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        fun bind(item: ChatItem.MemberEvent) {

            itemView.findViewById<TextView>(R.id.tvTimeCM).text = item.time
            itemView.findViewById<TextView>(R.id.tvNameCM).text = item.name

            val insert = itemView.findViewById<TextView>(R.id.tvInsertMember)
            val remove = itemView.findViewById<TextView>(R.id.tvRemoveMember)

            if (item.type == ChatItem.MemberEvent.Type.ENTER) {
                insert.visibility = View.VISIBLE
                remove.visibility = View.GONE
            } else {
                insert.visibility = View.GONE
                remove.visibility = View.VISIBLE
            }

            itemView.findViewById<View>(R.id.layoutChatting).visibility = View.GONE
            itemView.findViewById<View>(R.id.layoutChangeMember).visibility = View.VISIBLE
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<ChatItem>() {
        override fun areItemsTheSame(oldItem: ChatItem, newItem: ChatItem)
                = oldItem == newItem

        override fun areContentsTheSame(oldItem: ChatItem, newItem: ChatItem)
                = oldItem == newItem
    }
}