package com.pels.mobile.fragments

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.fragment.PdfViewerFragment
import com.google.android.material.tabs.TabLayout
import com.pels.mobile.R
import com.pels.mobile.databinding.FragmentDocTabBinding
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.TabItem
import com.pels.mobile.fragments.menu.PelsMyDocListFragment
import com.pels.mobile.viewmodel.PelsDocTabViewModel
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

    var lisenerClose:(()->Unit)?=null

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
            binding.tabLayout.removeAllTabs()
            tabs.forEachIndexed { index, tabItem ->
                val tab = binding.tabLayout.newTab()
                tab.customView = createTabView(tabItem, index)
                binding.tabLayout.addTab(tab)
            }
        }

        viewModel.selectedTabIndex.observe(viewLifecycleOwner) { index ->
            showSelectedTabFragment(index)
        }

        viewModel.eventClose.observe(viewLifecycleOwner) {
            lisenerClose?.invoke()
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

        if  (index == 0){
            btnClose.visibility = View.GONE
        }

        titleView.text = tabItem.title

        btnClose.setOnClickListener {
            viewModel.removeTab(index)
        }

        return tabView
    }

    fun openDocument(dd: DownloadedDocumentInfo) {
        val lsitTab = viewModel.tabs.value

        //열린 문서에 같은 문서가 있는지 검색
        if(lsitTab!=null) {
            for ((index, tabItem) in lsitTab.withIndex()){
                if (tabItem.docInfo?.docInfo?.TST_UNQ_KY_VAL == dd.docInfo.TST_UNQ_KY_VAL) {
                    viewModel.selectedTabIndex.value = index
                    return
                }
            }
        }

        val nowPdfViewer = loadPdfViewer(dd)
        //새로운 문서를 연다
        viewModel.addTab(nowPdfViewer)
    }
    fun showSelectedTabFragment(tabIndex: Int) {
        val listTab = viewModel.tabs.value
        if (listTab == null || listTab.size <= tabIndex) return

        val tab = viewModel.tabs.value!![tabIndex]
        val fragment = viewModel.getFragment(tab.id) ?: tab.fragment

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
    }

    /** ---------------------------
     *  PdfViewerFragment 표시
     *  --------------------------- */
    private fun loadPdfViewer(openDocInfo: DownloadedDocumentInfo): PdfViewerFragment {
        //webSocketConnection.stop()
        //viewModel.openDocInfo = openDocInfo
        val fm = childFragmentManager
        val trans = fm.beginTransaction()

        //if (viewModel.pdfViewerFragment == null) {
        val pdfViewerFragment = PdfViewerFragment() //.newInstance(pdfPath)

        pdfViewerFragment.viewLifecycleOwnerLiveData.observe(viewLifecycleOwner) { viewLifecycleOwner ->
            if (viewLifecycleOwner == null) return@observe
            //viewModel.downloadOverlay(openDocInfo.pdfInfo)
            pdfViewerFragment.loadPdfFile(
                openDocInfo.docSession.pdfFile,
                null,
                openDocInfo.docSession.overlayFile.absolutePath,
                openDocInfo.docSession.constraintsFile.absolutePath,
                userPermission
            )

//            viewLifecycleOwner.lifecycleScope.launch {
//                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
//                    pdfViewerFragment?.getPPCEvent()?.collect { ctrlLog ->
//                        oldCtrLog?.apply {
//                            if (ctrlLog.ctrl.id == ctrl.id &&
//                                ctrlLog.ctrl.type == ctrl.type &&
//                                ctrlLog.doc.pageNo == doc.pageNo &&
//                                ctrlLog.doc.id == doc.id &&
//                                ctrlLog.doc.publishId == doc.publishId &&
//                                ctrlLog.value == value &&
//                                ctrlLog.user == user &&
//                                ctrlLog.createTime == createTime) return@collect
//                        }
//
//                        ctrlLog.createTime = nowTimeKorea()
//                        ctrlLog.doc.publishId = viewModel.openDocInfo?.pdfInfo?.TST_UNQ_KY_VAL.toString()
//                        if(ctrlLog.ctrl.type == "drawing") {
//                            Log.d("test", "[drawing event] viewModel.pdfViewerFragment?.getPPCEvent()?.collect")
//                            PSSendQueueManager.getInstance(requireContext()).enqueue(ctrlLog)
//                        }
//
//                        if (isApplyingRemoteSync) return@collect
//                        currentRoomId()?.let { rid ->
//                            try {
//                                val payload = webSocketMessageBuilder.buildBroadcastSetForm(
//                                    roomId = rid,
//                                    formId = ctrlLog.ctrl.id,
//                                    value = ctrlLog.value,
//                                    page = ctrlLog.doc.pageNo,
//                                    ctrlType = ctrlLog.ctrl.type,
//                                )
//                                val extra = "formId=${ctrlLog.ctrl.id} page=${ctrlLog.doc.pageNo} type=${ctrlLog.ctrl.type}"
//                                webSocketSender.sendRaw(payload, purpose = "setForm", extraLog = extra)
//                            } catch (e: Exception) {
//                                Log.e("DO_WS", "send setForm failed: ${e.message}")
//                            }
//                        }
//
//                        oldCtrLog = ctrlLog
//                    }
//                }
//            }

            //페이지 값 변경 이벤트
//            viewModel.pdfViewerFragment?.listenerChangePageNum = { number ->
//                if (!isApplyingRemoteSync) {
//
//                    // 방금 원격으로 맞춘 페이지면 재전송 방지 (3대 단말 루프 방지)
//                    val now = System.currentTimeMillis()
//                    if (number == lastRemoteSyncPage && (now - lastRemoteSyncTime) < 1000) {
//                        Log.d(
//                            "DO_WS",
//                            "skip movePage page=$number (recently synced, timeSinceSync=${now - lastRemoteSyncTime}ms)"
//                        )
//                    } else {
//
//                        val doc_info = viewModel.openDocInfo!!.pdfInfo.TST_UNQ_KY_VAL
//                        Log.d("control eventChangePageNum : ", "$number $doc_info")
//                        currentRoomId()?.let { rid ->
//                            val data = webSocketMessageBuilder.buildBroadcastMovePage(rid, number)
//                            try {
//                                webSocketSender.sendRaw(
//                                    data,
//                                    purpose = "movePage",
//                                    extraLog = "page=$number"
//                                )
//                            } catch (e: Exception) {
//                                Log.e("DO_WS", "send movePage failed: ${e.message}")
//                            }
//                        }
//                    }
//                }
//            }

//            viewModel.pdfViewerFragment?.listenerClickSyncIndicator = {
//                val roomId = currentRoomId()
//                if (roomId!=null) {
//                    val message = webSocketMessageBuilder.buildRequest(roomId)
//
//                    webSocketSender.sendRaw(message, purpose = "request")
//                }
//            }

//            viewModel.pdfViewerFragment?.listenerBtnSyncMember = {
//                requestClientList()
//            }

//            viewModel.pdfViewerFragment?.chatViewModel?.sendEvent?.observe(viewLifecycleOwner) { item ->
//                val roomId = currentRoomId() ?: return@observe
//                when(item) {
//                    is ChatItem.Message ->{
//                        chatMessageSender.sendMessage(roomId, item.message).onSuccess {
//                            addMessage(it)
//                        }
//                    }
//                    is ChatItem.MemberEvent -> {
//
//                    }
//                }
//
//            }

//            pdfViewerFragment?.listenerClosePage = {
//                val isPdfVisible = pdfViewerFragment?.isVisible == true
//                if (isPdfVisible) {
//                    showDialogSaveDoc()
//                }
//            }
        }

        //chatUIController.startObservingUnreadCount()
        //webSocketConnection.start()

        return pdfViewerFragment
    }
}