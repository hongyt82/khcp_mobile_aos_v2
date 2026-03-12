package com.procedure.mobile.adapter

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.procedure.mobile.R
import com.procedure.mobile.data.CheckFormTypeItem
import org.apache.commons.text.StringEscapeUtils

class CheckFormTypeListItemAdapter(
    context: Context,
    private val items: List<CheckFormTypeItem>,
    private val sharedPreferences: android.content.SharedPreferences
) : ArrayAdapter<CheckFormTypeItem>(context, 0, items) {

    private fun decodeHtml(encodedString: String): String {
        return StringEscapeUtils.unescapeHtml4(encodedString)
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.list_item_checkformtype, parent, false)
        val item = items[position]

        val titleTextView = view.findViewById<TextView>(R.id.title)
        val subTitleTextView = view.findViewById<TextView>(R.id.sub_title)
        val revTextView = view.findViewById<TextView>(R.id.rev)

        titleTextView.text = decodeHtml(item.ATCT_NM)
        subTitleTextView.text = decodeHtml("${item.PRCDOC_NO}, ${item.PRCDOC_NM}")
        revTextView.text = "개정번호 : " + decodeHtml(item.PRCDOC_RVSN_NO)

        val defaultColor = ContextCompat.getColor(context, R.color.item_background)
        val storedColor = sharedPreferences.getInt(item.PRCDOC_NO, defaultColor)
        val drawable = ContextCompat.getDrawable(context, R.drawable.border_item) as GradientDrawable
        drawable.setColor(storedColor)
        view.background = drawable

        if (isColorDark(storedColor)) {
            titleTextView.setTextColor(Color.WHITE)
            subTitleTextView.setTextColor(Color.WHITE)
            revTextView.setTextColor(Color.WHITE)
        } else {
            titleTextView.setTextColor(Color.BLACK)
            subTitleTextView.setTextColor(Color.BLACK)
            revTextView.setTextColor(Color.BLACK)
        }
        return view
    }

    private fun isColorDark(color: Int): Boolean {
        val darkness = 1 - (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255
        return darkness >= 0.5
    }
}