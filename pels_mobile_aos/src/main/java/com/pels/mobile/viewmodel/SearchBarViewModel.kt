package com.pels.mobile.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class SearchBarViewModel : ViewModel() {
    val searchText = MutableLiveData<String>()
    val searchCountText = MutableLiveData<String>("0/0")
    val eventBtnClickedClose = MutableLiveData<Unit>()
    val eventBtnClickedPrevious = MutableLiveData<Unit>()
    val eventBtnClickedNext = MutableLiveData<Unit>()
    val eventSearch = MutableLiveData<String>()

    var totalSearchCount = 0

    val eventSeachBtnClicked = MutableLiveData<Unit>()

    fun onClickedClose(){
        eventBtnClickedClose.postValue(Unit)
    }

    fun onClickedPrevious(){
        eventBtnClickedPrevious.postValue(Unit)
    }

    fun onClickedNext() {
        eventBtnClickedNext.postValue(Unit)
    }

    fun onClickedSearch(){
        eventSeachBtnClicked.postValue(Unit)
    }
}