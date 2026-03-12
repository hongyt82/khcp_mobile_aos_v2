package com.pels.mobile.datas

/**
 * ListAdapter에서 일괄 식별용으로 부여한 ID를 가진 래퍼.
 * 아이템에 고유 id가 있든 없든, 제출 전에 [listAdapterId]를 부여해
 * 선택·삭제·갱신·정렬·필터 시 동일한 아이템을 안정적으로 참조할 수 있게 한다.
 *
 * @param listAdapterId Adapter 내부에서 부여한 고유 Long id
 * @param item 실제 데이터
 */
data class IdentifiedItem<T>(
    val listAdapterId: Long, val item: T
) {
    /** 바인딩/콜백에서 [item]만 쓰기 위한 편의 접근 */
    fun unwrap(): T = item
}

/**
 * 리스트에 일괄 [IdentifiedItem] id를 부여한다.
 * [idProvider]를 주지 않으면 위치 기반(index) id를 사용한다.
 * 아이템 타입에 고유 id가 있으면 [idProvider]에서 활용할 수 있다.
 *
 * 예: `list.assignListAdapterIds { item, index -> item.idOrNull()?.hashCode()?.toLong() ?: index.toLong() }`
 */
fun <T> List<T>.assignListAdapterIds(
    idProvider: (T, Int) -> Long = { _, index -> index.toLong() }
): List<IdentifiedItem<T>> = mapIndexed { index, t -> IdentifiedItem(idProvider(t, index), t) }
