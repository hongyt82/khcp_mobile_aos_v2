package com.pels.mobile.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.fragment.PdfViewerFragment
import com.pels.mobile.datas.DownloadedDocumentInfo

class PelsDocTabContainerViewModel : ViewModel() {
    var docInfo: DownloadedDocumentInfo? = null
    var userPermission: USER_PERMISSION? = null
    var pdfViewerFragment: PdfViewerFragment? = null

    /** Room 동기화 연결 여부 (UI 인디케이터용) */
    val syncConnected = MutableLiveData<Boolean>(false)
}


