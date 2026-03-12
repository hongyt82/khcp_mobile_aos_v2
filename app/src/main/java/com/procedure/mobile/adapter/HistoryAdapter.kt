package com.procedure.mobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.procedure.mobile.R
import com.procedure.mobile.data.OutcomeHistoryItem
import org.apache.commons.text.StringEscapeUtils

class HistoryAdapter(
    var items: List<OutcomeHistoryItem>,
    private val itemClickListener: OnItemClickListener
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    interface OnItemClickListener {
        fun onHistoryItemClick(value: String)

    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view =
            LayoutInflater.from(parent.context).inflate(R.layout.list_item_history, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(items[position], itemClickListener)
    }

    override fun getItemCount() = items.size

    class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dateText: TextView = itemView.findViewById(R.id.dateText)
        private val valueText: TextView = itemView.findViewById(R.id.valueText)

        private fun decodeHtml(encodedString: String): String {
            return StringEscapeUtils.unescapeHtml4(encodedString)
        }

        fun bind(item: OutcomeHistoryItem, clickListener: OnItemClickListener) {
            dateText.text = item.FM_RG_DT
            valueText.text = decodeHtml(item.AGMST_VAL)

            itemView.setOnClickListener {
                clickListener.onHistoryItemClick(decodeHtml(item.AGMST_VAL))
            }
        }
    }
}