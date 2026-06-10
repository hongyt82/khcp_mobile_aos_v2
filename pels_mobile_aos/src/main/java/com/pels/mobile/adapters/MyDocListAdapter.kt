package com.pels.mobile.adapters

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import com.pels.mobile.R
import com.pels.mobile.datas.ExamItem

class MyDocListAdapter (
    private val context: Context,
    private var items: List<ExamItem>
) : BaseAdapter() {

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): ExamItem = items[position]

    override fun getItemId(position: Int): Long = items[position].CHCK_SNO ?: -1

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view: View
        val holder: ViewHolder

        if (convertView == null) {
            view = LayoutInflater.from(context).inflate(R.layout.item_mydoc_list_row, parent, false)
            holder = ViewHolder(
                ivStack = view.findViewById(R.id.ivStack) as ImageView,
                tvDownloadStatus = view.findViewById(R.id.tvDownloadStatus) as TextView,
                tvProjectName = view.findViewById(R.id.tvProjectName) as TextView,
                tvDocNumber = view.findViewById(R.id.tvDocNumber) as TextView,
                tvDocName = view.findViewById(R.id.tvDocName) as TextView,
                tvPeriod = view.findViewById(R.id.tvPeriod) as TextView,
                tvUserName = view.findViewById(R.id.tvUserName) as TextView,
                tvProjectState = view.findViewById(R.id.tvProjectState) as TextView,
                tvCreateDate = view.findViewById(R.id.tvCreateDate) as TextView,
                tvType = view.findViewById(R.id.tvType) as TextView,
                tvCheckSno = view.findViewById(R.id.tvCheckSno) as TextView
            )
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        val item = getItem(position)



        holder.tvProjectName.text = item.CHCK_TITL ?: "-"
        holder.tvDocNumber.text = item.PRCDOC_NO ?: "-"
        holder.tvDocName.text = getDocName(item)
        holder.tvPeriod.text = item.CHCK_DT ?: "0000.00.00 ~ 0000.00.00"
        holder.tvType.text = item.DOC_TYP_CD ?: "-"
        holder.tvUserName.text = item.CHKPR_FNM ?: "-"
        holder.tvProjectState.text = "(${item.PRSTS_CFY_NM ?: "-" })"
        holder.tvProjectState.setTextColor(
            if (item.PRSTS_CFY == "C") Color.RED
            else if (item.PRSTS_CFY == "F") Color.BLUE
            else Color.BLACK)
        holder.tvCreateDate.text = item.FM_RG_DT ?: "0000.00.00"
        holder.tvCheckSno.text = "${item.CHCK_SNO}"
        setDownloadStatus(item.isDownloadCompleted, holder)


        return view
    }

    private fun getDocName(item: ExamItem): String {
        if (item.PRCDOC_NM.isNullOrEmpty()) {
            if(item.FRM_NM.isNullOrEmpty()) {
                return "-"
            }
            return item.FRM_NM
        }

        return item.PRCDOC_NM
    }

    private fun setDownloadStatus(isDownloadCompleted: Boolean, holder: ViewHolder){
        if (!isDownloadCompleted) {
            holder.ivStack.setImageResource(R.drawable.stack_wating)
            holder.tvDownloadStatus.setBackgroundResource(R.drawable.border_fill_wating)
            holder.tvDownloadStatus.setText("다운로드 가능")
            holder.tvDownloadStatus.setTextColor(0xFF1F2A44.toInt())

        }else{
            holder.ivStack.setImageResource(R.drawable.stack_completed)
            holder.tvDownloadStatus.setBackgroundResource(R.drawable.border_fill_completed)
            holder.tvDownloadStatus.text = "다운로드 완료"
            holder.tvDownloadStatus.setTextColor(0xFF0E7C3A.toInt())
        }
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

    fun updateDownloadStatus(chckSno: Long, status: String, listView: ListView, isDownloadCompleted: Boolean) {
        val index = items.indexOfFirst { it.CHCK_SNO == chckSno }
        if (index == -1) return

        items[index].STATUS = status

        val first = listView.firstVisiblePosition
        val last = listView.lastVisiblePosition

        if (index in first..last) {
            val view = listView.getChildAt(index - first)
            val holder = view.tag as MyDocListAdapter.ViewHolder
            setDownloadStatus(isDownloadCompleted, holder)
        } else {
            notifyDataSetChanged()
        }
    }

    private data class ViewHolder(
        val ivStack: ImageView,
        val tvDownloadStatus: TextView,
        val tvProjectName: TextView,
        val tvDocNumber: TextView,
        val tvDocName: TextView,
        val tvPeriod: TextView,
        val tvUserName: TextView,
        val tvProjectState: TextView,
        val tvCreateDate: TextView,
        val tvType: TextView,
        val tvCheckSno: TextView
    )
}
