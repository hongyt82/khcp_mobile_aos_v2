package com.procedure.mobile.apiTest

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.procedure.mobile.apiTest.api.data.DOLoginResult
import java.util.UUID

class DOMainViewModel : ViewModel() {

    val tabs = MutableLiveData<MutableList<TabItem>>(mutableListOf())
    val selectedTabIndex = MutableLiveData(0)

    fun addTab(): Int {
        val list = tabs.value!!
        list.add(
            TabItem(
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

    fun getTab(index: Int): TabItem? =
        tabs.value?.getOrNull(index)
}

data class TabItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String
)