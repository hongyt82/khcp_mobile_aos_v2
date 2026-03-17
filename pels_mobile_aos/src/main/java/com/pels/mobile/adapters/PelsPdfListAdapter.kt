package com.pels.mobile.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.MutableLiveData
import com.pels.mobile.R
import com.pels.mobile.adapters.PSPdfListAdapter.ViewHolder
import com.pels.mobile.api.data.PdfItemInfo
import com.pels.mobile.datas.DownloadedDocumentInfo

class PelsPdfListAdapter(
    private val context: Context,
    private var items: List<DownloadedDocumentInfo>,
    private val eventSelectedItem: MutableLiveData<DownloadedDocumentInfo>
) : BaseAdapter() {

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): DownloadedDocumentInfo = items[position]

    override fun getItemId(position: Int): Long = items[position].docInfo.TST_UNQ_KY_VAL?.toLong() ?: -1

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view: View
        val holder: ViewHolder

        if (convertView == null) {
            view = LayoutInflater.from(context)
                .inflate(R.layout.item_ps_pdflist_box, parent, false)

//            holder = ViewHolder(
//                tvType = view.findViewById(R.id.tvType),
//                tvDocName = view.findViewById(R.id.tvDocName),
//                tvName = view.findViewById(R.id.tvName),
//                tvDepartment = view.findViewById(R.id.tvDepartment),
//                tvFileSize = view.findViewById(R.id.tvFileSize)
//            )
            holder = ViewHolder(
                tvProjectName = view.findViewById(R.id.tvProjectName) as TextView,
                tvDocNumber = view.findViewById(R.id.tvDocNumber) as TextView,
                tvDocName = view.findViewById(R.id.tvDocName) as TextView,
                tvPeriod = view.findViewById(R.id.tvPeriod) as TextView,
                tvUserName = view.findViewById(R.id.tvUserName) as TextView,
                tvProjectState = view.findViewById(R.id.tvProjectState) as TextView,
                tvCreateDate = view.findViewById(R.id.tvCreateDate) as TextView,
                layoutChangeNum = view.findViewById(R.id.layoutChangeNum) as LinearLayout,
                tvChangeNum = view.findViewById(R.id.tvChangeNum) as TextView
            )
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        val item = getItem(position)

//        holder.tvType.text = item.doc_type ?: "-"
//        holder.tvDocName.text = item.doc_name ?: "-"
//        holder.tvName.text = item.original_name ?: "-"
//        holder.tvDepartment.text = item.department?.toString() ?: "-"
//        holder.tvFileSize.text = formatFileSize(item.file_size)

        holder.tvProjectName.text = item.docInfo.TITL_NM ?: "-"
        holder.tvDocNumber.text = item.docInfo.PRCDOC_NO ?: "-"
        holder.tvDocName.text = item.docInfo.PRCDOC_NM ?: "-"
        holder.tvPeriod.text = item.docInfo.CHCK_DT ?: "0000.00.00 ~ 0000.00.00"
        holder.tvUserName.text = item.docInfo.CHKPR_FNM ?: "-"
        holder.tvProjectState.text = "(${item.docInfo.PRSTS_CFY_NM ?: "-" })"
        holder.tvCreateDate.text = item.docInfo.FM_RG_DT ?: "0000.00.00"
        //holder.tvTestName.text = item.TITL_NM ?: "-"

        return view
    }

    fun updateData(newItems: List<DownloadedDocumentInfo>) {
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

//    private data class ViewHolder(
//        val tvType: TextView,
//        val tvDocName: TextView,
//        val tvName: TextView,
//        val tvDepartment: TextView,
//        val tvFileSize: TextView
//    )

    private data class ViewHolder(
        val tvProjectName: TextView,
        val tvDocNumber: TextView,
        val tvDocName: TextView,
        val tvPeriod: TextView,
        val tvUserName: TextView,
        val tvProjectState: TextView,
        val tvCreateDate: TextView,
        val layoutChangeNum: View,
        val tvChangeNum: TextView
    )
}


