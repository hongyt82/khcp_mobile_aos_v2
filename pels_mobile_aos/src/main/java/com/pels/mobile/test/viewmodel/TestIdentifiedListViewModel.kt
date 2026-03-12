package com.pels.mobile.test.viewmodel

import com.pels.mobile.datas.IdentifiedItem
import com.pels.mobile.viewmodel.PelsIdentifiedListViewModel
import java.util.Comparator
import kotlin.comparisons.compareBy

/** 테스트용 목록 아이템 (코드·이름) */
data class TestListEntry(val code: String, val name: String)

/** 테스트용 정렬 옵션 */
enum class TestSortBy { CODE, NAME }

/**
 * Identified List 테스트 전용 ViewModel.
 */
class TestIdentifiedListViewModel : PelsIdentifiedListViewModel<TestListEntry, TestSortBy>() {

    override fun filterPredicate(query: String): (TestListEntry) -> Boolean {
        if (query.isEmpty()) return { true }
        val q = query.lowercase()
        return { it.code.lowercase().contains(q) || it.name.lowercase().contains(q) }
    }

    override fun sortComparator(option: TestSortBy?): Comparator<IdentifiedItem<TestListEntry>>? =
        when (option) {
            TestSortBy.CODE -> compareBy { it.item.code }
            TestSortBy.NAME -> compareBy { it.item.name }
            null -> null
        }
}

