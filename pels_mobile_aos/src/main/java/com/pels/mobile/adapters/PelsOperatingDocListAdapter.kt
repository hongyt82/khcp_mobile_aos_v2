package com.pels.mobile.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pels.mobile.adapters.base.PelsIdentifiedListAdapterBase
import com.pels.mobile.datas.IdentifiedItem
import com.pels.mobile.datas.OperatingDocItem
import com.pels.mobile.databinding.ItemOperatingDocBinding

/**
 * 운영절차서 조회 화면의 검색 결과 리스트(문서번호/부분/버전/긴 이름)를 표시하는 ListAdapter.
 * [PelsIdentifiedListAdapterBase]를 상속해 [IdentifiedItem]·stable id를 사용하며, 선택 기능은 사용하지 않는다.
 */
class PelsOperatingDocListAdapter(
    private val onItemClick: (IdentifiedItem<OperatingDocItem>) -> Unit
) : PelsIdentifiedListAdapterBase<OperatingDocItem, PelsOperatingDocListAdapter.VH>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemOperatingDocBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b, onItemClick) { pos -> getItemOrNull(pos) }
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItemAt(position))
    }

    class VH(
        private val b: ItemOperatingDocBinding,
        private val onItemClick: (IdentifiedItem<OperatingDocItem>) -> Unit,
        private val getItemAtPosition: (Int) -> IdentifiedItem<OperatingDocItem>?
    ) : RecyclerView.ViewHolder(b.root) {

        fun bind(identified: IdentifiedItem<OperatingDocItem>) {
            val item = identified.item
            b.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) getItemAtPosition(pos)?.let { onItemClick(it) }
            }
            b.tvDocNo.text = item.docNo
            b.tvPart.text = item.part
            b.tvVersion.text = item.version
            b.tvLongName.text = item.longName
        }
    }
}
