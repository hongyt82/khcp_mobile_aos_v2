package com.procedure.mobile.fragment.tab_layout

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.procedure.mobile.data.TabItem

class TabLayoutViewModel : ViewModel() {
    var lifecycleOwner: LifecycleOwner? = null

    val tabs = MutableLiveData<MutableList<TabItem>>(mutableListOf())
    val selectedTabIndex = MutableLiveData(0)

    // Fragment 캐시
    private val fragmentCache = mutableMapOf<String, TabLayoutContainerFragment>()

    private var tabId = 0L

    fun addTab(): Int {
        val newTab = TabItem(
            title = "Tab ${tabs.value!!.size + 1}",
            fragment = createSubFragment()
        )

        tabs.value!!.add(newTab)
        tabs.postValue(tabs.value)
        selectedTabIndex.postValue(tabs.value!!.size - 1)

        // 캐시에 저장
        fragmentCache[newTab.id] = newTab.fragment

        return tabs.value!!.size - 1
    }

    fun getFragment(tabId: String): TabLayoutContainerFragment? {
        return fragmentCache[tabId]
    }

    fun removeTab(index: Int) {
        if (tabs.value!!.isEmpty()) return

        val removedTab = tabs.value!!.removeAt(index)
        fragmentCache.remove(removedTab.id)
        tabs.postValue(tabs.value!!)

        val newIndex = if (index > 0) index - 1 else 0
        selectedTabIndex.postValue(newIndex)
    }

    private fun createSubFragment(): TabLayoutContainerFragment{
        val fragment = TabLayoutContainerFragment()
        return fragment
    }

    fun updateGridColumns(screenWidth: Int) {
        for (fragment in fragmentCache) {
            fragment.value.updateGridColumns(screenWidth)
        }
    }
}