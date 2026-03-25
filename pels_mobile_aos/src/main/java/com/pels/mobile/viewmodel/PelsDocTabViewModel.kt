package com.pels.mobile.viewmodel

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.ExamItem
import com.pels.mobile.datas.TabItem
import com.pels.mobile.fragments.PelsDocTabContainerFragment

class PelsDocTabViewModel : ViewModel() {
    var lifecycleOwner: LifecycleOwner? = null

    val tabs = MutableLiveData<MutableList<TabItem>>(mutableListOf())
    val selectedTabIndex = MutableLiveData(0)

    private val _eventBack = MutableLiveData<Boolean>()
    val eventBack: MutableLiveData<Boolean> = _eventBack

    fun addTab(docInfo: DownloadedDocumentInfo): Int {
        val currentList = tabs.value ?: mutableListOf()
        val newTab = TabItem(
            title = "Tab ${tabs.value!!.size + 1}",
            docInfo = docInfo
        )

        currentList.add(newTab)
        tabs.value = currentList
        selectedTabIndex.value = currentList.lastIndex

        return currentList.lastIndex
    }

    fun getTabInfo(index: Int): TabItem{
        return tabs.value!![index]
    }

    fun removeTabById(tabId: String) {
        val list = tabs.value ?: return
        val newList = list.filter { it.id != tabId }.toMutableList()
        tabs.value = newList
    }

    fun onClickedBack(){
        _eventBack.postValue(true)
    }
}
