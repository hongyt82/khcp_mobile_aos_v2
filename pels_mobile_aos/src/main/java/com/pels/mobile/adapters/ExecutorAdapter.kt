package com.pels.mobile.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.pels.mobile.R
import com.pels.mobile.datas.EXECUTOR

class ExecutorAdapter(
    private val items: MutableList<EXECUTOR>
) : RecyclerView.Adapter<ExecutorAdapter.VH>() {

    var listenerDelete:((Int)->Unit)? = null
    var selectedPosition = -1

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {

        val layoutBackground: LinearLayout =
            view.findViewById(R.id.layoutBackground)

        val tvName: TextView =
            view.findViewById(R.id.tvName)

        val btnDel: Button = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): VH {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_executor, parent, false)

        return VH(view)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {

        val item = items[position]

        holder.tvName.text = item.name
        holder.btnDel.visibility = if (position==0) View.GONE else View.VISIBLE
        holder.layoutBackground.isSelected = position == selectedPosition

        holder.itemView.setOnClickListener {

//            val prev = selectedPosition
//            selectedPosition = position
//
//            if (prev != RecyclerView.NO_POSITION) {
//                notifyItemChanged(prev)
//            }
//
//            notifyItemChanged(position)
            val currentPosition = holder.bindingAdapterPosition

            if (currentPosition == RecyclerView.NO_POSITION) {
                return@setOnClickListener
            }

            val prev = selectedPosition
            selectedPosition = currentPosition

            if (prev != RecyclerView.NO_POSITION) {
                notifyItemChanged(prev)
            }

            notifyItemChanged(currentPosition)
        }

        holder.btnDel.setOnClickListener {
            listenerDelete?.invoke(position)
        }
    }

    fun getSelected(): EXECUTOR? {
        return if (selectedPosition >= 0) {
            items[selectedPosition]
        } else {
            null
        }
    }

    fun getItem(position: Int): EXECUTOR?{
        return items.get(position)
    }

    fun setSelected(position: Int) {

        if (position < 0 || position >= items.size) return

        if (selectedPosition == position) return

        val prev = selectedPosition

        selectedPosition = position

        if (prev != RecyclerView.NO_POSITION) {
            notifyItemChanged(prev)
        }

        notifyItemChanged(position)
    }

    fun setSelectedByExecutorId(executorId: Long) {

        val index = items.indexOfFirst {
            it.executor_id == executorId
        }

        if (index != -1) {
            setSelected(index)
        }
    }

    fun addItem(item: EXECUTOR) {
        items.add(item)
        notifyItemInserted(items.lastIndex)
    }

    fun deleteItem(item: EXECUTOR) {
        val index = items.indexOf(item)
        if (index == -1) return

        items.removeAt(index)

        notifyItemRemoved(index)

        notifyItemRangeChanged(index, items.size)
    }
}