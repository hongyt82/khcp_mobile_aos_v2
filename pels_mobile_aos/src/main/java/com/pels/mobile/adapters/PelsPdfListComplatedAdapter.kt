package com.pels.mobile.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import com.pels.mobile.R
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.ExamItem

class PelsPdfListComplatedAdapter(
    private val context: Context,
    private var items: MutableList<DownloadedDocumentInfo>
) : BaseAdapter() {
    private val selectedItems = mutableSetOf<Long>() // CHCK_SNO 기준

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): DownloadedDocumentInfo = items[position]

    override fun getItemId(position: Int): Long = items[position].docInfo.CHCK_SNO?.toLong() ?: 0

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view: View
        val holder: ViewHolder

        if (convertView == null) {
            view = LayoutInflater.from(context)
                .inflate(R.layout.item_pdf_list_complated_row, parent, false)

            holder = ViewHolder(
                ivStack = view.findViewById(R.id.ivStack) as ImageView,
                tvUploadStatus = view.findViewById(R.id.tvUploadStatus) as TextView,
                tvType = view.findViewById(R.id.tvType) as TextView,
                tvProjectName = view.findViewById(R.id.tvProjectName) as TextView,
                tvDocNumber = view.findViewById(R.id.tvDocNumber) as TextView,
                tvDocName = view.findViewById(R.id.tvDocName) as TextView,
                tvPeriod = view.findViewById(R.id.tvPeriod) as TextView,
                tvUserName = view.findViewById(R.id.tvUserName) as TextView,
                tvCreateDate = view.findViewById(R.id.tvCreateDate) as TextView,
                tvCheckSno = view.findViewById(R.id.tvCheckSno) as TextView,
                tvCompletedDate = view.findViewById(R.id.tvCompletedDate) as TextView
            )
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        val item = getItem(position)

        holder.ivStack.setImageResource( when(item.updateStatus){
            "W" -> R.drawable.stack_wating
            "S" -> R.drawable.stack_sending
            "E" -> R.drawable.stack_fail
            else -> R.drawable.stack_completed
        })

        holder.tvUploadStatus.text = when(item.updateStatus){
            "W" -> "대기중"
            "S" -> "전송 중"
            "E" -> "전송 실패"
            else -> "전송 완료"
        }

        holder.tvUploadStatus.setTextColor(when(item.updateStatus){
            "W" -> 0xFF1F2A44.toInt()
            "S" -> 0xFFD89614.toInt()
            "E" -> 0xFFC73E3E.toInt()
            else -> 0xFF0E7C3A.toInt()
        })

        holder.tvUploadStatus.setBackgroundResource(when(item.updateStatus){
            "W" -> R.drawable.border_fill_wating
            "S" -> R.drawable.border_fill_sending
            "E" -> R.drawable.border_fill_fail
            else -> R.drawable.border_fill_completed
        })

        holder.tvProjectName.text = item.docInfo.CHCK_TITL ?: "-"
        holder.tvType.text = item.docInfo.DOC_TYP_CD ?: "-"
        holder.tvDocNumber.text = item.docInfo.PRCDOC_NO ?: "-"
        holder.tvDocName.text = getDocName(item)
        holder.tvPeriod.text = item.docInfo.CHCK_DT ?: "0000.00.00 ~ 0000.00.00"
        holder.tvUserName.text = item.docInfo.CHKPR_FNM ?: "-"
        holder.tvCreateDate.text = item.docInfo.FM_RG_DT ?: "0000.00.00"
        holder.tvCheckSno.text = "${item.docInfo.CHCK_SNO}"
        holder.tvCompletedDate.text = formatCompletedDate(item.docInfo.COMPLETED_DT)


//        val imageResId = when (item.updateStatus) {
//            "S" -> R.drawable.circle_yellow
//            "E" -> R.drawable.circle_red
//            else -> R.drawable.circle_green
//        }
//
//        holder.ivUpdateStatus.setImageResource(imageResId)

        return view
    }

    private fun getDocName(item: DownloadedDocumentInfo): String {
        if (item.docInfo.PRCDOC_NM.isNullOrEmpty()) {
            if(item.docInfo.FRM_NM.isNullOrEmpty()) {
                return "-"
            }
            return item.docInfo.FRM_NM
        }

        return item.docInfo.PRCDOC_NM
    }

    fun getSelectedItems(): List<DownloadedDocumentInfo> {
        return items.filter {
            selectedItems.contains(it.docInfo.CHCK_SNO)
        }
    }

    /**
     * 완료일시 표시용. ISO(`yyyy-MM-ddTHH:mm:ss...`)는 분 단위(16자)까지 표시하고,
     * null·짧은 값은 잘라내지 않아 [StringIndexOutOfBoundsException]을 방지한다.
     */
    private fun formatCompletedDate(raw: String?): String {
        if (raw.isNullOrBlank()) return "0000.00.00"
        if (!raw.contains("T")) return raw
        val normalized = raw.replace("T", " ").trim()
        return if (normalized.length >= 16) normalized.substring(0, 16) else normalized
    }

    data class ViewHolder(
        val ivStack: ImageView,
        val tvUploadStatus: TextView,
        val tvType: TextView,
        val tvDocNumber: TextView,
        val tvDocName: TextView,
        val tvProjectName: TextView,
        val tvUserName: TextView,
        val tvPeriod: TextView,
        val tvCreateDate: TextView,
        val tvCheckSno: TextView,
        val tvCompletedDate: TextView
    )
}


