package com.pels.mobile.viewmodel

import androidx.lifecycle.viewModelScope
import com.pels.mobile.api.dummy.PelsDummyRepository
import com.pels.mobile.datas.IdentifiedItem
import com.pels.mobile.datas.OperatingDocItem
import kotlin.comparisons.compareBy
import kotlinx.coroutines.launch

/** 정렬 기준 */
enum class OperatingDocSortBy {
    DOC_NO,
    PART,
    VERSION,
    LONG_NAME
}

/**
 * 운영절차서 검색 결과 리스트 ViewModel.
 * [PelsIdentifiedListViewModel]를 상속해 정렬·필터·선택·삭제를 공통 처리하고,
 * API 호출·정렬/필터 규칙만 구현한다.
 */
class PelsOperatingViewModel : PelsIdentifiedListViewModel<OperatingDocItem, OperatingDocSortBy>() {

    private val repository = PelsDummyRepository()

    private val _isLoading = androidx.lifecycle.MutableLiveData<Boolean>(false)
    val isLoading: androidx.lifecycle.LiveData<Boolean> = _isLoading

    fun searchOperatingDocs(docType: String, docNo: String, docPart: String, docStatus: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val list = repository.searchOperatingDocs(docType, docNo, docPart, docStatus)
            setFullListFromRaw(list)
            _isLoading.value = false
        }
    }

    /** 정렬 기준 설정 (Fragment 등에서 호출). */
    override fun setSortBy(by: OperatingDocSortBy?) {
        super.setSortBy(by)
    }

    /** 이름/문서번호 필터 (Fragment 등에서 호출). */
    fun filterByName(query: String) {
        setFilterQuery(query)
    }

    override fun filterPredicate(query: String): (OperatingDocItem) -> Boolean {
        if (query.isEmpty()) return { true }
        val q = query.lowercase()
        return { it.longName.lowercase().contains(q) || it.docNo.lowercase().contains(q) }
    }

    override fun sortComparator(option: OperatingDocSortBy?): java.util.Comparator<IdentifiedItem<OperatingDocItem>>? =
        when (option) {
            OperatingDocSortBy.DOC_NO -> compareBy { it.item.docNo }
            OperatingDocSortBy.PART -> compareBy { it.item.part }
            OperatingDocSortBy.VERSION -> compareBy { it.item.version }
            OperatingDocSortBy.LONG_NAME -> compareBy { it.item.longName }
            null -> null
        }
}
