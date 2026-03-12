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
import com.procedure.mobile.data.FormNoteItem
import com.procedure.mobile.data.UserInfo

class FormNoteListItemAdapter(context: Context, private val items: List<FormNoteItem>) :
    ArrayAdapter<FormNoteItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.list_item_note, parent, false)

        val defaultColor = ContextCompat.getColor(context, R.color.item_background)
        view.setBackgroundColor(defaultColor)

        val drawable =
            ContextCompat.getDrawable(context, R.drawable.border_item) as GradientDrawable
        drawable.setColor(defaultColor)
        view.background = drawable

        val item = items[position]

        if (UserInfo.USER_ID == item.REGPR_ID) {
            view.setBackgroundResource(R.drawable.border_item_my)
        }

        val titleTextView = view.findViewById<TextView>(R.id.title)
        val subTitleTextView = view.findViewById<TextView>(R.id.sub_title)
        val nameTextView = view.findViewById<TextView>(R.id.name)
        val dateTextView = view.findViewById<TextView>(R.id.date)

        titleTextView.text = item.TITL_NM
        subTitleTextView.text = item.FRM_NM
        nameTextView.text = item.REGPR_NM
        dateTextView.text = item.FM_RG_DT

        return view
    }
}