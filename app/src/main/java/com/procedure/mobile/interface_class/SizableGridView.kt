package com.procedure.mobile.interface_class

import androidx.lifecycle.MutableLiveData

interface SizableGridView {
    var eventOpenDocument:MutableLiveData<Unit>?
    var pendingColumns:Int?
    fun setGridViewColumns(columns: Int)
}