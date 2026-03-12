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
import com.procedure.mobile.data.WordsItem

class WordsListItemAdapter(context: Context, private val items: List<WordsItem>, private var inputWords: String) :
    ArrayAdapter<WordsItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val item = items[position]

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.list_item_words, parent, false)

        val title = view.findViewById<TextView>(R.id.title)
        title.text = item.WRGD_CTT

        val defaultColor = ContextCompat.getColor(context, R.color.item_background)
        view.setBackgroundColor(defaultColor)

        val drawable =
            ContextCompat.getDrawable(context, R.drawable.border_item) as GradientDrawable
        drawable.setColor(defaultColor)
        view.background = drawable

        if (inputWords.isNotEmpty() && inputWords.contains(item.WRGD_CTT.trim())) {
            view.setBackgroundResource(R.drawable.border_item_my)
        }

        return view
    }

    fun changeBackground(inputWords: String) {
        this.inputWords = inputWords
        notifyDataSetChanged()
    }
}