package com.pels.mobile.adapters

import android.view.LayoutInflater
import com.pels.mobile.adapters.base.PelsIdentifiedListAdapterBase
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pels.mobile.datas.IdentifiedItem
import com.pels.mobile.datas.OperatingDocPdfItem
import com.pels.mobile.databinding.ItemOperatingDocPdfBinding

/**
 * 운영절차서 상세 화면에서 첨부 PDF 목록(선택/유형/파일이름)을 표시하는 ListAdapter.
 * [PelsIdentifiedListAdapterBase]를 상속해 [IdentifiedItem]·stable id를 공통 처리하고,
 * 선택 상태는 아이템 필드([OperatingDocPdfItem.selected])로만 다룬다.
 */
class PelsOperatingDocPdfListAdapter(
    private val onSelectionChanged: (Long, Boolean) -> Unit
) : PelsIdentifiedListAdapterBase<OperatingDocPdfItem, PelsOperatingDocPdfListAdapter.VH>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b =
            ItemOperatingDocPdfBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b, onSelectionChanged) { pos -> getItemOrNull(pos) }
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItemAt(position))
    }

    class VH(
        private val b: ItemOperatingDocPdfBinding,
        private val onSelectionChanged: (Long, Boolean) -> Unit,
        private val getItemAtPosition: (Int) -> IdentifiedItem<OperatingDocPdfItem>?
    ) : RecyclerView.ViewHolder(b.root) {
        fun bind(identified: IdentifiedItem<OperatingDocPdfItem>) {
            val item = identified.item
            b.cbSelect.isChecked = item.selected
            b.tvType.text = item.type
            b.tvFileName.text = item.fileName
            b.cbSelect.setOnCheckedChangeListener { _, checked ->
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) getItemAtPosition(pos)?.let {
                    onSelectionChanged(
                        it.listAdapterId,
                        checked
                    )
                }
            }
        }
    }
}
