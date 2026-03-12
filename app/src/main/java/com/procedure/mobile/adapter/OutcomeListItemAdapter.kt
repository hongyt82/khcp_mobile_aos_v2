package com.procedure.mobile.adapter

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.procedure.mobile.R
import com.procedure.mobile.data.OutcomeItem

class OutcomeListItemAdapter(context: Context, private val items: List<OutcomeItem>) :
    ArrayAdapter<OutcomeItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val item = items[position]

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.list_item_outcome, parent, false)

        val defaultColor = ContextCompat.getColor(context, R.color.item_background)
        view.setBackgroundColor(defaultColor)

        val drawable =
            ContextCompat.getDrawable(context, R.drawable.border_item) as GradientDrawable
        drawable.setColor(defaultColor)
        view.background = drawable

        val title = view.findViewById<TextView>(R.id.title)
        val unqId = view.findViewById<TextView>(R.id.unq_id)
        val summary = view.findViewById<TextView>(R.id.summary)

        summary.text = ""

        if (item.REGPR_ID.isNotEmpty()) {
            view.setBackgroundResource(R.drawable.border_item_my)
            summary.text = "[" + item.CHCK_YN + "] " + item.RMK_NM
        }

        title.text = item.TH1_ITM_NM
        unqId.text = item.UNQ_ID

        return view
    }
}