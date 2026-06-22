package com.pels.mobile.fragments

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.View.GONE
import android.view.View.VISIBLE
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.compose.runtime.traceEventEnd
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.daon.pdf_frame.data.LOG_NETWORK_STATUS
import com.daon.pdf_frame.data.NETWORK_STATUS
import com.daon.pdf_frame.data.ReqDownloadImageInfo
import com.daon.pdf_frame.data.USER_PERMISSION
import com.google.android.material.tabs.TabLayout
import com.pels.mobile.R
import com.pels.mobile.databinding.FragmentDocTabBinding
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.TabItem
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.viewmodel.PelsDocTabViewModel
import com.pels.mobile.api.syncapi.websocket.DOWebSocketUserInfo
import com.pels.mobile.frame.network.NetworkMonitor
import com.pels.mobile.manager.DocUploadQueueManager
import com.pels.mobile.manager.StrokeSendQueueManager
import kotlin.getValue

class PelsDocTabFragment : Fragment() {

    private lateinit var binding: FragmentDocTabBinding
    private val viewModel: PelsDocTabViewModel by viewModels()

    private var userPermission: USER_PERMISSION = USER_PERMISSION.viewer

    var listenerClose:(()->Unit)?=null
    var listenerOpenedDocument:(()->Unit)?=null

    var listenerChangeDocumentStatus:(()->Unit)?=null

    var listenerNeedDownloadImage: ((ReqDownloadImageInfo)->Unit)? = null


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

        // 🔥 핵심: 회전 복구
        restoreAfterRotation()

        StrokeSendQueueManager.chageSendQueueStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                StrokeSendQueueManager.SEND_QUEUE_STATUS.done ->{
                    setLogNetWorkStatus(LOG_NETWORK_STATUS.complated)
                }
                StrokeSendQueueManager.SEND_QUEUE_STATUS.sending -> {
                    setLogNetWorkStatus(LOG_NETWORK_STATUS.sending)
                }
                else -> {
                    setLogNetWorkStatus(LOG_NETWORK_STATUS.faileSend)
                }
            }
        }

        DocUploadQueueManager.chageUpdateQueueStatus.observe(viewLifecycleOwner) { status ->
            when (status.status) {
                DocUploadQueueManager.SEND_QUEUE_STATUS.done ->{
                    setLogNetWorkStatus(LOG_NETWORK_STATUS.complated)
                }
                DocUploadQueueManager.SEND_QUEUE_STATUS.sending -> {
                    setLogNetWorkStatus(LOG_NETWORK_STATUS.sending)
                }
                else -> {
                    setLogNetWorkStatus(LOG_NETWORK_STATUS.faileSend)
                }
            }
        }

        NetworkMonitor.changeNetworkStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                NetworkMonitor.NETWORK_STATUS.connected -> {
                    setNetworkStatus(NETWORK_STATUS.connected)
                }
                NetworkMonitor.NETWORK_STATUS.disconnected -> {
                    setNetworkStatus(NETWORK_STATUS.disconnected)
                }
            }
        }
    }

    private fun setupObservers() {
        viewModel.tabs.observe(viewLifecycleOwner) { tabs ->
            restoreTabs(tabs)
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

    private fun restoreTabs(tabs: List<TabItem>) {
        binding.tabLayout.removeAllTabs()

        tabs.forEachIndexed { index, tabItem ->
            val tab = binding.tabLayout.newTab()
            tab.tag = tabItem.id
            tab.customView = createTabView(tabItem, index)
            binding.tabLayout.addTab(tab)
        }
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

    private fun restoreAfterRotation() {
        val tabs = viewModel.tabs.value ?: return
        if (tabs.isEmpty()) return

        restoreTabs(tabs)

        val index = viewModel.selectedTabIndex.value ?: 0

        binding.root.post {
            // ❗ 여기서 openDocument 절대 호출하면 안됨
            showSelectedTabFragment(index)
        }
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

    fun reloadOverlayFile(CHCK_SNO:Long, PWPL_ID: String){
        val listTab = viewModel.tabs.value

        listTab?.forEachIndexed { index, tabItem ->
            if (tabItem.docInfo?.docInfo?.CHCK_SNO == CHCK_SNO && tabItem.docInfo?.docInfo?.PWPL_ID == PWPL_ID) {
                val fm = childFragmentManager
                val transaction = fm.beginTransaction()
                val fragment = fm.findFragmentByTag(tabItem.id) as? PelsDocTabContainerFragment

                if (fragment is PelsDocTabContainerFragment){
                    fragment.reloadOverlayFile()
                }

                return
            }
        }
    }

    fun removeTabByListDoumentInfo(listDD: List<DownloadedDocumentInfo>){
        if (!isAdded || isDetached) return
        val listTab = viewModel.tabs.value ?: return
        listDD.forEach { dd ->
            for (tabItem in listTab) {
                if (tabItem.docInfo?.docInfo?.CHCK_SNO == dd.docInfo.CHCK_SNO &&
                    tabItem.docInfo?.docInfo?.PWPL_ID == dd.docInfo.PWPL_ID
                ) {
                    removeTabById(tabItem.id)
                    break
                }
            }
        }
    }

    fun openDocument(dd: DownloadedDocumentInfo){
        val listTab = viewModel.tabs.value

        listTab?.forEachIndexed { index, tabItem ->
            if (tabItem.docInfo?.docInfo?.CHCK_SNO == dd.docInfo.CHCK_SNO &&
                tabItem.docInfo.docInfo.PWPL_ID == dd.docInfo.PWPL_ID) {
                viewModel.selectedTabIndex.value = index
                return
            }
        }

        val selIndex = viewModel.addTab(dd)
    }

    fun showSelectedTabFragment(tabIndex: Int) {
        if (!isAdded) {
            Log.e("TAB", "Fragment not attached")
            return
        }

        if (view == null) {
            Log.e("TAB", "View destroyed")
            return
        }

        val listTab = viewModel.tabs.value ?: return
        if (listTab.size <= tabIndex) return

        val tab = listTab[tabIndex]
        val tag = tab.id

        val fm = childFragmentManager
        val transaction = fm.beginTransaction()

        // 🔥 기존 fragment 모두 hide
        fm.fragments.forEach { transaction.hide(it) }

        var fragment = fm.findFragmentByTag(tag) as? PelsDocTabContainerFragment

        if (fragment == null) {
            // 🔥 기존 fragment 못 찾았을 때만 생성
            fragment = setDocumentInfo(tab.docInfo!!, tag)
            transaction.add(R.id.fragmentContainer, fragment, tag)
        } else {
            // 🔥 이미 존재하면 show만
            transaction.show(fragment)
        }

        transaction.commitAllowingStateLoss()

        binding.tabLayout.selectTab(binding.tabLayout.getTabAt(tabIndex))
    }

    /** ---------------------------
     *  PdfViewerFragment 표시
     *  --------------------------- */
    private fun setDocumentInfo(openDocInfo: DownloadedDocumentInfo, tabId: String): PelsDocTabContainerFragment {
        val fm = childFragmentManager

        // 🔥 기존 Fragment 재사용 (핵심)
        var fragment = fm.findFragmentByTag(tabId) as? PelsDocTabContainerFragment

        if (fragment == null) {

            val loginInfo = PelsLoginSessionStore.getLoginResponse()

            val wsUserInfo = DOWebSocketUserInfo(
                loginInfo?.userId ?: "",
                loginInfo?.userName ?: "",
                loginInfo?.deptNm ?: "",
                loginInfo?.jikje5 ?: "",
            )

            userPermission = findUserPermission(openDocInfo)

            fragment = PelsDocTabContainerFragment.newInstance(
                openDocInfo,
                userPermission,
                wsUserInfo
            )

            // 🔥 최초 생성 시에만 listener 연결
            fragment.viewLifecycleOwnerLiveData.observe(viewLifecycleOwner) { owner ->
                if (owner == null) return@observe

                fragment.listenerOpenedDocument = {
                    listenerOpenedDocument?.invoke()
                }

                fragment.listenerCloseDocument = {
                    removeTabById(tabId)
                }

                fragment.listenerChangeDocumentStatus = {
                    listenerChangeDocumentStatus?.invoke()
                }

                fragment.listenerNeedDownloadImage = { imgInfo->
                    listenerNeedDownloadImage?.invoke(imgInfo)
                }
            }
        }

        return fragment
    }

    private fun findUserPermission(dd: DownloadedDocumentInfo): USER_PERMISSION {
        val loginId = PelsLoginSessionStore.getLoginResponse()?.userId ?: ""
        return if(dd.docInfo.CHKPR_ID == loginId) USER_PERMISSION.inspector
        //else if(dd.docInfo.CNMR_ID == loginId) USER_PERMISSION.verifier
        //else if(dd.docInfo.ATWT_RQST_YN == "Y") USER_PERMISSION.auditor
        else USER_PERMISSION.viewer
    }

    fun setNetworkStatus(status: NETWORK_STATUS){
        when (status) {
            NETWORK_STATUS.connected -> {
                binding.ivNetworkStatus.visibility = GONE
                binding.ivSendQueueStatus.visibility = VISIBLE
            }
            NETWORK_STATUS.disconnected -> {
                binding.ivNetworkStatus.visibility = VISIBLE
                binding.ivSendQueueStatus.visibility = GONE
            }
        }
    }

    fun setLogNetWorkStatus(status: LOG_NETWORK_STATUS){
        binding.ivSendQueueStatus.setImageResource(
            when (status) {
                LOG_NETWORK_STATUS.complated ->  R.drawable.ic_sync_completed
                LOG_NETWORK_STATUS.sending -> R.drawable.ic_sync_send
                LOG_NETWORK_STATUS.faileSend -> R.drawable.ic_sync_error
            }
        )
    }
}