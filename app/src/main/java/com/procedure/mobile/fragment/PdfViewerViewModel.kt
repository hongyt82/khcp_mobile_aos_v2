package com.procedure.mobile.fragment

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.common.DO_EditableCameraBox
import com.procedure.mobile.data.ChatUser
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.daon.pdf_frame.data.OverlayManager
import com.daon.pdf_frame.data.USER_PERMISSION
import java.io.File

class PdfViewerViewModel : ViewModel() {
    var pdfFile: File? = null
    var pdfPassword: String? = null
    var overlayJsonPath: String? = null
    var constraintsJsonPath: String? = null

    var userPermission: USER_PERMISSION? = null

    var isReadOnly = true

    var imagesDir: String? = null


    var overlayManager: OverlayManager? = null

    val isLoadingListPdfLineInfo: MutableLiveData<Boolean> = MutableLiveData(true)

    var tempCameraBox:DO_EditableCameraBox? = null

    val eventChangeChattingView: MutableLiveData<Boolean> = MutableLiveData(false)

    val userList:MutableList<ChatUser> = mutableListOf()
    val notReadChatCount: MutableLiveData<Int> = MutableLiveData(0)
    var readChatCount = 0

    var savedPageNum = 0

    var enableMenuToolTop: ENABLE_MENU_TOOL_TOP? = null

    fun loadPdfFile(pdfFilePath:String, pdfPassword:String?=null, overlayJsonPath:String?=null, constraintsJsonPath:String?=null, isReadOnly:Boolean, imagesDir: String? = null){
        val pdfFile = File(pdfFilePath)
        loadPdfFile(pdfFile, pdfPassword, overlayJsonPath, constraintsJsonPath, isReadOnly, imagesDir)
    }

    fun loadPdfFile(pdfFile:File, pdfPassword:String?=null, overlayJsonPath:String?=null, constraintsJsonPath:String?=null, isReadOnly:Boolean, imagesDir: String? = null){
        this.pdfFile = pdfFile
        this.pdfPassword = pdfPassword
        this.overlayJsonPath = overlayJsonPath
        this.constraintsJsonPath = constraintsJsonPath
        this.isReadOnly = isReadOnly
        this.imagesDir = imagesDir
    }

    fun loadPdfFileFromAssets(pdfFile: File, pdfPassword:String?=null, overlayJsonPath:String?=null, constraintsJsonPath:String?=null, isReadOnly:Boolean) {
        this.pdfFile = pdfFile
        this.pdfPassword = pdfPassword
        this.overlayJsonPath = overlayJsonPath
        this.constraintsJsonPath = constraintsJsonPath
        this.isReadOnly = isReadOnly
    }

    fun onClickedBtnShowChatting(){
        eventChangeChattingView.postValue(true)
    }
}