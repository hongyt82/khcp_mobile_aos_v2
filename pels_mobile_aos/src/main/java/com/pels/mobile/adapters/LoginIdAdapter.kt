package com.pels.mobile.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import com.pels.mobile.R

class LoginIdAdapter(
    context: Context,
    private val items: List<String>
) : ArrayAdapter<String>(
    context,
    R.layout.item_dropdown_login_id,
    items
) {

    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup
    ): View {

        return createView(position, convertView, parent)
    }

    override fun getDropDownView(
        position: Int,
        convertView: View?,
        parent: ViewGroup
    ): View {

        return createView(position, convertView, parent)
    }

    private fun createView(
        position: Int,
        convertView: View?,
        parent: ViewGroup
    ): View {

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(
                R.layout.item_dropdown_login_id,
                parent,
                false
            )

        val tvId = view.findViewById<TextView>(R.id.tvId)
        //val image = view.findViewById<ImageView>(R.id.imageView2)

        tvId.text = items[position]

        //image.setImageResource(R.drawable.ic_clock)

        return view
    }
}