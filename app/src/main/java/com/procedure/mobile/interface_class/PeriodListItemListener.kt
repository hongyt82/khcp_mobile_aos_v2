package com.procedure.mobile.interface_class

import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.DocItemData

interface PeriodListItemListener {
    fun onPJBButtonClick(item: DocItem, data: DocItemData)
    fun onTestButtonClick(item: DocItem, data: DocItemData)
}