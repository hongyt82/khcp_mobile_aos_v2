package com.pels.mobile.viewmodel

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.pels.mobile.datas.ExamItem
import com.pels.mobile.datas.TabItem
import com.pels.mobile.fragments.PelsDocTabContainerFragment

class PelsDocTabViewModel : ViewModel() {
    var lifecycleOwner: LifecycleOwner? = null

    val tabs = MutableLiveData<MutableList<TabItem>>(mutableListOf())
    val selectedTabIndex = MutableLiveData(0)

    // Fragment 캐시
    private val fragmentCache = mutableMapOf<String, PelsDocTabContainerFragment>()

    private val _eventBack = MutableLiveData<Boolean>()
    val eventBack: MutableLiveData<Boolean> = _eventBack


    fun addTab(fragment: PelsDocTabContainerFragment, docInfo: ExamItem): Int {
        val currentList = tabs.value ?: mutableListOf()
        val newTab = TabItem(
            title = "Tab ${tabs.value!!.size + 1}",
            docInfo = docInfo
        )

        tabs.value!!.add(newTab)
        tabs.postValue(tabs.value)
        selectedTabIndex.postValue(tabs.value!!.size - 1)

        // 캐시에 저장
        fragmentCache[newTab.id] = fragment

        return tabs.value!!.size - 1
    }

    fun getTabInfo(index: Int): TabItem{
        return tabs.value!![index]
    }

    fun getFragment(tabId: String): PelsDocTabContainerFragment? {
        return fragmentCache[tabId]
    }

    fun findTabIdForFragment(fragment: PelsDocTabContainerFragment): String? {
        for ((tabid, frg) in fragmentCache) {
            if (frg == fragment) return tabid
        }
        return null
    }

    fun removeTabById(tabId: String) {
        val list = tabs.value ?: return

        val index = list.indexOfFirst { it.id == tabId }
        if (index == -1) return

        val newList = list.toMutableList()
        newList.removeAt(index)

        tabs.value = newList
    }

    fun onClickedBack(){
        _eventBack.postValue(true)
    }
}
