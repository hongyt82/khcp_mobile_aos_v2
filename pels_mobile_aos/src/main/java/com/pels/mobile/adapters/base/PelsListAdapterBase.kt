package com.pels.mobile.adapters.base

import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

/**
 * RecyclerView [ListAdapter] 상위 프레임.
 *
 * 목록 데이터의 diff 계산·제출([submitList])과 ViewHolder 생성·바인딩을 공통으로 두고,
 * 구체적인 아이템 타입·ViewHolder·Diff 정책은 하위 클래스에서 구현한다.
 *
 * - **Stable ID**: [getItemIdForItem]로 아이템별 고유 id를 제공하면, 리스트 갱신 후에도
 *   클릭·애니메이션 시 올바른 아이템이 매칭되도록 [setHasStableIds]를 사용한다.
 * - **클릭 시 id 불일치 방지**: 클릭/콜백 시에는 바인딩 시점의 아이템이 아니라
 *   [bindingAdapterPosition]으로 **현재** [getItem]을 조회해 전달하는 것을 권장한다.
 *
 * ListAdapter에 기능이 추가될 때마다 이 베이스에 선언하고, 하위 구현체에서 상속해 전개한다.
 *
 * @param T 리스트 아이템 타입
 * @param VH [RecyclerView.ViewHolder] 하위 타입
 * @param diffCallback 아이템 동일성·내용 비교용 [DiffUtil.ItemCallback]. 하위에서 정의해 전달한다.
 */
abstract class PelsListAdapterBase<T, VH : RecyclerView.ViewHolder>(
    diffCallback: DiffUtil.ItemCallback<T>
) : ListAdapter<T, VH>(diffCallback) {

    init {
        setHasStableIds(true)
    }

    /**
     * 아이템의 고유 id. RecyclerView가 리스트 갱신 후에도 아이템을 추적하는 데 사용한다.
     * API 갱신·정렬 후 클릭 시 잘못된 id가 전달되는 것을 줄이려면 아이템별로 서로 다른 값을 반환해야 한다.
     *
     * @param item 아이템
     * @return 고유 long (같은 아이템은 같은 값, 다른 아이템은 다른 값 권장)
     */
    abstract fun getItemIdForItem(item: T): Long

    /**
     * [RecyclerView]가 ViewHolder의 stable id를 요청할 때 호출한다.
     * [getItemIdForItem]를 사용해 현재 리스트의 해당 위치 아이템 id를 반환한다.
     */
    final override fun getItemId(position: Int): Long = getItemIdForItem(getItem(position))

    /**
     * [RecyclerView]가 새 ViewHolder가 필요할 때 호출한다.
     * 하위 클래스에서 레이아웃을 inflate 하고 ViewHolder 인스턴스를 생성해 반환한다.
     *
     * @param parent 부모 ViewGroup (RecyclerView)
     * @param viewType [RecyclerView.getItemViewType]으로 구분한 뷰 타입. 단일 타입이면 무시해도 된다.
     * @return 새로 생성한 ViewHolder
     */
    abstract override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH

    /**
     * 지정 위치의 아이템으로 ViewHolder를 바인딩한다.
     * payload가 비어 있으면 [onBindViewHolder(holder, position)]만 호출하고,
     * 있으면 [onBindViewHolderWithPayloads]를 호출한다.
     *
     * @param holder 바인딩할 ViewHolder
     * @param position 아이템 위치 (0-based)
     * @param payloads [notifyItemChanged] 등에서 전달한 부분 갱신 정보. 비어 있으면 전체 바인딩.
     */
    override fun onBindViewHolder(holder: VH, position: Int, payloads: MutableList<Any>) {
        if (payloads.isEmpty()) {
            onBindViewHolder(holder, position)
        } else {
            onBindViewHolderWithPayloads(holder, position, payloads)
        }
    }

    /**
     * 지정 위치의 아이템으로 ViewHolder를 바인딩한다.
     * 하위 클래스에서 반드시 구현한다.
     *
     * @param holder 바인딩할 ViewHolder
     * @param position 아이템 위치. [getItem]으로 아이템을 가져와 사용한다.
     */
    abstract override fun onBindViewHolder(holder: VH, position: Int)

    /**
     * payload가 있을 때의 바인딩. 기본 구현은 [onBindViewHolder(holder, position)]을 호출한다.
     * 부분 갱신이 필요하면 하위에서 오버라이드한다.
     *
     * @param holder 바인딩할 ViewHolder
     * @param position 아이템 위치
     * @param payloads 부분 갱신 payload 목록
     */
    protected open fun onBindViewHolderWithPayloads(
        holder: VH,
        position: Int,
        payloads: MutableList<Any>
    ) {
        onBindViewHolder(holder, position)
    }

    /**
     * 지정 위치의 아이템을 반환한다.
     * [ListAdapter]가 제공하는 [getItem]을 그대로 사용한다.
     *
     * @param position 0-based 인덱스
     * @return 해당 위치의 아이템 (유효 범위 내)
     */
    protected fun getItemAt(position: Int): T = getItem(position)

    /**
     * 지정 위치의 아이템을 안전하게 반환한다.
     * 클릭/콜백 시 [ViewHolder.bindingAdapterPosition]과 함께 사용하면,
     * 리스트 갱신 후에도 현재 보이는 행에 해당하는 아이템을 얻을 수 있다.
     *
     * @param position [ViewHolder.bindingAdapterPosition] 등 (유효하지 않으면 null)
     * @return 해당 위치의 아이템, 또는 범위 밖이면 null
     */
    protected fun getItemOrNull(position: Int): T? =
        if (position in 0 until currentList.size) getItem(position) else null

    /**
     * 현재 Adapter가 보여 주는 리스트의 아이템 개수를 반환한다.
     *
     * @return [getCurrentList].size
     */
    protected fun itemCount(): Int = currentList.size
}
