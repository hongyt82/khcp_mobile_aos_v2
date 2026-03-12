package com.procedure.mobile.psTest.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.MutableLiveData
import com.procedure.mobile.R
import com.procedure.mobile.psTest.api.ExamItem

class PSPdfListAdapter (
    private val context: Context,
    private var items: List<ExamItem>
) : BaseAdapter() {

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): ExamItem = items[position]

    override fun getItemId(position: Int): Long = items[position].FRM_UNQ_KY_VAL?.toLong() ?: -1

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view: View
        val holder: ViewHolder

        if (convertView == null) {
//            view = LayoutInflater.from(context)
//                .inflate(R.layout.item_ps_pdflist, parent, false)
//
//            holder = ViewHolder(
//                tvType = view.findViewById(R.id.tvType) as TextView,
//                tvDocName = view.findViewById(R.id.tvDocName) as TextView,
//                tvName = view.findViewById(R.id.tvName) as TextView,
//                tvCHKPR_FNM = view.findViewById(R.id.tvCHKPR_FNM) as TextView,
//                tvPRSTS_CFY_NM = view.findViewById(R.id.tvPRSTS_CFY_NM) as TextView,
//                tvCheckDT = view.findViewById(R.id.tvCheckDT) as TextView,
//                tvRegTime = view.findViewById(R.id.tvRegTime) as TextView,
//                tvTestName = view.findViewById(R.id.tvTestName) as TextView
//            )
//            view.tag = holder
            view = LayoutInflater.from(context).inflate(R.layout.item_ps_pdflist_box, parent, false)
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

        holder.tvProjectName.text = item.TITL_NM ?: "-"
        holder.tvDocNumber.text = item.PRCDOC_NO ?: "-"
        holder.tvDocName.text = item.PRCDOC_NM ?: "-"
        holder.tvPeriod.text = item.CHCK_DT ?: "0000.00.00 ~ 0000.00.00"
        holder.tvUserName.text = item.CHKPR_FNM ?: "-"
        holder.tvProjectState.text = "(${item.PRSTS_CFY_NM ?: "-" })"
        holder.tvCreateDate.text = item.FM_RG_DT ?: "0000.00.00"
        //holder.tvTestName.text = item.TITL_NM ?: "-"


        return view
    }

    fun updateData(newItems: List<ExamItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> "${size}B"
            size < 1024 * 1024 -> "${size / 1024}KB"
            else -> String.format("%.1fMB", size / 1024f / 1024f)
        }
    }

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

//    private data class ViewHolder(
//        val tvType: TextView,
//        val tvDocName: TextView,
//        val tvName: TextView,
//        val tvCHKPR_FNM: TextView,
//        val tvPRSTS_CFY_NM: TextView,
//        val tvCheckDT: TextView,
//        val tvRegTime: TextView,
//        val tvTestName: TextView
//    )
}
