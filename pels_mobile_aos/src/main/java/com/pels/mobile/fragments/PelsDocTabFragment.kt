package com.pels.mobile.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.compose.runtime.traceEventEnd
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.daon.pdf_frame.data.USER_PERMISSION
import com.google.android.material.tabs.TabLayout
import com.pels.mobile.R
import com.pels.mobile.databinding.FragmentDocTabBinding
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.TabItem
import com.pels.mobile.session.PelsLoginSessionStore
import com.pels.mobile.viewmodel.PelsDocTabViewModel
import com.pels.mobile.websocket.DOWebSocketUserInfo
import kotlin.getValue

class PelsDocTabFragment : Fragment() {
    companion object {
        @Volatile
        private var instance: PelsDocTabFragment? = null

        fun getInstance(): PelsDocTabFragment =
            instance ?: synchronized(this) {
                instance ?: PelsDocTabFragment().also { instance = it }
            }
    }

    private lateinit var binding: FragmentDocTabBinding
    private val viewModel: PelsDocTabViewModel by viewModels()

    private var userPermission: USER_PERMISSION = USER_PERMISSION.viewer

    var listenerClose:(()->Unit)?=null
    var listenerOpenedDocument:(()->Unit)?=null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_doc_tab, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel

        setupObservers()
        setupAddTabButton()
    }

    private fun setupObservers() {
        viewModel.tabs.observe(viewLifecycleOwner) { tabs ->
        }

        viewModel.selectedTabIndex.observe(viewLifecycleOwner) { index ->
            showSelectedTabFragment(index)
        }

        viewModel.eventBack.observe(viewLifecycleOwner) {
            listenerClose?.invoke()
        }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val tabView = tab.customView
                tabView?.findViewById<TextView>(R.id.tab_title)?.setTextColor(Color.BLACK)
                viewModel.selectedTabIndex.postValue(tab.position)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {
                val tabView = tab.customView
                tabView?.findViewById<TextView>(R.id.tab_title)?.setTextColor(Color.GRAY)
            }

            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun setupAddTabButton() {
//        binding.btnAddTab.setOnClickListener {
//            val newIndex = viewModel.addTab()
//            binding.tabLayout.getTabAt(newIndex)?.select()
//        }
    }

    private fun createTabView(tabItem: TabItem, index: Int): View {
        val tabView = layoutInflater.inflate(R.layout.item_tab_doc, null)
        val titleView = tabView.findViewById<TextView>(R.id.tab_title)
        val btnClose = tabView.findViewById<ImageButton>(R.id.btn_close_tab)

        titleView.text = tabItem.title

        btnClose.setOnClickListener {
            removeTabById(tabItem.id)
        }

        return tabView
    }

    private fun removeTabById(tabId: String){
        viewModel.removeTabById(tabId)
        removeTabLayoutById(tabId)
        if (viewModel.tabs.value.isNullOrEmpty()) {
            listenerClose?.invoke()
        }
    }

    private fun removeTabLayoutById(tabId: String) {
        for (i in 0 until binding.tabLayout.tabCount) {
            val tab = binding.tabLayout.getTabAt(i)
            if (tab?.tag == tabId) {
                binding.tabLayout.removeTabAt(i)
                break
            }
        }
    }

    fun removeTabByListDoumentInfo(listDD: List<DownloadedDocumentInfo>){
        if (!isAdded || isDetached) return
        val listTab = viewModel.tabs.value ?: return
        listDD.forEach { dd ->
            for (tabItem in listTab) {
                if (tabItem.docInfo?.TST_UNQ_KY_VAL == dd.docInfo.TST_UNQ_KY_VAL) {
                    removeTabById(tabItem.id)
                    break
                }
            }
        }
    }

    fun openDocument(dd: DownloadedDocumentInfo) {
        val listTab = viewModel.tabs.value

        //열린 문서에 같은 문서가 있는지 검색
        if(listTab!=null) {
            for ((index, tabItem) in listTab.withIndex()){
                if (tabItem.docInfo?.TST_UNQ_KY_VAL == dd.docInfo.TST_UNQ_KY_VAL) {
                    viewModel.selectedTabIndex.value = index
                    return
                }
            }
        }

        val nowPdfViewer = setDocumentInfo(dd)
        //새로운 문서를 연다
        val selIndex = viewModel.addTab(nowPdfViewer, dd.docInfo)
        val newTabItem = viewModel.getTabInfo(selIndex)

        val tab = binding.tabLayout.newTab()
        tab.tag = newTabItem.id
        tab.customView = createTabView(newTabItem, selIndex)
        binding.tabLayout.addTab(tab)
    }
    fun showSelectedTabFragment(tabIndex: Int) {
        val listTab = viewModel.tabs.value
        if (listTab == null || listTab.size <= tabIndex) return

        val tab = listTab[tabIndex]
        val fragment = viewModel.getFragment(tab.id) ?: return

        // replace 대신 show/hide 방식으로 기존 Fragment 재사용
        val transaction = childFragmentManager.beginTransaction()

        // 이미 추가된 Fragment는 hide
        viewModel.tabs.value!!.forEach {
            val frag = viewModel.getFragment(it.id)
            if (frag != null && frag.isAdded) transaction.hide(frag)
        }

        if (fragment.isAdded) {
            transaction.show(fragment)
        } else {
            transaction.add(R.id.fragmentContainer, fragment, tab.id)
        }

        transaction.commitAllowingStateLoss()

        binding.tabLayout.selectTab(binding.tabLayout.getTabAt(tabIndex))
    }

    /** ---------------------------
     *  PdfViewerFragment 표시
     *  --------------------------- */
    private fun setDocumentInfo(openDocInfo: DownloadedDocumentInfo): PelsDocTabContainerFragment {
        val containerFragment = PelsDocTabContainerFragment()

        PelsLoginSessionStore.getLoginResponse()?.let{ loginInfo ->
            val wsUserInfo = DOWebSocketUserInfo(
                loginInfo.userId ?: "",
                loginInfo.userName ?: "",
                loginInfo.deptCode ?: "",
                loginInfo.jikje5 ?: "",
                )
            val args = Bundle()
            args.putParcelable("do_ws_user", wsUserInfo)
            containerFragment.arguments = args
        }

        containerFragment.viewLifecycleOwnerLiveData.observe(viewLifecycleOwner) { viewLifecycleOwner ->
            if (viewLifecycleOwner == null) return@observe
            containerFragment.listenerOpenedDocument = {
                listenerOpenedDocument?.invoke()
            }

            containerFragment.listenerCloseDocument = { fragment ->
                val tabId = viewModel.findTabIdForFragment(fragment)
                if (tabId != null) {
                    removeTabById(tabId)
                }
            }
        }

        containerFragment.setDocInfo(openDocInfo, userPermission)

        return containerFragment
    }
}