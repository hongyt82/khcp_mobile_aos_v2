package com.procedure.mobile.adapter

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.procedure.mobile.R
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.UserInfo

class DocListItemAdapter(context: Context, private val items: List<DocItem>) :
    ArrayAdapter<DocItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.list_item_procedure, parent, false)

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
        val periodTextView = view.findViewById<TextView>(R.id.period)
        val nameTextView = view.findViewById<TextView>(R.id.name)
        val statusTextView = view.findViewById<TextView>(R.id.status)
        val dateTextView = view.findViewById<TextView>(R.id.date)

        // PRSTS_CFY_NM 이 "수행"이면 글자색을 빨간색으로
        if (item.PRSTS_CFY_NM == "수행") {
            statusTextView.setTextColor(Color.RED)
        }

        titleTextView.text = item.TITL_NM
        subTitleTextView.text = "${item.PRCDOC_NO}, ${item.PRCDOC_NM}"
        periodTextView.text = item.CHCK_DT
        nameTextView.text = item.CHKPR_FNM
        statusTextView.text = item.PRSTS_CFY_NM
        dateTextView.text = item.FM_RG_DT

        return view
    }

    private fun isColorDark(color: Int): Boolean {
        val darkness =
            1 - (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255
        return darkness >= 0.5
    }
}