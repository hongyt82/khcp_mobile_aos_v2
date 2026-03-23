package com.pels.mobile.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.MutableLiveData
import com.pels.mobile.R
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.ViewLayoutInfo

class PelsPdfListAdapter(
    private val context: Context,
    private var items: MutableList<DownloadedDocumentInfo>,
    private val gridView: android.widget.GridView
) : BaseAdapter() {
    private val selectedItems = mutableSetOf<Long>() // TST_UNQ_KY_VAL 기준

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): DownloadedDocumentInfo = items[position]

    override fun getItemId(position: Int): Long = items[position].docInfo.TST_UNQ_KY_VAL?.toLong() ?: -1

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view: View
        val holder: ViewHolder

        if (convertView == null) {
            view = LayoutInflater.from(context)
                .inflate(R.layout.item_pdf_list_box, parent, false)

            holder = ViewHolder(
                tvProjectName = view.findViewById(R.id.tvProjectName) as TextView,
                tvDocNumber = view.findViewById(R.id.tvDocNumber) as TextView,
                tvDocName = view.findViewById(R.id.tvDocName) as TextView,
                tvPeriod = view.findViewById(R.id.tvPeriod) as TextView,
                tvUserName = view.findViewById(R.id.tvUserName) as TextView,
                tvProjectState = view.findViewById(R.id.tvProjectState) as TextView,
                tvCreateDate = view.findViewById(R.id.tvCreateDate) as TextView,
                layoutChangeNum = view.findViewById(R.id.layoutChangeNum) as LinearLayout,
                tvChangeNum = view.findViewById(R.id.tvChangeNum) as TextView,
                layoutInfo = view.findViewById(R.id.layoutInfo) as LinearLayout,
                checkBox = view.findViewById(R.id.checkBox) as CheckBox,
                ivUpdateStatus = view.findViewById(R.id.ivUpdateStatus) as ImageView
            )
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        val item = getItem(position)

        holder.tvProjectName.text = item.docInfo.TITL_NM ?: "-"
        holder.tvDocNumber.text = item.docInfo.PRCDOC_NO ?: "-"
        holder.tvDocName.text = item.docInfo.PRCDOC_NM ?: "-"
        holder.tvPeriod.text = item.docInfo.CHCK_DT ?: "0000.00.00 ~ 0000.00.00"
        holder.tvUserName.text = item.docInfo.CHKPR_FNM ?: "-"
        holder.tvProjectState.text = "(${item.docInfo.PRSTS_CFY_NM ?: "-" })"
        holder.tvCreateDate.text = item.docInfo.FM_RG_DT ?: "0000.00.00"
        //holder.tvTestName.text = item.TITL_NM ?: "-"

        val imageResId = when (item.updateStatus) {
            "S" -> R.drawable.circle_yellow
            "E" -> R.drawable.circle_red
            else -> R.drawable.circle_green
        }

        holder.ivUpdateStatus.setImageResource(imageResId)


        val id = item.docInfo.TST_UNQ_KY_VAL?.toLong() ?: -1
        // 기존 리스너 제거 (재사용 대응)
        holder.checkBox.setOnCheckedChangeListener(null)

        // 상태 반영
        holder.checkBox.isChecked = selectedItems.contains(id)

        // 체크 이벤트
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                selectedItems.add(id)
            } else {
                selectedItems.remove(id)
            }
        }

        holder.layoutInfo.setOnClickListener {
            gridView.performItemClick(
                view,               // 클릭된 뷰
                position,           // 위치
                getItemId(position) // id
            )
        }

        return view
    }

    fun getSelectedItems(): List<DownloadedDocumentInfo> {
        return items.filter {
            selectedItems.contains(it.docInfo.TST_UNQ_KY_VAL?.toLong())
        }
    }

    data class ViewHolder(
        val tvProjectName: TextView,
        val tvDocNumber: TextView,
        val tvDocName: TextView,
        val tvPeriod: TextView,
        val tvUserName: TextView,
        val tvProjectState: TextView,
        val tvCreateDate: TextView,
        val layoutChangeNum: View,
        val tvChangeNum: TextView,
        val layoutInfo: View,
        val checkBox: CheckBox,
        val ivUpdateStatus: ImageView
    )
}


