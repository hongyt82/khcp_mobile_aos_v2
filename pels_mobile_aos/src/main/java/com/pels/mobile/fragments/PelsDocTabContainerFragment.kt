package com.pels.mobile.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.daon.pdf_frame.data.ATTACHMENT_EVENT_TYPE
import com.daon.pdf_frame.data.AttachmentPPCEventInfo
import com.daon.pdf_frame.data.CtrlInfo
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.DocInfo
import com.daon.pdf_frame.data.LOG_NETWORK_STATUS
import com.daon.pdf_frame.data.NETWORK_STATUS
import com.daon.pdf_frame.data.OverlayInfo
import com.daon.pdf_frame.data.OverlayManager
import com.daon.pdf_frame.data.ReqDownloadImageInfo
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.data.nowKorea
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.pels.mobile.R
import com.pels.mobile.adapters.ChatMessage
import com.pels.mobile.adapters.MessageType
import com.pels.mobile.api.syncapi.chats.DOMessageCommunicator
import com.pels.mobile.api.syncapi.chats.DOChatMessageSender
import com.pels.mobile.api.syncapi.chats.DOChatMessageRecvHandler
import com.pels.mobile.databinding.FragmentDocTabContainerBinding
import com.pels.mobile.datas.ChatItem
import com.pels.mobile.datas.ChatUser
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.manager.DocUploadQueueManager
import com.pels.mobile.manager.StrokeSendQueueManager
import com.pels.mobile.frame.network.NetworkMonitor
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.viewmodel.PelsDocTabContainerViewModel
import com.pels.mobile.api.syncapi.websocket.DOBroadcastSyncTarget
import com.pels.mobile.api.syncapi.websocket.DOWebSocketEventHandler
import com.pels.mobile.api.syncapi.websocket.DOBroadcastMessageParser
import com.pels.mobile.api.syncapi.websocket.DOWebSocketMessageBuilder
import com.pels.mobile.api.syncapi.websocket.DORoomStateMessageHandler
import com.pels.mobile.api.syncapi.websocket.DOWebSocketUserInfo
import com.pels.mobile.api.syncapi.websocket.DOWebSocketConnection
import com.pels.mobile.api.syncapi.websocket.DORoomOpenRegistry
import com.pels.mobile.api.syncapi.websocket.DOWebSocketSender
import com.pels.mobile.dialogs.PelsAlertDialog
import com.pels.mobile.dialogs.PelsConfirmDialog
import com.pels.mobile.frame.config.PelsAppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import kotlin.getValue


class PelsDocTabContainerFragment: Fragment(), DOWebSocketEventHandler, DOMessageCommunicator,
    DOBroadcastSyncTarget {
    private lateinit var binding: FragmentDocTabContainerBinding
    private val viewModel: PelsDocTabContainerViewModel by viewModels()

    private var isPdfLoaded = false

    var listenerOpenedDocument: (()-> Unit)? = null
    var listenerCloseDocument: ((PelsDocTabContainerFragment)-> Unit)? = null
    var listenerChangeDocumentStatus: (()-> Unit)? = null

    var listenerNeedDownloadImage: ((ReqDownloadImageInfo)->Unit)? = null

    private var pdfViewerFragment: PdfViewerFragment? = null

    private val chatMessageHandler by lazy { DOChatMessageRecvHandler(this::addMessage) }
    private val broadcastMessageParser by lazy { DOBroadcastMessageParser() }
    private val webSocketMessageBuilder by lazy { DOWebSocketMessageBuilder() }
    private val roomStateMessageHandler by lazy {
        DORoomStateMessageHandler(
            runOnUiThread = { block -> activity?.runOnUiThread { block() } },
            getSyncTarget = { this },
            onSyncStart = { isApplyingRemoteSync = true },
            onSyncEnd = {
                isApplyingRemoteSync = false
                Log.d("DO_WS", "roomState applied, isApplyingRemoteSync=false")
            },
            setLastRemoteSync = { page, timeMs ->
                lastRemoteSyncPage = page
                lastRemoteSyncTime = timeMs
            },
            postDelayed = { delayMs, action -> binding.root.postDelayed(action, delayMs) },
        )
    }
    /** WebSocket/채팅용 현재 사용자. arguments에서 전달받거나 createDummy()로 생성한 식별 가능 Dummy 사용. */
    private val dummyWsUser by lazy { DOWebSocketUserInfo.createDummy() }
    private val currentWsUser: DOWebSocketUserInfo
        get() = arguments?.getParcelable(KEY_WS_USER) ?: dummyWsUser

    private val webSocketConnection by lazy {
        DOWebSocketConnection(
            getRoomId = { currentRoomId() },
            eventHandler = this,
            onSyncConnectedChange = { viewModel.syncConnected.postValue(it) },
            coroutineScope = CoroutineScope(Dispatchers.IO),
            getCurrentUser = { currentWsUser },
            onDuplicateRoom = { roomId ->
                Log.i("DO_WS", "duplicate room detected by server roomId=$roomId")
                // 서버가 (roomId, clientKey) 중복으로 새 연결을 4000 코드로 거부한 경우,
                // 해당 Room 은 실제로 뷰어가 열리지 않았으므로 Registry 에도 닫힌 상태로 정리해 둔다.
                DORoomOpenRegistry.markClosed(roomId)
                activity?.runOnUiThread {
//                    AlertDialog.Builder(context)
//                        .setTitle("알림")
//                        .setMessage("이미 이 문서는 다른 탭에서 열려 있습니다.")
//                        .setPositiveButton("확인") { _, _ ->
//                            // 중복 접속이므로 PdfViewer로 진입하지 않고 목록 화면을 유지한다.
//                            //loadTabListFragment()
//                        }
//                        .show()
                    PelsAlertDialog(requireContext(),
                        "이미 열려있는 문서입니다.",
                        ""){

                    }.show()
                }
            },
        )
    }
    private val webSocketSender by lazy {
        DOWebSocketSender(
            getRoomId = { currentRoomId() },
            isConnected = { viewModel.syncConnected.value == true },
            getSocket = { webSocketConnection.getSocket() }
        )
    }
    private val chatMessageSender by lazy {
        DOChatMessageSender(webSocketSender, webSocketMessageBuilder) { currentWsUser }
    }

    private fun currentRoomId(): String? = viewModel.docInfo?.docInfo?.CHCK_SNO?.let { "DOC$it" }

    /** 현재 DO 채팅 BottomSheet가 화면에 보이는지 계산 프로퍼티로 확인 */
//    private val isChatSheetVisible: Boolean
//        get() = parentFragmentManager
//            .findFragmentByTag(DOMessageBottomSheet.TAG)
//            ?.isVisible == true

    /** 원격에서 받은 movePage/setForm 적용 중일 때 true. 이때는 broadcast 전송 안 함(루프 방지). */
    @Volatile
    private var isApplyingRemoteSync = false

    /** 방금 원격으로 맞춘 페이지 번호 (재전송 방지용). */
    @Volatile
    private var lastRemoteSyncPage: Int? = null

    /** 방금 원격으로 맞춘 시점 (ms). */
    @Volatile
    private var lastRemoteSyncTime: Long = 0

    companion object {
        private const val KEY_WS_USER = "do_ws_user"

        fun newInstance(doc: DownloadedDocumentInfo, userPermission: USER_PERMISSION, wsUser: DOWebSocketUserInfo): PelsDocTabContainerFragment {
            val f = PelsDocTabContainerFragment()
            f.arguments = Bundle().apply {
                putParcelable("do_ws_user", wsUser)
                putParcelable("docInfo", doc)
                putSerializable("userPermission", userPermission)
            }
            return f
        }
    }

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

        val tag = "PDF_VIEWER"

        val fm = childFragmentManager
        var fragment = fm.findFragmentByTag(tag)

        if (fragment == null) {
            fragment = PdfViewerFragment()

            fm.beginTransaction()
                .add(R.id.containerLayout, fragment, tag)
                .commitNow()
        }

        pdfViewerFragment = fragment as PdfViewerFragment

        val docInfo = arguments?.getParcelable<DownloadedDocumentInfo>("docInfo")
        val userPermission = arguments?.getSerializable("userPermission") as USER_PERMISSION


        if (docInfo != null) {
            loadPdfFile(docInfo, userPermission = userPermission)
        }

        setObservers()
    }

    override fun onDestroy() {
        // 현재 열려 있던 RoomId가 있다면 Registry에서 닫힘 상태로 표시
        currentRoomId()?.let { roomId ->
            DORoomOpenRegistry.markClosed(roomId)
        }
        isApplyingRemoteSync = false
        lastRemoteSyncPage = null
        lastRemoteSyncTime = 0
        webSocketConnection.stop()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        //webSocketConnection.start()
    }

    override fun onPause() {
        super.onPause()
        webSocketConnection.stop()
    }

    private fun setObservers(){
        StrokeSendQueueManager.chageSendQueueStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                StrokeSendQueueManager.SEND_QUEUE_STATUS.done ->{
                    pdfViewerFragment?.setLogSendStatus(LOG_NETWORK_STATUS.complated)

                }
                StrokeSendQueueManager.SEND_QUEUE_STATUS.sending -> {
                    pdfViewerFragment?.setLogSendStatus(LOG_NETWORK_STATUS.sending)
                }
                else -> {
                    pdfViewerFragment?.setLogSendStatus(LOG_NETWORK_STATUS.faileSend)
                }
            }
        }

        NetworkMonitor.changeNetworkStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                NetworkMonitor.NETWORK_STATUS.connected -> {
                    pdfViewerFragment?.setNetworkStatus(NETWORK_STATUS.connected)
                }
                NetworkMonitor.NETWORK_STATUS.disconnected -> {
                    pdfViewerFragment?.setNetworkStatus(NETWORK_STATUS.disconnected)
                }
            }
        }

        viewModel.syncConnected.observe(viewLifecycleOwner) { connected ->
            // syncIndicator는 이제 MenuBarView에 있음 (ivSendQueueStatus 좌측)
            val roomId = currentRoomId() ?: "unknown"
            Log.i("DO_WS", "syncConnected changed: connected=$connected roomId=$roomId")
            pdfViewerFragment?.showNetworkSyncMode(connected == true)
            //chatUIController.setChatButtonVisible(connected == true)

            // 참여자 목록 FAB도 연결 상태에 따라 표시
            //userListController.setConnected(connected == true)

            // 최초/재연결 시점에 한 번 clientList 를 요청하여 초기 참여자 목록을 미리 채운다.
            if (connected == true) {
                requestClientList()
            }
        }

        DocUploadQueueManager.getInstance(requireContext()).eventSuccessIamgeUploaded.observe(viewLifecycleOwner) { upimgInfo ->
            val imgInfo = upimgInfo ?: return@observe
            if (imgInfo.CHCK_SNO != viewModel.docInfo?.docInfo?.CHCK_SNO) return@observe
            pdfViewerFragment?.updateAattachmentCamera(imgInfo)

            val overlayStr = viewModel.docInfo?.docSession?.overlayFile?.readText() ?: return@observe
            val overlayInfo = Gson().fromJson(overlayStr, OverlayInfo::class.java)
            val overlayManager = OverlayManager()
            overlayManager.set(overlayInfo)

            val attachment = overlayManager.findAttachmentCtrlInPage(imgInfo.pageNo, imgInfo.attachmentId) ?: return@observe
            attachment.url = imgInfo.url
            val valueJson = AttachmentPPCEventInfo(
                ATTACHMENT_EVENT_TYPE.CHANGE_URL.value,
                attachment
            )
            val userId = PelsLoginSessionStore.getLoginResponse()?.userId ?: ""
            val userNm = PelsLoginSessionStore.getLoginResponse()?.userName ?: ""
            val executorNm = DOFileManager.getInstance().getExecutorMainInfo(overlayInfo.doc?.publishId?.toLong() ?: 0, overlayManager.getOrNull()?.pwplId ?: "")?.name
            val value = Gson().toJson(valueJson)
            val pageTpl = overlayManager.getPageTpl(imgInfo.pageNo)
            val createTime = imgInfo.createImgDatetime
            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayInfo.doc?.id ?: "",
                    overlayInfo.doc?.publishId ?: "",
                    imgInfo.pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    attachment.id,
                    attachment.type
                ),
                userId,
                userNm,
                executorNm,
                value,
                createTime
            )

            Log.d("TIME_STAMP_LOG", "[change image url event]")
            StrokeSendQueueManager.getInstance().enqueue(ctrlLog)
            DocUploadQueueManager.getInstance(requireContext()).eventSuccessIamgeUploaded.postValue(null)
        }
    }

    fun loadPdfFile(openDocInfo: DownloadedDocumentInfo, userPermission: USER_PERMISSION){
        if (isPdfLoaded) return

        webSocketConnection.stop()
        viewModel.docInfo = openDocInfo
        viewModel.userPermission = userPermission

        if (pdfViewerFragment == null) {
            pdfViewerFragment = PdfViewerFragment()
        }

        val isReadyOnly = if (userPermission == USER_PERMISSION.inspector
            &&(openDocInfo.docInfo.STATUS=="R"||openDocInfo.docInfo.STATUS=="F")) false else true

        pdfViewerFragment?.apply {
            requestEnableMenuToolTop(
                viewModel.emtt
            )

            val docSession = openDocInfo.docSession
            setPdfFileInfo(
                docSession.pdfFile,
                null,
                docSession.overlayFile.absolutePath,
                docSession.constraintsFile.absolutePath,
                userPermission,
                isReadyOnly,
                docSession.imageDir.absolutePath
            )

            listenerPdfRenderStart = {
                binding.loadingLayout.visibility = View.VISIBLE
            }

            listenerPdfRenderEnd = {
                isPdfLoaded = true
                binding.loadingLayout.visibility = View.GONE
                listenerOpenedDocument?.invoke()
            }

            listenerCloseDocument = {
                this@PelsDocTabContainerFragment.listenerCloseDocument?.invoke(this@PelsDocTabContainerFragment)
            }

            listenerSaveDocument = {
                viewLifecycleOwner.lifecycle.run {
                    saveOverlayJson()
                }
                activity?.runOnUiThread {
                    Toast.makeText(context, "현재 문서가 저장되었습니다.", Toast.LENGTH_SHORT).show()
                }
            }

            listenerCompleteDocument = {
                activity?.runOnUiThread {
//                    AlertDialog.Builder(context)
//                        .setTitle("알림")
//                        .setMessage("현재 문서를 완료하겠습니까? 완료 후 문서가 닫힙니다.")
//                        .setPositiveButton("확인") { _, _ ->
//                            completeDocument()
//                            this@PelsDocTabContainerFragment.listenerCloseDocument?.invoke(this@PelsDocTabContainerFragment)
//                        }
//                        .setNegativeButton("취소", null)
//                        .create()
//                        .show()
                    PelsConfirmDialog(this.requireContext(),
                        "현재 문서를 완료하시겠습니까?",
                        "전송 후 수정이 불가능합니다."
                    ){
                        completeDocument()
                        this@PelsDocTabContainerFragment.listenerCloseDocument?.invoke(this@PelsDocTabContainerFragment)
                    }.show()
                }
            }

            listenerNewImageFileSaved = { imgInfo->
                saveOverlayJson()
                DocUploadQueueManager.getInstance(requireContext()).enqueueUploadImage(imgInfo)
            }

            listenerNeedDownloadImage = { imgInfo->
                listenerNeedDownloadImage?.invoke(imgInfo)
            }
        }

        pdfViewerFragment?.viewLifecycleOwnerLiveData?.observe(viewLifecycleOwner) { viewLifecycleOwner ->
            if (viewLifecycleOwner == null) return@observe

            pdfViewerFragment?.setUserId(PelsLoginSessionStore.getLoginResponse()?.userId ?: "")
            pdfViewerFragment?.setUserName(PelsLoginSessionStore.getLoginResponse()?.userName ?: "")

            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    pdfViewerFragment?.getPPCEvent()?.collect { ctrlLog ->
                        ctrlLog.createTime = nowKorea()
                        ctrlLog.doc.publishId = viewModel.docInfo?.docInfo?.CHCK_SNO.toString()
                        ctrlLog.doc.pwplId = viewModel.docInfo?.docInfo?.PWPL_ID ?: ""
                        ctrlLog.userNm = PelsLoginSessionStore.getLoginResponse()?.userName ?: ""
                        ctrlLog.executorNm = DOFileManager.getInstance().getExecutorMainInfo(ctrlLog.doc.publishId.toLong(), ctrlLog.doc.pwplId)?.name
                        when(ctrlLog.ctrl.type){
                            DOControlType.DRAWING.value -> {
                                Log.d("TIME_STAMP_LOG", "[drawing event] pdfViewerFragment?.getPPCEvent()?.collect")
                                StrokeSendQueueManager.getInstance().enqueue(ctrlLog)
                                saveOverlayJson()
                            }
                            DOControlType.ADD_PAGE.value -> {
                                Log.d("TIME_STAMP_LOG", "[add page event] pdfViewerFragment?.getPPCEvent()?.collect")
                                StrokeSendQueueManager.getInstance().enqueue(ctrlLog)
                                saveOverlayJson()
                            }
                            DOControlType.REMOVE_PAGE.value -> {
                                Log.d("TIME_STAMP_LOG", "[remove page event] pdfViewerFragment?.getPPCEvent()?.collect")
                                StrokeSendQueueManager.getInstance().enqueue(ctrlLog)
                                saveOverlayJson()
                            }
                        }

                        if (userPermission == USER_PERMISSION.inspector &&
                            openDocInfo.docInfo.STATUS == "R"
                        ) { // 🔥 상태 변경 로직  --> 최초 이벤트 발생 시
                            openDocInfo.docInfo.STATUS = "F"

                            DOFileManager.getInstance().updateDocumentStatus(
                                openDocInfo.docInfo.CHCK_SNO,
                                openDocInfo.docInfo.PWPL_ID ?: "",
                                openDocInfo.docInfo.STATUS!!
                            )

                            DocUploadQueueManager.getInstance(requireContext()).enqueueChangeStatus(
                                openDocInfo.docInfo.CHCK_SNO,
                                openDocInfo.docInfo.PWPL_ID ?: "",
                                openDocInfo.docInfo.STATUS!!
                            )

                            listenerChangeDocumentStatus?.invoke()
                        }

                        val jsonObject = JsonParser.parseString(ctrlLog.value).asJsonObject
                        if (jsonObject.has("eventType") && jsonObject.has("attachment")){
                            val attachmentEvent = Gson().fromJson(ctrlLog.value, AttachmentPPCEventInfo::class.java)
                            when (attachmentEvent.eventType){
                                ATTACHMENT_EVENT_TYPE.ADD.value -> {
                                    Log.d("TIME_STAMP_LOG", "[addAttachment event] pdfViewerFragment?.getPPCEvent()?.collect")
                                    StrokeSendQueueManager.getInstance().enqueue(ctrlLog)
                                }
                                ATTACHMENT_EVENT_TYPE.CHANGE_LAYOUT.value -> {
                                    Log.d("TIME_STAMP_LOG", "[changeLayoutAttachment event] pdfViewerFragment?.getPPCEvent()?.collect")
                                    StrokeSendQueueManager.getInstance().enqueue(ctrlLog)
                                }
                                ATTACHMENT_EVENT_TYPE.REMOVE.value -> {
                                    Log.d("TIME_STAMP_LOG", "[removeAttachment event] pdfViewerFragment?.getPPCEvent()?.collect")
                                    StrokeSendQueueManager.getInstance().enqueue(ctrlLog)
                                }
                                ATTACHMENT_EVENT_TYPE.CHANGE_URL.value -> {
                                    Log.d("TIME_STAMP_LOG", "[change image url event] pdfViewerFragment?.getPPCEvent()?.collect")
                                    StrokeSendQueueManager.getInstance().enqueue(ctrlLog)
                                }

                            }
                            saveOverlayJson()
                        }

                        if (isApplyingRemoteSync) return@collect
                        currentRoomId()?.let { rid ->
                            try {
                                val payload = webSocketMessageBuilder.buildBroadcastSetForm(
                                    roomId = rid,
                                    formId = ctrlLog.ctrl.id,
                                    value = ctrlLog.value,
                                    page = ctrlLog.doc.pageNo,
                                    ctrlType = ctrlLog.ctrl.type,
                                )
                                val extra = "formId=${ctrlLog.ctrl.id} page=${ctrlLog.doc.pageNo} type=${ctrlLog.ctrl.type}"
                                webSocketSender.sendRaw(payload, purpose = "setForm", extraLog = extra)
                            } catch (e: Exception) {
                                Log.e("DO_WS", "send setForm failed: ${e.message}")
                                PelsAppLog.captureError("DO_WS", "send setForm failed: ${e.message}", e)
                            }
                        }
                    }
                }
            }

            //페이지 값 변경 이벤트
            pdfViewerFragment?.listenerChangePageNum = { number ->
                if (!isApplyingRemoteSync) {

                    // 방금 원격으로 맞춘 페이지면 재전송 방지 (3대 단말 루프 방지)
                    val now = System.currentTimeMillis()
                    if (number == lastRemoteSyncPage && (now - lastRemoteSyncTime) < 1000) {
                        Log.d(
                            "DO_WS",
                            "skip movePage page=$number (recently synced, timeSinceSync=${now - lastRemoteSyncTime}ms)"
                        )
                    } else {

                        val doc_id = viewModel.docInfo!!.docInfo.CHCK_SNO
                        Log.d("control eventChangePageNum : ", "$number $doc_id")
                        currentRoomId()?.let { rid ->
                            val data = webSocketMessageBuilder.buildBroadcastMovePage(rid, number)
                            try {
                                webSocketSender.sendRaw(
                                    data,
                                    purpose = "movePage",
                                    extraLog = "page=$number"
                                )
                            } catch (e: Exception) {
                                Log.e("DO_WS", "send movePage failed: ${e.message}")
                                PelsAppLog.captureError("DO_WS", "send movePage failed: ${e.message}", e)
                            }
                        }
                    }
                }
            }

            pdfViewerFragment?.listenerClickSyncIndicator = {
                val roomId = currentRoomId()
                if (roomId!=null) {
                    val message = webSocketMessageBuilder.buildRequest(roomId)

                    webSocketSender.sendRaw(message, purpose = "request")
                }
            }

            pdfViewerFragment?.listenerBtnSyncMember = {
                requestClientList()
            }

            pdfViewerFragment?.chatViewModel?.listenerSendChatItem = { item ->
                val roomId = currentRoomId()
                if (!roomId.isNullOrEmpty()) {
                    when (item) {
                        is ChatItem.Message -> {
                            chatMessageSender.sendMessage(roomId, item.message)
                                .onSuccess {
                                    addMessage(it)
                                }
                        }

                        is ChatItem.MemberEvent -> {

                        }
                    }
                }
            }
        }

        //if (openDocInfo.docInfo.STATUS == "F") webSocketConnection.start()
    }

    /***********************채팅 송신 관련 사항***********************/
    /**
     * 현재 Room의 채팅 목록에 메시지를 추가한다.
     * 수신 메시지(DOChatMessageRecvHandler) 및 내가 보낸 메시지 전송 직후 로컬 반영 시 호출된다.
     */
    fun addMessage(message: ChatMessage) {
        val roomId = currentRoomId() ?: return
        Log.d("DO_WS", "← [addMessage] roomId=$roomId content=${message.content.take(20)}")
        requireActivity().runOnUiThread {
            //docChatViewModel.addMessage(roomId, message, isChatSheetVisible)

            when(message.type) {
                MessageType.USER -> {
                    val newItem = ChatItem.Message(
                        id = message.userId ?: "",
                        name = message.userName ?: "",
                        message = message.content,
                        time = message.datetime)

                    pdfViewerFragment?.addChatMessage(newItem)
                }
                MessageType.SYSTEM -> {
                    val memberType = if(message.content == "in") ChatItem.MemberEvent.Type.ENTER else ChatItem.MemberEvent.Type.LEAVE

                    val systemItem = ChatItem.MemberEvent(
                        id = message.userId ?: "",
                        name = message.userName ?: "",
                        type = memberType,
                        time = message.datetime)

                    pdfViewerFragment?.chatViewModel?.addMemberEvent(systemItem)
                }
            }
        }
    }

    override fun onMessageReceived(message: String){
        if (message == "PING") {
            Log.d("DO_WS", "← recv PING")
            return
        }
        val roomId = currentRoomId() ?: return
        try {
            val json = JSONObject(message)
            val msgType = json.optString("type")
            val msgRoomId = json.optString("roomId")
            Log.i("DO_WS", "← [서버수신] type=$msgType roomId=$msgRoomId rawLength=${message.length}")
            if (msgRoomId != roomId) {
                Log.d("DO_WS", "← recv message roomId mismatch: msgRoomId=$msgRoomId currentRoomId=$roomId")
                return
            }
            when (msgType) {
                "chat" -> {
                    Log.d("DO_WS", "← [서버수신] chat 메시지 처리 시작 roomId=$roomId")
                    chatMessageHandler.handleChatMessage(json)
                }
                "clientLeft" -> {
                    // 누군가 나간 경우: 히스토리/채팅 처리 후 최신 참여자 목록을 다시 요청
                    chatMessageHandler.handleClientLeftMessage(json)
                    requestClientList()
                }
                "newClient" -> {
                    // 누군가 들어온 경우: 히스토리/채팅 처리 후 최신 참여자 목록을 다시 요청
                    chatMessageHandler.handleNewClientMessage(json)
                    requestClientList()
                }
                "clientList" -> {
                    handleClientListMessage(json)
                }
                "broadcast", "broadcastAll" -> handleBroadcastMessage(json, roomId)
                "roomState" -> roomStateMessageHandler.handle(json, roomId)
                else -> {
                    Log.d("DO_WS", "← recv message type=$msgType (not handled)")
                }
            }
            if (msgType == "chat") {
                Log.d("DO_WS", "← [서버수신] chat 메시지 처리 완료 roomId=$roomId")
            }
        } catch (e: Exception) {
            Log.e("DO_WS", "onMessageReceived error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "onMessageReceived error: ${e.message}", e)
        }
    }

    private fun handleBroadcastMessage(json: JSONObject, roomId: String) {
        val action = broadcastMessageParser.parse(json) ?: return
        val event = action.event
        Log.d("DO_WS", "← recv broadcast event=$event roomId=$roomId")
        activity?.runOnUiThread {
            isApplyingRemoteSync = true
            Log.d("DO_WS", "isApplyingRemoteSync=true (prevent loop)")
            try {
                val pdf = pdfViewerFragment
                when (action) {
                    is DOBroadcastMessageParser.MovePage -> {
                        val page = action.page
                        Log.i("DO_WS", "← recv movePage page=$page (applying...)")
                        // 방금 맞춘 페이지 기록 (재전송 방지용)
                        lastRemoteSyncPage = page
                        lastRemoteSyncTime = System.currentTimeMillis()
                        if(pdf?.isSyncScroll() == true) pdf.syncJumpToPage(page)
                    }
                    is DOBroadcastMessageParser.SetForm -> {
                        val formId = action.formId
                        val value = action.value
                        val pageNum = action.pageNum
                        val ctrlType = action.ctrlType
                        Log.i(
                            "DO_WS",
                            "← recv setForm formId=$formId page=$pageNum value=$value type=${action.ctrlType} (applying...)"
                        )
                        if (formId.isNotEmpty()) pdf?.syncSetControlValue(formId, pageNum, value, ctrlType)
                    }
                    is DOBroadcastMessageParser.Unknown -> {
                        // no-op: Unknown event는 로깅만 하고 sync 플래그/딜레이 해제는 기존대로 수행
                    }
                }
            } finally {
                // syncJumpToPage 내부 postDelayed(150ms) 후 onPageChanged 발생하므로, 그 이후에 플래그 해제
                // 3대 단말에서 스크롤 완료가 400ms 넘게 걸릴 수 있어 800ms로 연장
                binding.root.postDelayed({
                    isApplyingRemoteSync = false
                    Log.d("DO_WS", "isApplyingRemoteSync=false (allow broadcast)")
                }, 800)
            }
        }
    }

    /** 현재 Room 의 clientList 요청 전송. */
    private fun requestClientList() {
        val roomId = currentRoomId() ?: return
        val payload = """{"roomId":"$roomId","type":"clientList"}"""
        try {
            webSocketSender.sendRaw(payload, purpose = "clientList")
            Log.d("DO_WS", "→ send clientList request roomId=$roomId")
        } catch (e: Exception) {
            Log.e("DO_WS", "send clientList failed: ${e.message}")
            PelsAppLog.captureError("DO_WS", "send clientList failed: ${e.message}", e)
        }
    }

    /**
     * DOMessageCommunicator 구현. 사용자가 채팅 바텀시트에서 전송 시 호출되며,
     * WebSocket 전송 후 성공 시 로컬 목록에 반영한다.
     */
    override fun sendMessage(message: String){
        val roomId = currentRoomId() ?: return
        chatMessageSender.sendMessage(roomId, message).onSuccess { addMessage(it) }
    }

    override fun dismiss(){
        // BottomSheet가 닫힐 때 별도 상태를 유지하지 않는다.
        // isChatSheetVisible 계산 프로퍼티로 항상 최신 상태를 조회한다.
    }

    override fun syncJumpToPage(pageNum1Based: Int) {
        pdfViewerFragment?.syncJumpToPage(pageNum1Based)
    }


    override fun syncSetControlValue(
        formId: String,
        pageNum: Int,
        value: String,
        ctrlType: String?,
        raw: JSONObject?,
    ) {
        pdfViewerFragment?.syncSetControlValue(formId, pageNum, value, ctrlType)
    }

    fun handleClientListMessage(json: JSONObject) {
        try {
            val users = json.optJSONArray("users") ?: return
            val newList = mutableListOf<ChatUser>()
            for (i in 0 until users.length()) {
                val user = users.optJSONObject(i) ?: continue
                val userId = user.optString("USER_ID", "")
                val userName = user.optString("USER_NAME", "")
                val deptName = user.optString("DEPT_NM", "")
                if (userId.isNotBlank() && newList.none { it.USER_ID == userId }) {
                    newList.add(ChatUser(userId, userName, deptName))
                }
            }

            pdfViewerFragment?.setChatUserList(newList)
        } catch (e: Exception) {
            Log.e("DO_WS", "DOUserListController.handleClientListMessage error: ${e.message}")
            PelsAppLog.captureError("DO_WS", "DOUserListController.handleClientListMessage error: ${e.message}", e)
        }
    }

    fun saveOverlayJson(){
        if(viewModel.userPermission != USER_PERMISSION.inspector) return
        val chckSno = viewModel.docInfo?.docInfo?.CHCK_SNO ?: return
        val pwplId = viewModel.docInfo?.docInfo?.PWPL_ID ?: ""
        val overlayManager = pdfViewerFragment?.getOverlayManager() ?: return
        overlayManager.setUpdateDateNow()
        val overlayInfo = pdfViewerFragment?.getOverlayManager()?.getOrNull() ?: return
        val overlayPath = viewModel.docInfo?.docSession?.overlayFile?.absolutePath ?: return
        val file = File(overlayPath)
        val overlayJson = Gson().toJson(overlayInfo)
        file.writeText(overlayJson)

        DocUploadQueueManager.getInstance(requireContext()).enqueueUpdateDoc(
            chckSno,
            pwplId,
            overlayPath
        )
    }

    private fun completeDocument(){
        if(viewModel.userPermission != USER_PERMISSION.inspector) return
        saveOverlayJson()

        val chckSno = viewModel.docInfo?.docInfo?.CHCK_SNO ?: return
        val pwplId = viewModel.docInfo?.docInfo?.PWPL_ID ?: ""
        val status = "C"
        viewModel.docInfo?.docInfo?.STATUS = status
        DOFileManager.getInstance().updateDocumentStatus(
            chckSno,
            pwplId,
            status
        )
        //문서업데이트 큐에 등록 -> 전송
        DocUploadQueueManager.getInstance(requireContext()).enqueueChangeStatus(
            chckSno,
            pwplId,
            status
        )

        //리스트에 알림....
        listenerChangeDocumentStatus?.invoke()
    }

    fun reloadOverlayFile(){
        pdfViewerFragment?.reloadOverlayFile()
    }
}