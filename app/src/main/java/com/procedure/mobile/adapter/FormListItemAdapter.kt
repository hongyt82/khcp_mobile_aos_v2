package com.procedure.mobile.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import com.procedure.mobile.R
import com.procedure.mobile.data.FormItem

class FormListItemAdapter(context: Context, private val items: List<FormItem>) :
    ArrayAdapter<FormItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.list_item_new_note, parent, false)

        val item = items[position]
        val titleTextView = view.findViewById<TextView>(R.id.title)
        val nameTextView = view.findViewById<TextView>(R.id.name)
        val dateTextView = view.findViewById<TextView>(R.id.date)

        titleTextView.text = item.FRM_NM
        nameTextView.text = item.REGPR_NM
        dateTextView.text = item.FM_RG_DT

        return view
    }
}