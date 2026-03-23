package com.pels.mobile.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.fragment.PdfViewerFragment
import com.pels.mobile.datas.DownloadedDocumentInfo

class PelsDocTabContainerViewModel : ViewModel() {
    var docInfo: DownloadedDocumentInfo? = null
    var userPermission: USER_PERMISSION? = null
    var pdfViewerFragment: PdfViewerFragment? = null

    /** Room 동기화 연결 여부 (UI 인디케이터용) */
    val syncConnected = MutableLiveData<Boolean>(false)

    val emtt = ENABLE_MENU_TOOL_TOP(
        MENU_E_CAP = false,
        MENU_ADD_ISUE = false,
        MENU_ADD_BEST = false,
        MENU_CAMPLAIN = false,
        MENU_COMPLETE = true,
        MENU_SAVE = true,
        MENU_CLOSE_PAGE = true,
        MENU_ETC_DOC_LIST = true,
        TOOL_SEARCH = true,
        TOOL_DRAWING = true,
        TOOL_EDIT_PAGE = false,
        TOOL_EDIT_PAGE_ADD_TEXT_BOX = false,
        TOOL_EDIT_PAGE_ADD_CAMERA_BOX = true,
        TOOL_EDIT_PAGE_ADD_AUIDTOR_BOX = false,
        TOOL_USING_QR = false,
        TOOL_USING_GROUP_BOX = false,
        NETWORK_SYNC_MODE = true,
        STATUS_NETWORK = true,
        STATUS_STROKE_UPLOAD = true
    )
}


