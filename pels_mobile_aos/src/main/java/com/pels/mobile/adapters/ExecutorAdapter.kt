package com.pels.mobile.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.pels.mobile.R
import com.pels.mobile.datas.EXECUTOR

class ExecutorAdapter(
    private val items: MutableList<EXECUTOR>
) : RecyclerView.Adapter<ExecutorAdapter.VH>() {

    var selectedPosition = -1

    inner class VH(val tv: TextView) : RecyclerView.ViewHolder(tv)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_executor, parent, false) as TextView
        return VH(view)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.tv.text = item.name

        // 선택 상태 표시
        holder.tv.isSelected = (position == selectedPosition)
        holder.tv.setBackgroundColor(
            if (position == selectedPosition) 0xFFE3F2FD.toInt() else Color.TRANSPARENT
        )

        holder.itemView.setOnClickListener {
            val prev = selectedPosition
            selectedPosition = position
            notifyItemChanged(prev)
            notifyItemChanged(position)
        }
    }

    fun getSelected(): EXECUTOR? {
        return if (selectedPosition >= 0) items[selectedPosition] else null
    }

    fun setSelected(position: Int) {
        if (position < 0 || position >= items.size) return

        if (selectedPosition == position) return

        val prev = selectedPosition
        selectedPosition = position

        if (prev != RecyclerView.NO_POSITION && prev >= 0) {
            notifyItemChanged(prev)
        }
        notifyItemChanged(position)
    }

    fun setSelectedByExecutorId(executorId: Long) {
        val index = items.indexOfFirst { it.executor_id == executorId }
        if (index != -1) {
            setSelected(index)
        }
    }

    fun addItem(item: EXECUTOR) {
        items.add(item)
        notifyItemInserted(items.lastIndex)
    }
}