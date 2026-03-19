package com.pels.mobile.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.daon.pdf_frame.data.ChatItem
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.fragment.PdfViewerFragment
import com.pels.mobile.R
import com.pels.mobile.databinding.FragmentDocTabContainerBinding
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.viewmodel.PelsDocTabContainerViewModel
import kotlinx.coroutines.launch
import kotlin.getValue

class PelsDocTabContainerFragment: Fragment() {
    private lateinit var binding: FragmentDocTabContainerBinding
    private val viewModel: PelsDocTabContainerViewModel by viewModels()

    var listenerOpenedDocument: (()-> Unit)? = null
    var listenerCloseDocument: ((PelsDocTabContainerFragment)-> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_doc_tab_container, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel

        viewModel.pdfViewerFragment = PdfViewerFragment()
        viewModel.pdfViewerFragment?.requestEnableMenuToolTop(
            ENABLE_MENU_TOOL_TOP(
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
                TOOL_EDIT_PAGE = true,
                TOOL_EDIT_PAGE_ADD_TEXT_BOX = false,
                TOOL_EDIT_PAGE_ADD_CAMERA_BOX = true,
                TOOL_EDIT_PAGE_ADD_AUIDTOR_BOX = false,
                TOOL_USING_QR = false,
                TOOL_USING_GROUP_BOX = false,
                NETWORK_SYNC_MODE = true,
                STATUS_NETWORK = true,
                STATUS_STROKE_UPLOAD = true
            )
        )
    }

    fun loadPdfFile(openDocInfo: DownloadedDocumentInfo, userPermission: USER_PERMISSION){
        viewModel.docInfo = openDocInfo
        viewModel.userPermission = userPermission

        val fm = childFragmentManager
        val trans = fm.beginTransaction()

        if (viewModel.pdfViewerFragment == null) {
            viewModel.pdfViewerFragment = PdfViewerFragment()
            viewModel.pdfViewerFragment?.requestEnableMenuToolTop(
                ENABLE_MENU_TOOL_TOP(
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
                    TOOL_EDIT_PAGE = true,
                    TOOL_EDIT_PAGE_ADD_TEXT_BOX = false,
                    TOOL_EDIT_PAGE_ADD_CAMERA_BOX = true,
                    TOOL_EDIT_PAGE_ADD_AUIDTOR_BOX = false,
                    TOOL_USING_QR = false,
                    TOOL_USING_GROUP_BOX = false,
                    NETWORK_SYNC_MODE = true,
                    STATUS_NETWORK = true,
                    STATUS_STROKE_UPLOAD = true
                )
            )
        }

        viewModel.pdfViewerFragment?.apply {
            requestShowNetworkSyncMode(false)

            val dacSession = openDocInfo.docSession
            setPdfFileInfo(
                dacSession.pdfFile,
                null,
                dacSession.overlayFile.absolutePath,
                dacSession.constraintsFile.absolutePath,
                userPermission
            )

            listenerPdfRenderStart = {
                binding.loadingLayout.visibility = View.VISIBLE
            }

            listenerPdfRenderEnd = {
                binding.loadingLayout.visibility = View.GONE
                listenerOpenedDocument?.invoke()
            }

            listenerClosePage = {
                listenerCloseDocument?.invoke(this@PelsDocTabContainerFragment)
            }
        }
        //trans.show( viewModel.pdfViewerFragment!!)
        trans.add(R.id.containerLayout, viewModel.pdfViewerFragment!!, "PdfViewer")
        trans.commitNowAllowingStateLoss()
    }

    /** ---------------------------
     *  PdfViewerFragment 표시
     *  --------------------------- */
//    private fun loadPdfViewer(openDocInfo: PSOpenDocumentInfo) {
//        webSocketConnection.stop()
//        viewModel.openDocInfo = openDocInfo
//        val fm = childFragmentManager
//        val trans = fm.beginTransaction()
//
//        //if (viewModel.pdfViewerFragment == null) {
//        viewModel.pdfViewerFragment = PdfViewerFragment() //.newInstance(pdfPath)
//
//        viewModel.pdfViewerFragment?.viewLifecycleOwnerLiveData?.observe(viewLifecycleOwner) { viewLifecycleOwner ->
//            if (viewLifecycleOwner == null) return@observe
//            //viewModel.downloadOverlay(openDocInfo.pdfInfo)
//            viewModel.pdfViewerFragment!!.loadPdfFile(
//                openDocInfo.File,
//                null,
//                openDocInfo.overlayInfo,
//                openDocInfo.constraintsInfo,
//                userPermission
//            )
//
//            viewLifecycleOwner.lifecycleScope.launch {
//                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
//                    viewModel.pdfViewerFragment?.getPPCEvent()?.collect { ctrlLog ->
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
//
//            //페이지 값 변경 이벤트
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
//
//            viewModel.pdfViewerFragment?.listenerClickSyncIndicator = {
//                val roomId = currentRoomId()
//                if (roomId!=null) {
//                    val message = webSocketMessageBuilder.buildRequest(roomId)
//
//                    webSocketSender.sendRaw(message, purpose = "request")
//                }
//            }
//
//            viewModel.pdfViewerFragment?.listenerBtnSyncMember = {
//                requestClientList()
//            }
//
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
//
//            viewModel.pdfViewerFragment?.listenerClosePage = {
//                val isPdfVisible = viewModel.pdfViewerFragment?.isVisible == true
//                if (isPdfVisible) {
//                    showDialogSaveDoc()
//                }
//            }
//        }
//
//        trans.add(com.procedure.mobile.R.id.containerLayout, viewModel.pdfViewerFragment!!, "PdfViewer")
//        //} else {
//        //    viewModel.pdfViewerFragment?.updatePdfFile(file.path) // 이미 존재하면 내용 변경 처리
//        //}
//
//        // 리스트 숨기기
//        viewModel.pdfListFragment.let { trans.hide(it) }
//
//        // PDF show
//        trans.show( viewModel.pdfViewerFragment!!)
//        trans.commitNowAllowingStateLoss()
//
//        //chatUIController.startObservingUnreadCount()
//        webSocketConnection.start()
//    }
}