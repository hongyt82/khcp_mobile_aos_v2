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
    private var items: MutableList<DownloadedDocumentInfo>
) : BaseAdapter() {

    data class CheckedItemInfo(
        val position: Int,
        val CHCK_SNO: Long,
        val PWPL_ID:String,
        val checked: Boolean
    )

    var listenerCheckedItem:((CheckedItemInfo)->Unit)? = null
    private val selectedItems = mutableSetOf<Long>() // CHCK_SNO 기준

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): DownloadedDocumentInfo = items[position]

    override fun getItemId(position: Int): Long = items[position].docInfo.CHCK_SNO?.toLong() ?: 0

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view: View
        val holder: ViewHolder

        if (convertView == null) {
            view = LayoutInflater.from(context)
                .inflate(R.layout.item_pdf_list_row, parent, false)

            holder = ViewHolder(
                tvType = view.findViewById(R.id.tvType) as TextView,
                tvProjectName = view.findViewById(R.id.tvProjectName) as TextView,
                tvDocNumber = view.findViewById(R.id.tvDocNumber) as TextView,
                tvDocName = view.findViewById(R.id.tvDocName) as TextView,
                tvPeriod = view.findViewById(R.id.tvPeriod) as TextView,
                tvUserName = view.findViewById(R.id.tvUserName) as TextView,
                tvCreateDate = view.findViewById(R.id.tvCreateDate) as TextView,
                checkBox = view.findViewById(R.id.checkBox) as ImageView,
                tvCheckSno = view.findViewById(R.id.tvCheckSno) as TextView
            )
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        val item = getItem(position)

        holder.tvProjectName.text = item.docInfo.CHCK_TITL ?: "-"
        holder.tvType.text = item.docInfo.DOC_TYP_CD ?: "-"
        holder.tvDocNumber.text = item.docInfo.PRCDOC_NO ?: "-"
        holder.tvDocName.text = getDocName(item)
        holder.tvPeriod.text = item.docInfo.CHCK_DT ?: "0000.00.00 ~ 0000.00.00"
        holder.tvUserName.text = item.docInfo.CHKPR_FNM ?: "-"
        holder.tvCreateDate.text = item.docInfo.FM_RG_DT ?: "0000.00.00"
        holder.tvCheckSno.text = "${item.docInfo.CHCK_SNO}"


//        val imageResId = when (item.updateStatus) {
//            "S" -> R.drawable.circle_yellow
//            "E" -> R.drawable.circle_red
//            else -> R.drawable.circle_green
//        }
//
//        holder.ivUpdateStatus.setImageResource(imageResId)


        val id = item.docInfo.CHCK_SNO ?: -1
//        // 기존 리스너 제거 (재사용 대응)
//        holder.checkBox.setOnCheckedChangeListener(null)

        // 상태 반영
        holder.checkBox.isSelected = selectedItems.contains(id)
        redrawCheckBox(holder.checkBox)

        // 체크 이벤트
        holder.checkBox.setOnClickListener {
            val isChecked = !holder.checkBox.isSelected
            holder.checkBox.isSelected = isChecked
            redrawCheckBox(holder.checkBox)

            if (isChecked) {
                selectedItems.add(id)
            } else {
                selectedItems.remove(id)
            }
            listenerCheckedItem?.apply {
                val item = getItem(position)
                val itemInfo = CheckedItemInfo(
                    position,
                    item.docInfo.CHCK_SNO,
                    item.docInfo.PWPL_ID?:"",
                    isChecked
                )
                invoke(itemInfo)
            }

        }
//        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
//            if (isChecked) {
//                selectedItems.add(id)
//            } else {
//                selectedItems.remove(id)
//            }
//
//            listenerCheckedItem?.apply {
//                val item = getItem(position)
//                val itemInfo = CheckedItemInfo(
//                    position,
//                    item.docInfo.CHCK_SNO,
//                    item.docInfo.PWPL_ID?:"",
//                    isChecked
//                )
//                invoke(itemInfo)
//            }
//        }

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

    fun redrawCheckBox(ivCb: ImageView){
        ivCb.setImageResource(if(ivCb.isSelected) R.drawable.ic_checkbox_checked
            else R.drawable.ic_checkbox_unchecked
        )
    }

    fun getSelectedItems(): List<DownloadedDocumentInfo> {
        return items.filter {
            selectedItems.contains(it.docInfo.CHCK_SNO)
        }
    }

    data class ViewHolder(
        val tvType: TextView,
        val tvDocNumber: TextView,
        val tvDocName: TextView,
        val tvProjectName: TextView,
        val tvUserName: TextView,
        val tvPeriod: TextView,
        val tvCreateDate: TextView,
        val checkBox: ImageView,
        val tvCheckSno: TextView
    )
}


