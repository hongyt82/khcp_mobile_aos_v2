package com.pels.mobile.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.pels.mobile.datas.IdentifiedItem
import com.pels.mobile.datas.assignListAdapterIds

/**
 * [IdentifiedItem] 리스트 + 정렬·필터·선택·삭제를 공통으로 다루는 ViewModel 베이스.
 * 원본 리스트([fullList])에 id 부여 후, 필터·정렬한 결과를 [displayedList]로 노출한다.
 *
 * **확장 방법**: T(아이템), S(정렬 옵션) 지정 후 [filterPredicate], [sortComparator] 구현.
 * 데이터 로드 시 [setFullListFromRaw] 호출. 정렬/필터는 [setSortBy], [setFilterQuery].
 * 선택 삭제는 [setSelection]/[clearSelection]/[deleteSelected]. 정렬을 쓰지 않으면 S에 [Unit] 사용.
 *
 * @param T 원본 아이템 타입
 * @param S 정렬 옵션 타입 (enum 등). 사용하지 않으면 [Unit].
 */
abstract class PelsIdentifiedListViewModel<T, S> : ViewModel() {

    /** id 부여된 원본 리스트 (정렬/필터/삭제의 기준). */
    protected var fullList: List<IdentifiedItem<T>> = emptyList()
        private set

    /** 현재 정렬 옵션. */
    protected var sortOption: S? = null
        private set

    /** 현재 필터 검색어. */
    protected var filterQuery: String = ""
        private set

    private val _displayedList = MutableLiveData<List<IdentifiedItem<T>>>(emptyList())
    val displayedList: LiveData<List<IdentifiedItem<T>>> = _displayedList

    /** API 등에서 원본 리스트를 받은 적이 있는지(현재 fullList 비어 있지 않음). 빈 상태 메시지·필터/정렬 활성화 판단용. */
    private val _hasListFromApi = MutableLiveData(false)
    val hasListFromApi: LiveData<Boolean> = _hasListFromApi

    private val _selectedIds = MutableLiveData<Set<Long>>(emptySet())
    val selectedIds: LiveData<Set<Long>> = _selectedIds

    /**
     * 원본 리스트에 id를 부여한다. 기본은 [assignListAdapterIds].
     * 아이템에 고유 id가 있으면 여기서 활용할 수 있다.
     */
    protected open fun assignIds(list: List<T>): List<IdentifiedItem<T>> =
        list.assignListAdapterIds()

    /**
     * 검색어 [query]에 따라 아이템을 포함할지 판단하는 predicate.
     * query가 비어 있으면 전체 통과로 두면 된다.
     */
    protected abstract fun filterPredicate(query: String): (T) -> Boolean

    /**
     * 정렬 옵션 [option]에 따른 비교기. null이면 정렬하지 않는다.
     */
    protected abstract fun sortComparator(option: S?): Comparator<IdentifiedItem<T>>?

    /**
     * API 등에서 받은 원본 리스트를 반영하고, 필터·정렬·선택을 초기화한 뒤 표시 리스트를 갱신한다.
     * 재검색 시 새 결과 전체를 보여주기 위해 필터 검색어와 정렬 옵션도 초기화한다.
     */
    open fun setFullListFromRaw(list: List<T>) {
        filterQuery = ""
        sortOption = null
        fullList = assignIds(list)
        _hasListFromApi.value = fullList.isNotEmpty()
        _selectedIds.value = emptySet()
        applyFilterAndSort()
    }

    /** 이미 id가 부여된 리스트로 전체를 교체할 때 사용 (예: 정렬만 바꾼 뒤 재설정). */
    protected fun setFullListIdentified(list: List<IdentifiedItem<T>>) {
        fullList = list
        _hasListFromApi.value = fullList.isNotEmpty()
        applyFilterAndSort()
    }

    /** 정렬 옵션 설정 후 표시 리스트 갱신. */
    open fun setSortBy(option: S?) {
        sortOption = option
        applyFilterAndSort()
    }

    /** 필터 검색어 설정 후 표시 리스트 갱신. */
    open fun setFilterQuery(query: String) {
        filterQuery = query.trim()
        applyFilterAndSort()
    }

    /** 선택 상태 설정 (체크박스 등에서 호출). */
    fun setSelection(id: Long, selected: Boolean) {
        val current = _selectedIds.value.orEmpty().toMutableSet()
        if (selected) current.add(id) else current.remove(id)
        _selectedIds.value = current
    }

    /** 선택 전부 해제. */
    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    /** 선택된 항목을 원본에서 제거한 뒤 표시 리스트 갱신. */
    open fun deleteSelected() {
        val ids = _selectedIds.value.orEmpty()
        if (ids.isEmpty()) return
        fullList = fullList.filter { it.listAdapterId !in ids }
        _hasListFromApi.value = fullList.isNotEmpty()
        _selectedIds.value = emptySet()
        applyFilterAndSort()
    }

    /**
     * 리스트·필터·정렬·선택을 모두 초기화하여 "검색 전" 초기 화면 상태로 되돌린다.
     * 앱 종료 후 재진입, 앱 내 종료/초기화 등 Task 전략에서 호출한다.
     */
    open fun clearToInitialState() {
        filterQuery = ""
        sortOption = null
        fullList = emptyList()
        _hasListFromApi.value = false
        _selectedIds.value = emptySet()
        _displayedList.value = emptyList()
    }

    /** fullList에 filter·sort를 적용해 displayedList에 반영. */
    protected fun applyFilterAndSort() {
        var list = fullList.filter { filterPredicate(filterQuery)(it.item) }
        sortComparator(sortOption)?.let { list = list.sortedWith(it) }
        _displayedList.value = list
    }
}
