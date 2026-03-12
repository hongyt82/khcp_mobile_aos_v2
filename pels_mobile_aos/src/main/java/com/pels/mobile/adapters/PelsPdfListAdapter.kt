package com.pels.mobile.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import androidx.lifecycle.MutableLiveData
import com.pels.mobile.R
import com.pels.mobile.api.data.PdfItemInfo

class PelsPdfListAdapter(
    private val context: Context,
    private var items: List<PdfItemInfo>,
    private val eventSelectedItem: MutableLiveData<PdfItemInfo>
) : BaseAdapter() {

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): PdfItemInfo = items[position]

    override fun getItemId(position: Int): Long = items[position].id.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view: View
        val holder: ViewHolder

        if (convertView == null) {
            view = LayoutInflater.from(context)
                .inflate(R.layout.item_pdf_list_row, parent, false)

            holder = ViewHolder(
                tvType = view.findViewById(R.id.tvType),
                tvDocName = view.findViewById(R.id.tvDocName),
                tvName = view.findViewById(R.id.tvName),
                tvDepartment = view.findViewById(R.id.tvDepartment),
                tvFileSize = view.findViewById(R.id.tvFileSize)
            )
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        val item = getItem(position)

        holder.tvType.text = item.doc_type ?: "-"
        holder.tvDocName.text = item.doc_name ?: "-"
        holder.tvName.text = item.original_name ?: "-"
        holder.tvDepartment.text = item.department?.toString() ?: "-"
        holder.tvFileSize.text = formatFileSize(item.file_size)

        return view
    }

    fun updateData(newItems: List<PdfItemInfo>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> context.getString(R.string.size_bytes, size.toInt())
            size < 1024 * 1024 -> context.getString(R.string.size_kb, (size / 1024).toInt())
            else -> context.getString(R.string.size_mb, size / 1024f / 1024f)
        }
    }

    private data class ViewHolder(
        val tvType: TextView,
        val tvDocName: TextView,
        val tvName: TextView,
        val tvDepartment: TextView,
        val tvFileSize: TextView
    )
}
