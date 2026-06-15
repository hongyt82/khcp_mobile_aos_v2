package com.mpps.mobile.interface_class

import com.mpps.mobile.data.DocItem
import com.mpps.mobile.data.DocItemData

interface PeriodListItemListener {
    fun onPJBButtonClick(item: DocItem, data: DocItemData)
    fun onTestButtonClick(item: DocItem, data: DocItemData)
}