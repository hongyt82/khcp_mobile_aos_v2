package com.procedure.mobile.psTest

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.util.UUID

class PSMainViewModel : ViewModel() {

    val tabs = MutableLiveData<MutableList<PSTabItem>>(mutableListOf())
    val selectedTabIndex = MutableLiveData(0)

    fun addTab(): Int {
        val list = tabs.value!!
        list.add(
            PSTabItem(
                title = "Tab ${list.size + 1}"
            )
        )
        tabs.value = list
        selectedTabIndex.value = list.lastIndex
        return list.lastIndex
    }

    fun removeTab(index: Int) {
        val list = tabs.value!!
        if (list.isEmpty()) return

        list.removeAt(index)
        tabs.value = list

        val newIndex = when {
            list.isEmpty() -> 0
            index >= list.count() -> list.lastIndex
            else -> index
        }
        selectedTabIndex.value = newIndex
    }

    fun getTab(index: Int): PSTabItem? =
        tabs.value?.getOrNull(index)
}

data class PSTabItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String
)