package com.procedure.mobile.fragment.tab_layout

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.procedure.mobile.fragment.PdfViewerFragment
import com.procedure.mobile.fragment.tab_list_form.TabListFragment

class TabLayoutContainerViewModel : ViewModel() {
    lateinit var tabListFragment: TabListFragment
    var pdfViewerFragment: PdfViewerFragment? = null

    val eventOpenDocument = MutableLiveData<Unit>()
}