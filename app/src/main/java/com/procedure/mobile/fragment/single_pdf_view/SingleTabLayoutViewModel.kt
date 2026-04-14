package com.procedure.mobile.fragment.single_pdf_view

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.procedure.mobile.data.SingleTabItem
import com.procedure.mobile.fragment.PdfViewerFragment

class SingleTabLayoutViewModel : ViewModel() {
    var pdfPath:String? = null
    var pdfPassword:String? = null
    var overlayJsonPath: String? = null
    var constraintsJsonPath: String? = null
    var lifecycleOwner: LifecycleOwner? = null

    val tabs = MutableLiveData<MutableList<SingleTabItem>>(mutableListOf())
    val selectedTabIndex = MutableLiveData(0)

    // Fragment 캐시
    private val fragmentCache = mutableMapOf<String, PdfViewerFragment>()

    private var tabId = 0L

    fun addTab(): Int {
        val newTab = SingleTabItem(
            title = "PDF ${tabs.value!!.size + 1}",
            fragment = createPdfFragment()
        )

        tabs.value!!.add(newTab)
        tabs.postValue(tabs.value)
        selectedTabIndex.postValue(tabs.value!!.size - 1)

        // 캐시에 저장
        fragmentCache[newTab.id] = newTab.fragment

        return tabs.value!!.size - 1
    }

    fun getFragment(tabId: String): PdfViewerFragment? {
        return fragmentCache[tabId]
    }

    fun removeTab(index: Int) {
        if (tabs.value!!.isEmpty()) return

        val removedTab = tabs.value!!.removeAt(index)
        fragmentCache.remove(removedTab.id)
        tabs.postValue(tabs.value!!)

        val newIndex = if (index > 0) index - 1 else 0
        selectedTabIndex.postValue(newIndex)
    }

    private fun createPdfFragment(): PdfViewerFragment {
        val pdfFragment = PdfViewerFragment()
        pdfFragment.requestEnableMenuToolTop(ENABLE_MENU_TOOL_TOP())

        pdfFragment.viewLifecycleOwnerLiveData.observe(lifecycleOwner!!) { viewLifecycleOwner ->
            if (viewLifecycleOwner != null) {
                pdfFragment.loadPdfFileFromAssets(
                    pdfPath!!,
                    pdfPassword,
                    overlayJsonPath,
                    constraintsJsonPath)
            }
        }
        return pdfFragment
    }
}