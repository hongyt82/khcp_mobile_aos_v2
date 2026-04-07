package com.pels.mobile.viewmodel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.pels.mobile.R

class MenuBarViewModel : ViewModel() {
    var context: Context? = null
    val sendQueueStatusResId = MutableLiveData(R.drawable.ic_send_complated)
    val cbSyncScrolled = MutableLiveData(true)
    val networkSyncMode = MutableLiveData(false)
    val eventClickSyncIndicator = MutableLiveData<Unit>()
    val eventBtnSyncMember = MutableLiveData<Unit>()

    val eventBtnLeftMenu = MutableLiveData<Unit>()
    val eventBtnRightMenu = MutableLiveData<Unit>()

    val eventBtnSearch = MutableLiveData<Unit>()
    val eventDrawingMode = MutableLiveData<Boolean>()
    val eventEditingMode = MutableLiveData<Boolean>()

    var enableMenuToolTop: ENABLE_MENU_TOOL_TOP? = null

    fun onClickedBtnSyncMember(){
        eventBtnSyncMember.postValue(Unit)
    }

    fun onClickedSyncIndicator(){
        eventClickSyncIndicator.postValue(Unit)
    }

    fun onClickedBtnLeftMenu(){
        eventBtnLeftMenu.postValue(Unit)
    }

    fun onClickedBtnRightMenu(){
        eventBtnRightMenu.postValue(Unit)
    }

    fun onClickedBtnSearch(){
        eventBtnSearch.postValue(Unit)
    }

    fun onClickedDrawingMode(){
        eventDrawingMode.postValue(true)
    }

    fun onClickedNoDrawingMode(){
        eventDrawingMode.postValue(false)
    }

    fun onClickedEditingMode(){
        val curmode = eventEditingMode.value ?: false
        eventEditingMode.postValue(!curmode)
    }
}