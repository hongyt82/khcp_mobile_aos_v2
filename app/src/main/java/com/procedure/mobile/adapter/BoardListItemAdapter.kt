package com.procedure.mobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.procedure.mobile.data.BoardListItem

class BoardListItemAdapter(
    private val items: List<BoardListItem>,
    private val onAccountSelected: (BoardListItem) -> Unit
) : RecyclerView.Adapter<BoardListItemAdapter.BoardListItemViewHolder>() {

    inner class BoardListItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title: TextView = itemView.findViewById(android.R.id.text1)

        init {
            itemView.setOnClickListener {
                onAccountSelected(items[adapterPosition])
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BoardListItemViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        return BoardListItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: BoardListItemViewHolder, position: Int) {
        holder.title.text = items[position].BLBR_TITL_NM
    }

    override fun getItemCount(): Int = items.size
}