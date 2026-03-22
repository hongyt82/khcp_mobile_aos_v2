package com.procedure.mobile.psTest

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.daon.pdf_frame.data.ChatItem
import com.daon.pdf_frame.data.ChatUser
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.LOG_NETWORK_STATUS
import com.daon.pdf_frame.data.NETWORK_STATUS
import com.daon.pdf_frame.data.USER_PERMISSION
import com.daon.pdf_frame.fragment.PdfViewerFragment
import com.procedure.mobile.R
import com.procedure.mobile.adapter.ChatMessage
import com.procedure.mobile.adapter.MessageType
import com.procedure.mobile.apiTest.chats.DOChatMessageRecvHandler
import com.procedure.mobile.apiTest.chats.DOChatMessageSender
import com.procedure.mobile.apiTest.chats.DOChatViewModel
import com.procedure.mobile.apiTest.chats.DOMessageCommunicator
import com.procedure.mobile.apiTest.websocket.DOBroadcastMessageParser
import com.procedure.mobile.apiTest.websocket.DORoomOpenRegistry
import com.procedure.mobile.apiTest.websocket.DOWebSocketConnection
import com.procedure.mobile.apiTest.websocket.DOWebSocketEventHandler
import com.procedure.mobile.apiTest.websocket.DOWebSocketMessageBuilder
import com.procedure.mobile.apiTest.websocket.DOWebSocketSender
import com.procedure.mobile.apiTest.websocket.DOWebSocketUserInfo
import com.procedure.mobile.data.SocketUser
import com.procedure.mobile.databinding.FragmentPsTabLayoutContainerBinding
import com.procedure.mobile.network.NetworkMonitor
import com.procedure.mobile.network.SendQueueManager
import com.procedure.mobile.psTest.api.PSSendQueueManager
import com.procedure.mobile.websocket.DOBroadcastSyncTarget
import com.procedure.mobile.websocket.DORoomStateMessageHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.getValue

class PSTabLayoutContainerFragment : Fragment(), DOWebSocketEventHandler, DOMessageCommunicator,
    DOBroadcastSyncTarget {
    private lateinit var binding: FragmentPsTabLayoutContainerBinding
    private val viewModel = PSTabLayoutContainerViewModel()

    private var userPermission: USER_PERMISSION = USER_PERMISSION.viewer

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
                    AlertDialog.Builder(context)
                        .setTitle("알림")
                        .setMessage("이미 이 문서는 다른 탭에서 열려 있습니다.")
                        .setPositiveButton("확인") { _, _ ->
                            // 중복 접속이므로 PdfViewer로 진입하지 않고 목록 화면을 유지한다.
                            loadTabListFragment()
                        }
                        .show()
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

    private fun currentRoomId(): String? = viewModel.openDocInfo?.pdfInfo?.TST_UNQ_KY_VAL?.let { "DOC$it" }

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

    private var oldCtrLog: CtrlLog? = null //이벤트 중복 입력 방지용

    companion object {
        private const val KEY_WS_USER = "do_ws_user"

        fun newInstance(): PSTabLayoutContainerFragment {
            return PSTabLayoutContainerFragment()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentPsTabLayoutContainerBinding.inflate(inflater, container, false)
        binding.viewModel = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        // 초기 로드
        initTabListFragment()
        initObserver()

        return binding.root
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

    private fun initObserver(){
        viewModel.eventOpenDocument.observe(viewLifecycleOwner) { docinfo ->
            loadPdfViewer(docinfo)
        }

        viewModel.eventUploadedOverlayJson.observe(viewLifecycleOwner) { success ->
            if (success) {
                loadTabListFragment()
            }
        }

        viewModel.eventUploadedOverlayJson.observe(viewLifecycleOwner) { success->
            if (success) loadTabListFragment()
        }

        viewModel.eventErrorMessage.observe(viewLifecycleOwner){ message ->
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }

        PSSendQueueManager.chageSendQueueStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                PSSendQueueManager.SEND_QUEUE_STATUS.done ->{
                    viewModel.pdfViewerFragment?.setLogSendStatus(LOG_NETWORK_STATUS.complated)
                }
                PSSendQueueManager.SEND_QUEUE_STATUS.sending -> {
                    viewModel.pdfViewerFragment?.setLogSendStatus(LOG_NETWORK_STATUS.sending)
                }
                else -> {
                    viewModel.pdfViewerFragment?.setLogSendStatus(LOG_NETWORK_STATUS.faileSend)
                }
            }
        }

        NetworkMonitor.changeNetworkStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                NetworkMonitor.NETWORK_STATUS.connected -> {
                    viewModel.pdfViewerFragment?.setNetworkStatus(NETWORK_STATUS.connected)
                }
                NetworkMonitor.NETWORK_STATUS.disconnected -> {
                    viewModel.pdfViewerFragment?.setNetworkStatus(NETWORK_STATUS.disconnected)
                }
            }
        }

        viewModel.syncConnected.observe(viewLifecycleOwner) { connected ->
            // syncIndicator는 이제 MenuBarView에 있음 (ivSendQueueStatus 좌측)
            val roomId = currentRoomId() ?: "unknown"
            Log.i("DO_WS", "syncConnected changed: connected=$connected roomId=$roomId")
            viewModel.pdfViewerFragment?.showNetworkSyncMode(connected == true)
            //chatUIController.setChatButtonVisible(connected == true)

            // 참여자 목록 FAB도 연결 상태에 따라 표시
            //userListController.setConnected(connected == true)

            // 최초/재연결 시점에 한 번 clientList 를 요청하여 초기 참여자 목록을 미리 채운다.
            if (connected == true) {
                requestClientList()
            }
        }
    }

    private fun initTabListFragment() {
        val fm = childFragmentManager
        val trans = fm.beginTransaction()

        viewModel.pdfListFragment = PSPdfListFragment.newInstance("TabList")
        viewModel.pdfListFragment.setEventOpenDocument(viewModel.eventOpenDocument)

        trans.add(R.id.containerLayout, viewModel.pdfListFragment, "TabList")

        trans.show(viewModel.pdfListFragment)
        trans.commitNowAllowingStateLoss()
    }

    /** ---------------------------
     *  TabListFragment 표시
     *  --------------------------- */
    private fun loadTabListFragment() {
        val fm = childFragmentManager
        val trans = fm.beginTransaction()

        // PDF가 떠 있다면 hide
        viewModel.pdfViewerFragment?.let { fragment ->
            webSocketConnection.stop()
            trans.remove(fragment)
        }
        viewModel.pdfViewerFragment = null

        // 리스트 show
        trans.show(viewModel.pdfListFragment)
        trans.commitNowAllowingStateLoss()
    }

    /** ---------------------------
     *  PdfViewerFragment 표시
     *  --------------------------- */
    private fun loadPdfViewer(openDocInfo: PSOpenDocumentInfo) {
        webSocketConnection.stop()
        viewModel.openDocInfo = openDocInfo
        val fm = childFragmentManager
        val trans = fm.beginTransaction()

        //if (viewModel.pdfViewerFragment == null) {
        viewModel.pdfViewerFragment = PdfViewerFragment() //.newInstance(pdfPath)

        viewModel.pdfViewerFragment?.viewLifecycleOwnerLiveData?.observe(viewLifecycleOwner) { viewLifecycleOwner ->
            if (viewLifecycleOwner == null) return@observe
            //viewModel.downloadOverlay(openDocInfo.pdfInfo)
            viewModel.pdfViewerFragment!!.loadPdfFile(
                openDocInfo.File,
                null,
                openDocInfo.overlayInfo,
                openDocInfo.constraintsInfo,
                userPermission
            )

            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    viewModel.pdfViewerFragment?.getPPCEvent()?.collect { ctrlLog ->
                        oldCtrLog?.apply {
                            if (ctrlLog.ctrl.id == ctrl.id &&
                                ctrlLog.ctrl.type == ctrl.type &&
                                ctrlLog.doc.pageNo == doc.pageNo &&
                                ctrlLog.doc.id == doc.id &&
                                ctrlLog.doc.publishId == doc.publishId &&
                                ctrlLog.value == value &&
                                ctrlLog.user == user &&
                                ctrlLog.createTime == createTime) return@collect
                        }

                        ctrlLog.createTime = nowTimeKorea()
                        ctrlLog.doc.publishId = viewModel.openDocInfo?.pdfInfo?.TST_UNQ_KY_VAL.toString()
                        if(ctrlLog.ctrl.type == "drawing") {
                            Log.d("test", "[drawing event] viewModel.pdfViewerFragment?.getPPCEvent()?.collect")
                            PSSendQueueManager.getInstance(requireContext()).enqueue(ctrlLog)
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
                            }
                        }

                        oldCtrLog = ctrlLog
                    }
                }
            }

            //페이지 값 변경 이벤트
            viewModel.pdfViewerFragment?.listenerChangePageNum = { number ->
                if (!isApplyingRemoteSync) {

                    // 방금 원격으로 맞춘 페이지면 재전송 방지 (3대 단말 루프 방지)
                    val now = System.currentTimeMillis()
                    if (number == lastRemoteSyncPage && (now - lastRemoteSyncTime) < 1000) {
                        Log.d(
                            "DO_WS",
                            "skip movePage page=$number (recently synced, timeSinceSync=${now - lastRemoteSyncTime}ms)"
                        )
                    } else {

                        val doc_info = viewModel.openDocInfo!!.pdfInfo.TST_UNQ_KY_VAL
                        Log.d("control eventChangePageNum : ", "$number $doc_info")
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
                            }
                        }
                    }
                }
            }

            viewModel.pdfViewerFragment?.listenerClickSyncIndicator = {
                val roomId = currentRoomId()
                if (roomId!=null) {
                    val message = webSocketMessageBuilder.buildRequest(roomId)

                    webSocketSender.sendRaw(message, purpose = "request")
                }
            }

            viewModel.pdfViewerFragment?.listenerBtnSyncMember = {
                requestClientList()
            }

            viewModel.pdfViewerFragment?.chatViewModel?.listenerSendChatItem = {item ->
                val roomId = currentRoomId()
                if (!roomId.isNullOrEmpty()) {
                    when (item) {
                        is ChatItem.Message -> {
                            chatMessageSender.sendMessage(roomId, item.message).onSuccess {
                                addMessage(it)
                            }
                        }

                        is ChatItem.MemberEvent -> {

                        }
                    }
                }
            }

            viewModel.pdfViewerFragment?.listenerClosePage = {
                val isPdfVisible = viewModel.pdfViewerFragment?.isVisible == true
                if (isPdfVisible) {
                    showDialogSaveDoc()
                }
            }
        }

        trans.add(R.id.containerLayout, viewModel.pdfViewerFragment!!, "PdfViewer")
        //} else {
        //    viewModel.pdfViewerFragment?.updatePdfFile(file.path) // 이미 존재하면 내용 변경 처리
        //}

        // 리스트 숨기기
        viewModel.pdfListFragment.let { trans.hide(it) }

        // PDF show
        trans.show( viewModel.pdfViewerFragment!!)
        trans.commitNowAllowingStateLoss()

        //chatUIController.startObservingUnreadCount()
        webSocketConnection.start()
    }

    /** ---------------------------
     *  뒤로 가기 처리
     *  PdfViewer → TabList로 전환
     *  --------------------------- */
    fun handleBackPressed(): Boolean {
        val isPdfVisible = viewModel.pdfViewerFragment?.isVisible == true

        return if (isPdfVisible) {
            showDialogSaveDoc()
            true
        } else {
            false
        }
    }

    fun showDialogSaveDoc(){
        val dialog = AlertDialog.Builder(context)
            .setTitle("알림")
            .setMessage("문서를 저장하시겠습니까?")
            .setPositiveButton("저장") { _, _ ->
                viewModel.uploadOverlay(requireContext())
            }
            .setNegativeButton("취소"){ _, _ ->
                loadTabListFragment()
            }
            .create()
        dialog.show()
    }

    private fun nowTimeKorea(): String {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS")
        return LocalDateTime.now(ZoneId.of("Asia/Seoul")).format(formatter)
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
                val pdf = viewModel.pdfViewerFragment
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
        }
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

                    viewModel.pdfViewerFragment?.chatViewModel?.addChatMessage(newItem)
                }
                MessageType.SYSTEM -> {
                    val memberType = if(message.content == "in") ChatItem.MemberEvent.Type.ENTER else ChatItem.MemberEvent.Type.LEAVE

                    val systemItem = ChatItem.MemberEvent(
                        id = message.userId ?: "",
                        name = message.userName ?: "",
                        type = memberType,
                        time = message.datetime)

                    viewModel.pdfViewerFragment?.chatViewModel?.addMemberEvent(systemItem)
                }
            }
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
        viewModel.pdfViewerFragment?.syncJumpToPage(pageNum1Based)
    }


    override fun syncSetControlValue(
        formId: String,
        pageNum: Int,
        value: String,
        ctrlType: String?,
        raw: JSONObject?,
    ) {
        viewModel.pdfViewerFragment?.syncSetControlValue(formId, pageNum, value, ctrlType)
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

            viewModel.pdfViewerFragment?.setChatUserList(newList)
        } catch (e: Exception) {
            Log.e("DO_WS", "DOUserListController.handleClientListMessage error: ${e.message}")
        }
    }
}