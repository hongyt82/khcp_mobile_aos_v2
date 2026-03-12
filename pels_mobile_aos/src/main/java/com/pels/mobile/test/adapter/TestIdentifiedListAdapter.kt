package com.pels.mobile.test.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pels.mobile.adapters.base.PelsIdentifiedListAdapterBase
import com.pels.mobile.datas.IdentifiedItem
import com.pels.mobile.databinding.ItemTestIdentifiedListBinding
import com.pels.mobile.test.viewmodel.TestListEntry

/**
 * Identified List 테스트 전용 Adapter.
 */
class TestIdentifiedListAdapter(
    private val onItemClick: (IdentifiedItem<TestListEntry>) -> Unit,
    private val onSelectionChanged: (Long, Boolean) -> Unit
) : PelsIdentifiedListAdapterBase<TestListEntry, TestIdentifiedListAdapter.VH>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemTestIdentifiedListBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VH(b, onItemClick, onSelectionChanged) { pos -> getItemOrNull(pos) }
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItemAt(position), isSelected(position))
    }

    override fun onUpdateSelection(holder: VH, position: Int, isSelected: Boolean) {
        holder.updateSelection(isSelected)
    }

    class VH(
        private val b: ItemTestIdentifiedListBinding,
        private val onItemClick: (IdentifiedItem<TestListEntry>) -> Unit,
        private val onSelectionChanged: (Long, Boolean) -> Unit,
        private val getItemAtPosition: (Int) -> IdentifiedItem<TestListEntry>?
    ) : RecyclerView.ViewHolder(b.root) {

        fun bind(identified: IdentifiedItem<TestListEntry>, isSelected: Boolean) {
            val item = identified.item
            b.tvId.text = "id=${identified.listAdapterId}"
            b.tvCode.text = item.code
            b.tvName.text = item.name
            b.cbSelect.isChecked = isSelected
            b.cbSelect.setOnCheckedChangeListener { _, checked ->
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) getItemAtPosition(pos)?.let {
                    onSelectionChanged(
                        it.listAdapterId,
                        checked
                    )
                }
            }
            b.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) getItemAtPosition(pos)?.let { onItemClick(it) }
            }
        }

        fun updateSelection(isSelected: Boolean) {
            b.cbSelect.setOnCheckedChangeListener(null)
            b.cbSelect.isChecked = isSelected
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

