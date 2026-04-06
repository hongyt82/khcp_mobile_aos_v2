package com.procedure.mobile.common

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class SearchBarViewModel : ViewModel() {
    val searchText = MutableLiveData<String>()
    val searchCountText = MutableLiveData<String>()
    val eventBtnClickedClose = MutableLiveData<Unit>()
    val eventBtnClickedPrevious = MutableLiveData<Unit>()
    val eventBtnClickedNext = MutableLiveData<Unit>()
    val eventSearch = MutableLiveData<String>()

    fun onClickedClose(){
        eventBtnClickedClose.postValue(Unit)
    }

    fun onClickedPrevious(){
        eventBtnClickedPrevious.postValue(Unit)
    }

    fun onClickedNext() {
        eventBtnClickedNext.postValue(Unit)
    }
}