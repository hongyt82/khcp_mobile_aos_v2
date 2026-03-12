package com.procedure.mobile.fragment.tab_list_form

import androidx.fragment.app.Fragment
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.procedure.mobile.data.CheckFormTypeItem
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.interface_class.SizableGridView
import com.procedure.mobile.list.PeriodListCompleteFragment

class TabListViewModel : ViewModel() {
    lateinit var lifecycleOwner: LifecycleOwner
    var eventOpenDocument:MutableLiveData<Unit>? = null
    val eventOpenOutcomListFragment = MutableLiveData<DocItem>()

    val tabNames = MutableLiveData<List<String>>()
    val selectedTab = MutableLiveData<Int>()
    val columnsWithSubFragment = MutableLiveData(1)

    // 화면 전환 이벤트
    val changeFragmentEvent = MutableLiveData<Fragment>()
    val eventSelectedCheckFormType = MutableLiveData<CheckFormTypeItem>()

    val eventBackFromListCheckFragment = MutableLiveData<Unit>()
    val eventBackFromListOutcomeFragment = MutableLiveData<Unit>()

    var listCheckFrame: ListCheckFragment? = null
    var listOutComFrame: ListOutcomeFragment? = null

    // ⭐ 탭 캐싱 용 Map
    private val fragmentCache = mutableMapOf<Int, Fragment>()

    fun loadTabs(onlyCheckMode: Boolean) {
        if (onlyCheckMode) {
            tabNames.value = listOf("대시보드", "점검지A(DB화)", "점검지B(필기)")
        } else {
            tabNames.value = listOf(
                "대시보드",
                "시험진행",
                "시험결과",
                "점검지A(DB화)",
                "점검지B(필기)"
            )
        }
    }

    fun onTabSelected(position: Int, parentTag: String?) {
        selectedTab.value = position

        // 기존 Fragment 재사용 (캐싱)
        val fragment = getOrCreateFragment(position, parentTag)

        // 화면 전환 이벤트 발행
        changeFragmentEvent.value = fragment

        // 전환 직후 "해당 Fragment 새로고침"
        refreshTab(fragment)
    }

    // ⭐ 이미 만들어진 Fragment가 있으면 재사용
    private fun getOrCreateFragment(position: Int, tag: String?): Fragment {

        // 캐시 있다면 그대로 사용
        fragmentCache[position]?.let { return it }

        // 없으면 새로 생성 후 캐시에 담기
        val newFragment = createFragment(position, tag)
        if (newFragment is SizableGridView) {
            (newFragment as SizableGridView).setGridViewColumns(columnsWithSubFragment.value ?: 1)
            (newFragment as SizableGridView).eventOpenDocument = eventOpenDocument
        }
        fragmentCache[position] = newFragment

        if (newFragment is ListCheckFormTypeFragment) {
            newFragment.eventSelectedCheckFormType = eventSelectedCheckFormType
            newFragment.eventOpenDocument = eventOpenDocument
        }

        return newFragment
    }

    // 기존 getFragmentForPosition → createFragment 로 이름 변경
    private fun createFragment(position: Int, tag: String?): Fragment {
        return when (tabNames.value?.size) {
            3 -> when (position) {
                0 -> DashboardFragment.newInstance(tag ?: "")
                1 -> ListCheckFormTypeFragment.newInstance(tag ?: "")
                2 -> ListFormNoteFragment.newInstance(tag ?: "")
                else -> throw IllegalStateException()
            }

            5 -> when (position) {
                0 -> DashboardFragment.newInstance(tag ?: "")
                1 -> PeriodListFragment.newInstance(tag ?: "")
                2 -> PeriodListCompleteFragment.newInstance(tag ?: "")
                3 -> ListCheckFormTypeFragment.newInstance(tag ?: "")
                4 -> ListFormNoteFragment.newInstance(tag ?: "")
                else -> throw IllegalStateException()
            }

            else -> throw IllegalStateException()
        }
    }

    // ⭐ 프래그먼트 새로고침 공통 처리
    private fun refreshTab(fragment: Fragment) {
        fragment.viewLifecycleOwnerLiveData.observeForever { owner ->
            if (owner != null) {
                when (fragment) {
                    is DashboardFragment -> fragment.reload()
                    is PeriodListFragment -> fragment.reload()
                    is PeriodListCompleteFragment -> fragment.reload()
                    is ListCheckFormTypeFragment -> fragment.reload()
                    is ListFormNoteFragment -> fragment.reload()
                }
            }
        }
    }

    fun updateGridColumns(columns: Int) {
        if (fragmentCache.isNotEmpty()) {
            fragmentCache.values.forEach { fragment ->
                fragment.viewLifecycleOwnerLiveData.observeForever { owner ->
                    if (owner != null) {
                        if (fragment is SizableGridView) {
                            (fragment as SizableGridView).setGridViewColumns(columns)
                        }
                    }
                }
            }
        }
        if (listCheckFrame != null) {
            listCheckFrame?.setGridViewColumns(columns)
        }
        if (listOutComFrame != null){
            listOutComFrame?.setGridViewColumns(columns)
        }
    }

    fun gotoListCheckFormTypeFragment(parentTag: String?){
        when (tabNames.value?.size) {
            3 -> {onTabSelected(1, parentTag)}
            5 -> {onTabSelected(3, parentTag)}
        }
        listOutComFrame = null
        listCheckFrame = null
    }

    fun gotoListCheckFragment(){
        if (listCheckFrame != null) {
            changeFragmentEvent.value = listCheckFrame!!
        }
        listOutComFrame = null
    }
}