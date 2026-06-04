package com.mpps.mobile.`interface`

import androidx.lifecycle.MutableLiveData

interface SizableGridView {
    var eventOpenDocument:MutableLiveData<Unit>?
    var pendingColumns:Int?
    fun setGridViewColumns(columns: Int)
}