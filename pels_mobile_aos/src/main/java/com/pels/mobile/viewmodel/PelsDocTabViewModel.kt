package com.pels.mobile.viewmodel

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.fragment.PdfViewerFragment
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.TabItem

class PelsDocTabViewModel : ViewModel() {
    var lifecycleOwner: LifecycleOwner? = null

    val tabs = MutableLiveData<MutableList<TabItem>>(mutableListOf())
    val selectedTabIndex = MutableLiveData(0)

    // Fragment 캐시
    private val fragmentCache = mutableMapOf<String, PdfViewerFragment>()

    private val _eventClose = MutableLiveData<Boolean>()
    val eventClose: MutableLiveData<Boolean> = _eventClose


    fun addTab(fragment: PdfViewerFragment): Int {
        val newTab = TabItem(
            title = "Tab ${tabs.value!!.size + 1}",
            fragment = fragment
        )

        tabs.value!!.add(newTab)
        tabs.postValue(tabs.value)
        selectedTabIndex.postValue(tabs.value!!.size - 1)

        // 캐시에 저장
        fragmentCache[newTab.id] = newTab.fragment

        return tabs.value!!.size - 1
    }

    fun getFragment(tabId: String): PdfViewerFragment? {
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

    fun onClose(){
        _eventClose.postValue(true)
    }
}
