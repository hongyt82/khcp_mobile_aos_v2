package com.pels.mobile.viewmodel

import android.R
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
    val eventBtnClickedAddPage = MutableLiveData<Boolean>(false)
    val eventBtnClickedSubPage = MutableLiveData<Boolean>(false)
    val eventBtnClickedAddTextbox = MutableLiveData<Boolean>(false)
    val eventBtnClickedAddCamerabox = MutableLiveData<Boolean>(false)
    val eventBtnClickedReloadPage = MutableLiveData<Boolean>(false)
    val eventBtnClickedAddAuditorBox = MutableLiveData<Boolean>(false)

    var enableMenuToolTop: ENABLE_MENU_TOOL_TOP? = null

    fun onClickedClose(){
        eventBtnClickedClose.postValue(Unit)
    }

    fun onClickedAddPage(){
        eventBtnClickedAddPage.postValue(true)
    }

    fun onClickedSubPage(){
        eventBtnClickedSubPage.postValue(true)
    }

    fun onClickedAddTextbox(){
        eventBtnClickedAddTextbox.postValue(true)
    }

    fun onClickedAddCamerabox(){
        eventBtnClickedAddCamerabox.postValue(true)
    }

    fun onClickedReloadPage(){
        eventBtnClickedReloadPage.postValue(true)
    }

    fun onClickedAddAuditorBox(){
        eventBtnClickedAddAuditorBox.postValue(true)
    }
}