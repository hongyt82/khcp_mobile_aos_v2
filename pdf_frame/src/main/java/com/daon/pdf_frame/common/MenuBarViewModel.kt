package com.daon.pdf_frame.common

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.R
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

class MenuBarViewModel : ViewModel() {
    var context: Context? = null
    val sendQueueStatusResId = MutableLiveData(R.drawable.ic_send_complated)
    val cbSyncScrolled = MutableLiveData(true)
    val networkSyncMode = MutableLiveData(false)
    val eventClickSyncIndicator = MutableLiveData<Unit>()
    val eventBtnSyncMember = MutableLiveData<Unit>()

    val eventBtnLeftMenu = MutableLiveData<Unit>()
    val eventBtnRightMenu = MutableLiveData<Unit>()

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
}