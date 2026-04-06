package com.procedure.mobile.common

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP

class EditPageBarViewModel : ViewModel() {
    val curPageNumberText = MutableLiveData("0")
    var curPageNumber:Int = 0
        set(value) {
            field = value
            curPageNumberText.postValue(value.toString())
        }

    val eventBtnClickedClose = MutableLiveData<Unit>()
    val eventBtnClickedAddPage = MutableLiveData<Unit>()
    val eventBtnClickedSubPage = MutableLiveData<Unit>()
    val eventBtnClickedAddTextbox = MutableLiveData<Unit>()
    val eventBtnClickedAddCamerabox = MutableLiveData<Unit>()
    val eventBtnClickedReloadPage = MutableLiveData<Unit>()
    val eventBtnClickedAddAuditorBox = MutableLiveData<Unit>()

    var enableMenuToolTop: ENABLE_MENU_TOOL_TOP? = null

    fun onClickedClose(){
        eventBtnClickedClose.postValue(Unit)
    }

    fun onClickedAddPage(){
        eventBtnClickedAddPage.postValue(Unit)
    }

    fun onClickedSubPage(){
        eventBtnClickedSubPage.postValue(Unit)
    }

    fun onClickedAddTextbox(){
        eventBtnClickedAddTextbox.postValue(Unit)
    }

    fun onClickedAddCamerabox(){
        eventBtnClickedAddCamerabox.postValue(Unit)
    }

    fun onClickedReloadPage(){
        eventBtnClickedReloadPage.postValue(Unit)
    }

    fun onClickedAddAuditorBox(){
        eventBtnClickedAddAuditorBox.postValue(Unit)
    }
}