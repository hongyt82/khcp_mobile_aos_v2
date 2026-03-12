package com.pels.mobile.adapters.base

import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.pels.mobile.datas.IdentifiedItem

/**
 * [IdentifiedItem] 리스트를 다루는 ListAdapter 공통 베이스.
 * 일괄 부여된 [listAdapterId] 기준으로 stable id·선택·갱신을 공통 처리하고,
 * 하위에서 뷰 타입별 ViewHolder·바인딩만 구현하면 된다.
 *
 * - **Stable ID**: [IdentifiedItem.listAdapterId]를 그대로 사용.
 * - **선택**: [setSelectedIds]로 선택 집합 관리, [PAYLOAD_SELECTION]으로 선택만 갱신. 선택 UI 없으면 [onUpdateSelection] 미구현.
 * - **클릭/콜백**: [bindingAdapterPosition] + [getItemOrNull]로 현재 아이템 조회 후 전달 권장.
 *
 * **확장 방법**: T(원본 아이템), VH 정의 후 [onCreateViewHolder], [onBindViewHolder] 구현.
 * 선택 체크박스가 있으면 [onUpdateSelection]에서 체크 상태만 갱신.
 *
 * @param T 원본 아이템 타입 (리스트 요소는 [IdentifiedItem][IdentifiedItem]<T>)
 * @param VH ViewHolder 타입
 */
abstract class PelsIdentifiedListAdapterBase<T, VH : RecyclerView.ViewHolder> :
    PelsListAdapterBase<IdentifiedItem<T>, VH>(IdentifiedItemDiffCallback<T>()) {

    /** 선택된 아이템의 listAdapterId 집합. 하위에서 바인딩 시 체크 상태 등에 사용. */
    private var selectedIds: Set<Long> = emptySet()

    /** 선택 집합 갱신. 변경 시에만 [PAYLOAD_SELECTION]으로 갱신한다. */
    fun setSelectedIds(ids: Set<Long>) {
        if (ids == selectedIds) return
        this.selectedIds = ids
        notifyItemRangeChanged(0, itemCount, PAYLOAD_SELECTION)
    }

    /** 현재 선택 집합 (읽기 전용). */
    protected fun getSelectedIds(): Set<Long> = selectedIds

    /** 해당 position의 아이템이 선택되어 있는지. */
    protected fun isSelected(position: Int): Boolean =
        position in 0 until itemCount && selectedIds.contains(getItemAt(position).listAdapterId)

    final override fun getItemIdForItem(item: IdentifiedItem<T>): Long = item.listAdapterId

    /** payload가 [PAYLOAD_SELECTION]일 때만 선택 UI 갱신. 필요 시 하위에서 오버라이드. */
    override fun onBindViewHolderWithPayloads(
        holder: VH,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.contains(PAYLOAD_SELECTION)) {
            onUpdateSelection(holder, position, isSelected(position))
        } else {
            super.onBindViewHolderWithPayloads(holder, position, payloads)
        }
    }

    /**
     * 선택 상태만 바뀌었을 때 호출. 체크박스 등 선택 UI만 갱신하면 된다.
     * 선택 UI가 없으면 오버라이드하지 않아도 된다.
     */
    protected open fun onUpdateSelection(holder: VH, position: Int, isSelected: Boolean) {
        onBindViewHolder(holder, position)
    }

    companion object {
        /** 선택 상태 변경 시 [notifyItemRangeChanged]에 넘기는 payload. */
        const val PAYLOAD_SELECTION = "selection"
    }
}

/** [IdentifiedItem]용 Diff: listAdapterId로 동일성, item으로 내용 비교. */
private class IdentifiedItemDiffCallback<T> : DiffUtil.ItemCallback<IdentifiedItem<T>>() {
    override fun areItemsTheSame(a: IdentifiedItem<T>, b: IdentifiedItem<T>) =
        a.listAdapterId == b.listAdapterId

    override fun areContentsTheSame(a: IdentifiedItem<T>, b: IdentifiedItem<T>) =
        a.item == b.item
}
