package com.procedure.mobile.fragment

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import android.widget.ToggleButton
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.checkbox.MaterialCheckBox
import com.procedure.mobile.R
import com.procedure.mobile.adapter.ChatMessage
import com.procedure.mobile.adapter.MessageType
import com.procedure.mobile.adapter.UserAdapter
import com.procedure.mobile.data.EtcJobFormDetail
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.data.parsePjbData
import com.procedure.mobile.dialog.MessageBottomSheet
import com.procedure.mobile.data.SocketUser
import com.procedure.mobile.interface_class.MasterButtonListener
import com.procedure.mobile.interface_class.MessageCommunicator
import com.procedure.mobile.interface_class.WebSocketEventHandler
import com.procedure.mobile.isPhone
import com.procedure.mobile.network.AndornotWebSocketListener
import com.procedure.mobile.network.createRetrofitService
import com.procedure.mobile.network.createRetrofitUploadService
import com.procedure.mobile.paramDefault
import com.procedure.mobile.paramFont
import com.procedure.mobile.saveComplete
import com.procedure.mobile.saveFailed
import com.procedure.mobile.showMessageDialog
import com.procedure.mobile.updateMemoDataUrl
import com.procedure.mobile.updateMemoDataUrlReverse
import com.procedure.mobile.wsUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.WebSocket
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PjbViewerFragment : Fragment(), WebSocketEventHandler, MessageCommunicator,
    MasterButtonListener {
    private var TST_UNQ_KY_VAL: Int = 0

    private var roomId: String = ""
    var readOnly: Boolean = false
    private var masterId: String = ""
    private var userCount = 0
    private var userList = mutableListOf<SocketUser>()

    private lateinit var title: String
    private var originFileSize: Int = 0
    private var FRM_UNQ_KY_VAL: Int = 0
    lateinit var PRSTS_CFY: String

    private lateinit var txtPageNo: EditText

    //private var topViewer: OZReportViewer? = null

    private var parent_layout: ViewGroup? = null
    //private var listener: OZReportCommandListener? = null


    private var procedureFileList: MutableList<String> = mutableListOf()

    private var activityStartTime: Long = 0

    private var unqKyVal: Int = -1
    private var atctCfy: String = ""

    var didChange = false

    private var followPage: MaterialCheckBox? = null
    private var webSocket: WebSocket? = null
    private val viewModel: MessageViewModel by activityViewModels()

    private lateinit var userRecyclerView: RecyclerView
    private lateinit var userAdapter: UserAdapter

    private lateinit var badgeUser: TextView
    private lateinit var badgeChat: TextView

    private var didShowChatSheet = false

    private fun showChatSheet() {
        val fragmentManager = parentFragmentManager
        val existingFragment = fragmentManager.findFragmentByTag("MessageBottomSheet")
        if (existingFragment == null) {
            viewModel.clearUnreadCount(roomId)
            val messageBottomSheet = MessageBottomSheet.newInstance(roomId)
            messageBottomSheet.setCommunicator(this)
            didShowChatSheet = true
            messageBottomSheet.show(fragmentManager, "MessageBottomSheet")
        }
    }

    private fun syncMode(isSync: Boolean) {
        try {
            requireActivity().runOnUiThread {
                val progressBar = view?.findViewById<ProgressBar>(R.id.progressBar)
                val btnSync = view?.findViewById<ImageButton>(R.id.btnSync)
                val btnUser = view?.findViewById<ImageButton>(R.id.btnUser)
                val btnFabChat = view?.findViewById<RelativeLayout>(R.id.btnFabChat)

                if (isSync) {
                    val badgeUserCount = badgeUser.text.toString().toIntOrNull()

                    if (badgeUserCount != null && badgeUserCount > 0) {
                        badgeUser.visibility = View.VISIBLE
                    }

                    progressBar?.visibility = View.GONE
                    btnUser?.visibility = View.VISIBLE
                    btnFabChat?.visibility = View.VISIBLE

                    if (UserInfo.USER_ID == masterId) {
                        btnSync?.visibility = View.GONE
                    } else {
                        btnSync?.visibility = View.VISIBLE
                    }
                } else {
                    badgeUser.visibility = View.GONE
                    userRecyclerView.visibility = View.GONE

                    progressBar?.visibility = View.VISIBLE
                    btnSync?.visibility = View.GONE
                    btnUser?.visibility = View.GONE
                    btnFabChat?.visibility = View.GONE
                }
            }
        } catch (e: Exception) {
            Log.e("DAON ws", "syncMode: ${e.message}")
        }
    }

    fun addMessage(message: ChatMessage) {
        requireActivity().runOnUiThread {
            viewModel.addMessage(roomId, message, didShowChatSheet)
        }
    }

    override fun dismiss() {
        didShowChatSheet = false
    }

    override fun sendMessage(message: String) {
        try {
            val currentTime =
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

            val data = """
                            {
                                "roomId": "$roomId",
                                "type": "chat",
                                "value": {
                                    "senderDept": "${UserInfo.DEPT_NM}",
                                    "senderId": "${UserInfo.USER_ID}",
                                    "senderName": "${UserInfo.USER_NAME}",
                                    "message": "${message.replace("\n", "<br>")}",
                                    "createdAt": "$currentTime"
                                }
                            }
                        """.trimIndent()

            webSocket?.send(data)
        } catch (e: Exception) {
            Log.e("DAON ws", "sendMessage: ${e.message}")
        }
    }

    override fun onMessageReceived(message: String) {
        try {
            if (message == "PING") {
                return
            }

            val json = JSONObject(message)

            if (json.getString("roomId") == roomId) {
                requireActivity().runOnUiThread {
                    val msgType = json.getString("type")

                    if (msgType == "chat") {
                        try {
                            val msgData = json.getJSONObject("value")

                            val senderDept = msgData.getString("senderDept")
                            val senderId = msgData.getString("senderId")
                            val senderName = msgData.getString("senderName")
                            val chatMessage = msgData.getString("message").replace("<br>", "\n")
                            val createdAt = msgData.getString("createdAt")

                            addMessage(
                                ChatMessage(
                                    chatMessage,
                                    MessageType.USER,
                                    createdAt,
                                    senderDept,
                                    senderId,
                                    senderName
                                )
                            )
                        } catch (ee: Exception) {
                            Log.e("DAON ws", "chat error : ${ee.toString()}")
                        }
                    } else if (msgType == "request") {
                        if (UserInfo.USER_ID == masterId) {
                            try {
                                val msgData = json.getJSONObject("value")

                                val ip = msgData.getString("ip")
                                val port = msgData.getString("port")


//                                val jsonReport =
//                                    /topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT")
//
//                                val jsonArray = JSONArray(jsonReport)
//
//                                val newObject = JSONObject()
//
//                                for (i in 0 until jsonArray.length()) {
//                                    val jsonObject = jsonArray.getJSONObject(i)
//                                    val inputObject = jsonObject.getJSONObject("Input")
//
//                                    for (key in inputObject.keys()) {
//                                        val value = inputObject.getString(key)
//                                        newObject.put(key, value)
//                                    }
//                                }
//
//                                val inputJson = newObject.toString()
//
//                                val memo = topViewer?.GetInformation("MEMO_DATA")
//                                val page =
//                                    topViewer?.GetInformation("CURRENT_PAGE")?.toIntOrNull() ?: 1
//
//                                val data = """
//                                {
//                                    "roomId": "$roomId",
//                                    "type": "response",
//                                    "value": {
//                                        "ip": "$ip",
//                                        "port": $port,
//                                        "data": {
//                                            "document": $inputJson,
//                                            "draw": "$memo",
//                                            "page": "$page"
//                                        }
//                                    }
//                                }
//                            """.trimIndent()
//
//                                webSocket?.send(data)
//
//                                Toast.makeText(
//                                    requireContext(),
//                                    "최신 데이터 요청을 처리했습니다.",
//                                    Toast.LENGTH_SHORT
//                                )
//                                    .show()

                            } catch (e: Exception) {
                                Toast.makeText(
                                    requireContext(),
                                    "최신 데이터 요청 응답 실패",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                    } else if (msgType == "response") {
                        try {
                            val msgData = json.getJSONObject("value")
                            val document = msgData.getJSONObject("document")
                            val draw = msgData.getString("draw")
                            val page = msgData.getString("page")

//                            for (key in document.keys()) {
//                                val value = document.getString(key)
//                                val reportCount =
//                                    (topViewer?.GetInformation("REPORT_COUNT"))?.toIntOrNull() ?: 0
//
//                                val jsonData = "{ \"${key}\": \"${value}\" }"
//
//                                for (i in 0 until reportCount) {
//                                    topViewer?.Document()
//                                        ?.TriggerExternalEventByDocIndex(
//                                            i,
//                                            "call_shim_f_setvalues",
//                                            jsonData,
//                                            ""
//                                        )
//                                }
//                            }
//
//                            topViewer?.Script("memo_data=${draw}")
//                            topViewer?.Script("movepage=${page}")

                            Toast.makeText(
                                requireContext(),
                                "최신 데이터를 반영 하였습니다.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } catch (e: Exception) {
                            Toast.makeText(requireContext(), "최신 데이터 반영 실패", Toast.LENGTH_SHORT)
                                .show()
                        }
                    } else if (msgType == "broadcast" || msgType == "broadcastAll") {
                        val msgData = json.getJSONObject("value")

                        val event = msgData.getString("event")

//                        if (followPage?.isChecked == true && event == "movePage") {
//                            val page = msgData.getString("page")
//                            topViewer?.Script("movepage=${page}")
//                        } else if (event == "setForm") {
//
//                            val formId = msgData.getString("formId")
//                            val value = msgData.getString("value")
//
//                            val reportCount =
//                                (topViewer?.GetInformation("REPORT_COUNT"))?.toIntOrNull() ?: 0
//
//                            val jsonData = "{ \"${formId}\": \"${value}\" }"
//
//                            for (i in 0 until reportCount) {
//                                topViewer?.Document()
//                                    ?.TriggerExternalEventByDocIndex(
//                                        i,
//                                        "call_shim_f_setvalues",
//                                        jsonData,
//                                        ""
//                                    )
//                            }
//                        } else if (event == "commentDraw") {
//                            var memo = msgData.getString("memo")
//                            memo = updateMemoDataUrl(memo)
//
//                            val page = topViewer?.GetInformation("CURRENT_PAGE")?.toIntOrNull() ?: 1
//                            topViewer?.Script("memo_data=${memo}")
//                            topViewer?.Script("movepage=${page}")
//                        }
                    } else if (msgType == "clientList") {
                        val users = json.getJSONArray("users")

                        userList.clear()

                        for (i in 0 until users.length()) {
                            val user = users.getJSONObject(i)

                            val userId = user.getString("USER_ID")
                            val ty = ""

                            userList.add(
                                SocketUser(
                                    userId,
                                    user.getString("USER_NAME"),
                                    user.getString("DEPT_NM"),
                                    ty
                                )
                            )
                        }

                        badgeUser.visibility = View.VISIBLE
                        badgeUser.text = userList.size.toString()

                        userCount = userList.size

                        userAdapter = UserAdapter(userList)
                        userRecyclerView.adapter = userAdapter
                    }
                }
            }
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "웹소켓 예외 발생 - ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupBadges() {
        badgeChat.text = (viewModel.getUnreadCountForRoom(roomId).value ?: 0).toString()
        badgeChat.visibility = if ((viewModel.getUnreadCountForRoom(roomId).value
                ?: 0) > 0
        ) View.VISIBLE else View.GONE

        badgeUser.text = userCount.toString()
        badgeUser.visibility = View.VISIBLE
    }

    override fun onSaveClickHandler(isLeft: Boolean) {
        super.onSaveClickHandler(isLeft)

        //(activity as? MasterActivity)?.showLoading()

        val now = SimpleDateFormat("yyyyMMddHHmmss_SSS").format(Date())

        val externalStorageVolumes =
            ContextCompat.getExternalFilesDirs(requireContext(), null)
        val primaryExternalStorage = externalStorageVolumes[0]

        val paramSep = ";OZ;" //구분자

//        val toSvrMemo = updateMemoDataUrlReverse(topViewer!!.GetInformation("MEMO_DATA"))
//        topViewer?.Script("memo_data=${toSvrMemo}")
//
//        topViewer?.ScriptEx(
//            "save",
//            "export.format=ozd" + paramSep +
//                    "export.mode=silent" + paramSep +
//                    "export.confirmsave=false" + paramSep +
//                    "export.path=${primaryExternalStorage}" + paramSep +
//                    "export.filename=" + "${now}.ozd" + paramSep,
//            paramSep
//        )

        val service = createRetrofitUploadService()

        val file = File("${primaryExternalStorage}/${now}.ozd")

        val requestFile = file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

        val tstUnqKyValRequestBody =
            TST_UNQ_KY_VAL.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val divRequestBody = "UPDATE".toRequestBody("text/plain".toMediaTypeOrNull())
        val classRequestBody = "JOB".toRequestBody("text/plain".toMediaTypeOrNull())
        val unqIdRequestBody = "".toRequestBody("text/plain".toMediaTypeOrNull())
        val unqKyValRequestBody =
            unqKyVal.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val regPrIdRequestBody =
            UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())
        val regPrNmRequestBody =
            UserInfo.USER_NAME!!.toRequestBody("text/plain".toMediaTypeOrNull())
        val userIdRequestBody =
            UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())

        lifecycleScope.launch {
            try {
                val response = service.uploadPjbFile(
                    tstUnqKyValRequestBody,
                    divRequestBody,
                    classRequestBody,
                    regPrIdRequestBody,
                    regPrNmRequestBody,
                    unqIdRequestBody,
                    unqKyValRequestBody,
                    userIdRequestBody,
                    body
                )

                didChange = false

                showMessageDialog(
                    requireActivity(),
                    null,
                    saveComplete
                )

            } catch (e: Exception) {
                showMessageDialog(
                    requireActivity(),
                    null,
                    saveFailed
                )
            }
            finally {
                //(activity as? MasterActivity)?.hideLoading()
            }
        }
    }

    override fun onApprovalClickHandler(isLeft: Boolean) {
        super.onApprovalClickHandler(isLeft)

        AlertDialog.Builder(requireContext())
            .setTitle("안내")
            .setMessage("PJB 최종 승인 하시겠습니까?")
            .setPositiveButton("예") { dialog, which ->
                doApproval()
            }
            .setNegativeButton("아니오") { dialog, which ->
                dialog.dismiss()
            }
            .setCancelable(false)
            .create()
            .show()
    }

    private fun doApproval() {
        val now = SimpleDateFormat("yyyyMMddHHmmss_SSS").format(Date())

        val externalStorageVolumes =
            ContextCompat.getExternalFilesDirs(requireContext(), null)
        val primaryExternalStorage = externalStorageVolumes[0]

        val paramSep = ";OZ;" //구분자

//        val toSvrMemo = updateMemoDataUrlReverse(topViewer!!.GetInformation("MEMO_DATA"))
//        topViewer?.Script("memo_data=${toSvrMemo}")
//
//        topViewer?.ScriptEx(
//            "save",
//            "export.format=ozd" + paramSep +
//                    "export.mode=silent" + paramSep +
//                    "export.confirmsave=false" + paramSep +
//                    "export.path=${primaryExternalStorage}" + paramSep +
//                    "export.filename=" + "${now}.ozd" + paramSep,
//            paramSep
//        )

        val service = createRetrofitUploadService()

        val file = File("${primaryExternalStorage}/${now}.ozd")

        val requestFile = file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

        val tstUnqKyValRequestBody =
            TST_UNQ_KY_VAL.toString().toRequestBody("text/plain".toMediaTypeOrNull())

        val divRequestBody = "UPDATE".toRequestBody("text/plain".toMediaTypeOrNull())
        val classRequestBody = "JOB".toRequestBody("text/plain".toMediaTypeOrNull())
        val unqIdRequestBody = "".toRequestBody("text/plain".toMediaTypeOrNull())
        val unqKyValRequestBody =
            unqKyVal.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val regPrIdRequestBody =
            UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())
        val regPrNmRequestBody =
            UserInfo.USER_NAME!!.toRequestBody("text/plain".toMediaTypeOrNull())
        val userIdRequestBody =
            UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())

        lifecycleScope.launch {
            try {
                val response = service.uploadPjbFile(
                    tstUnqKyValRequestBody,
                    divRequestBody,
                    classRequestBody,
                    regPrIdRequestBody,
                    regPrNmRequestBody,
                    unqIdRequestBody,
                    unqKyValRequestBody,
                    userIdRequestBody,
                    body
                )
            } catch (e: Exception) {
                Log.e("DAON file . exception", e.toString())
            }
        }

        val apiService = createRetrofitService()

        lifecycleScope.launch {
            try {
                val xmlData = apiService.setCfy(
                    TST_UNQ_KY_VAL,
                    "F"
                )

                PRSTS_CFY = "F"

                //(activity as? MasterActivity)?.setMenuOff(isLeft)
                //topViewer?.Script("disable_input_all")

                didChange = false

                showMessageDialog(
                    requireActivity(),
                    "안내",
                    "PJB 최종 승인 완료"
                )

            } catch (e: Exception) {
                Log.e("DAON file . exception", e.toString())
                Toast.makeText(requireContext(), "PJB 최종 승인 오류 !", Toast.LENGTH_SHORT).show()
            }
        }

    }

    override fun onDestroyView() {
        super.onDestroyView()

        try {
            //topViewer?.dispose()
            parent_layout?.removeAllViews()

            if (webSocket != null) {
                webSocket?.close(1000, null)
            }
        } catch (e: Exception) {
            Log.e("DAON ", "onDestroyView 에서 자원해제 실패: ${e.message}")
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        //topViewer?.dispose()
    }

    override fun onDetach() {
        super.onDetach()

       // topViewer?.dispose()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        TST_UNQ_KY_VAL = arguments?.getInt("TST_UNQ_KY_VAL") ?: -1

        readOnly = arguments?.getBoolean("readOnly") ?: false
        roomId = "PJB$TST_UNQ_KY_VAL"
        masterId = UserInfo.USER_ID ?: ""

        atctCfy = arguments?.getString("atctCtfy") ?: ""
        title = arguments?.getString("title") ?: ""
        procedureFileList = arguments?.getStringArrayList("procedureFileList")?.toMutableList()
            ?: mutableListOf()
        originFileSize = arguments?.getInt("originFileSize") ?: 0
        FRM_UNQ_KY_VAL = arguments?.getInt("FRM_UNQ_KY_VAL") ?: 0
        PRSTS_CFY = arguments?.getString("PRSTS_CFY") ?: ""
        unqKyVal = arguments?.getInt("UNQ_KY_VAL") ?: 0

        //(activity as? MasterActivity)?.setMasterButtonListener(this)

        activityStartTime = SystemClock.elapsedRealtime()

        return inflater.inflate(
            if (isPhone) R.layout.fragment_viewer_pjb_phone else R.layout.fragment_viewer_pjb,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        badgeUser = view.findViewById(R.id.badgeUser)
        badgeChat = view.findViewById(R.id.badgeChat)

        val btnFabChat: RelativeLayout = view.findViewById(R.id.btnFabChat)
        val btnUser: ImageButton = view.findViewById(R.id.btnUser)
        val btnSync = view.findViewById<View>(R.id.btnSync) as ImageButton
        val btnFollowPage = view.findViewById<View>(R.id.btnFollowPage) as ImageView

        followPage = view.findViewById<View>(R.id.followPage) as MaterialCheckBox

        if (followPage?.visibility == View.VISIBLE) {
            followPage?.setOnCheckedChangeListener { buttonView, isChecked ->
                if (isChecked) {
                    Toast.makeText(requireContext(), "페이지 동기화 활성화", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "페이지 동기화 비활성화", Toast.LENGTH_SHORT).show()
                }
            }
        }

        activityStartTime = SystemClock.elapsedRealtime()

        txtPageNo = view.findViewById(R.id.txtPageNo)


        showDocument()

        if (PRSTS_CFY == "A") {
            setupBadges()

            btnFabChat.setOnClickListener {
                showChatSheet()
            }

            viewModel.getUnreadCountForRoom(roomId).observe(viewLifecycleOwner, Observer { count ->
                requireActivity().runOnUiThread {
                    badgeChat.text = count.toString()
                    badgeChat.visibility = if (count > 0) View.VISIBLE else View.GONE
                }
            })

            userRecyclerView = view.findViewById(R.id.userRecyclerView)
            userRecyclerView.layoutManager =
                LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false)

            userAdapter = UserAdapter(userList)
            userRecyclerView.adapter = userAdapter

            btnUser.setOnClickListener { v: View? ->
                if (userRecyclerView.visibility == View.GONE) {
                    userRecyclerView.visibility = View.VISIBLE
                } else {
                    userRecyclerView.visibility = View.GONE
                }
            }

            btnSync.setOnClickListener {
                val message = """
                            {
                                "roomId": "$roomId",
                                "type": "request"
                            }
                        """.trimIndent()

                try {
                    webSocket?.send(message)
                } catch (e: Exception) {
                    Log.e("DAON ws.exp", "${e.message}")
                }
            }

            if (UserInfo.USER_ID == masterId) {
                followPage?.visibility = View.GONE
                btnFollowPage.visibility = View.GONE
            }

            btnFollowPage.setOnClickListener {
                followPage?.isChecked = !(followPage?.isChecked ?: false)
            }

            startWebSocket()
        } else {
            btnFabChat.visibility = View.GONE
            btnUser.visibility = View.GONE
            btnSync.visibility = View.GONE

            badgeUser.visibility = View.GONE
            badgeChat.visibility = View.GONE

            followPage?.visibility = View.GONE
            btnFollowPage.visibility = View.GONE

            val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
            progressBar.visibility = View.GONE

            //(activity as? MasterActivity)?.setMenuOff(isLeft)
        }

        val thumbnailBtn = view.findViewById<View>(R.id.thumbnailBtn) as ImageView
        thumbnailBtn.setOnClickListener {
            //topViewer!!.Script("showthumbnail")
        }
        val btnHomePage = view.findViewById<View>(R.id.btnHomePage) as ImageView
        btnHomePage.setOnClickListener {
            //topViewer?.Script("home")
        }
        val btnLastPage = view.findViewById<View>(R.id.btnLastPage) as ImageView
        btnLastPage.setOnClickListener {
            //topViewer?.Script("end")
        }
        val btnPrevPage = view.findViewById<View>(R.id.btnPrevPage) as ImageView
        btnPrevPage.setOnClickListener {
            //topViewer?.Script("prev")
        }
        val btnNextPage = view.findViewById<View>(R.id.btnNextPage) as ImageView
        btnNextPage.setOnClickListener {
           // topViewer?.Script("next")
        }
        txtPageNo.setOnEditorActionListener { v, actionId, event ->
           // topViewer?.Script("movepage=${v.text}")

            val imm =
                requireActivity().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(v.windowToken, 0)

            v.clearFocus()
            true
        }

        val toggleMode = view.findViewById<View>(R.id.toggleMode) as ToggleButton
        toggleMode.setOnCheckedChangeListener { buttonView, isChecked ->
            if (isChecked) {
               // topViewer?.Script("mode_comment_all")
            } else {
               // topViewer?.Script("mode_input_all")
            }
        }
    }

    private suspend fun getPjbData(): EtcJobFormDetail? {
        val service = createRetrofitService()

        return try {
            val xmlData = service.getPjbData(TST_UNQ_KY_VAL)

            parsePjbData(xmlData)
        } catch (e: Exception) {
            Log.e("DAON api-exp.", e.toString())
            Toast.makeText(requireContext(), "헤더 데이터 불러오기 오류 !", Toast.LENGTH_SHORT).show()
            null
        }
    }

//    private fun getEformData(): String? {
//        val eFormData = StringBuffer()
//        val reportCnt: Int = topViewer!!.GetInformation("REPORT_COUNT").toInt()
//        for (i in 0 until reportCnt) {
//            eFormData.append(topViewer!!.GetInformation("EFORM_DATA_AT=$i")).append("@OZSEP@")
//        }
//
//        return eFormData.toString()
//    }
//
//    private fun getJsonData(): String? {
//        return topViewer!!.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT")
//    }

    private fun getFormDataById(formId: String?): String? {
        if (formId == null)
            return null

//        val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: return null
//
//        val jsonArray = JSONArray(json)
//
//        for (i in 0 until jsonArray.length()) {
//            val jsonObject = jsonArray.getJSONObject(i)
//            val inputObject = jsonObject.getJSONObject("Input")
//
//            if (inputObject.has(formId)) {
//                return inputObject.getString(formId)
//            }
//        }
        return null
    }

    private fun showDocument() {
        parent_layout =
            view?.findViewById<View>(R.id.ozLayout) as ViewGroup

        parent_layout?.removeAllViews()

//        listener = object : OZReportCommandListener() {
//            override fun OZProgressCommand(step: String, state: String, reportname: String) {}
//
//            override fun OZExportCommand(
//                code: String,
//                path: String,
//                filename: String,
//                pagecount: String,
//                filepaths: String
//            ) {
//                println("===========OZExportCommand $code $path $filename $pagecount $filepaths")
//            }
//
//            override fun OZUserActionCommand(type: String, attr: String) {
//                try {
//                    val json = JSONObject(attr)
//                    val screentool = json.optString("screentool")
//
//                    if (type == "CommentDraw" || type == "CommentErase" || type == "MoveComp" || (type == "ScreenTool" && screentool == "comment")) {
//                        didChange = true
//                    }
//
//                    if (type == "ScreenTool" && screentool == "hand") {
//                        val toggleMode = view?.findViewById<View>(R.id.toggleMode) as ToggleButton
//                        if (toggleMode.isChecked) {
//                            toggleMode.isChecked = false
//                        }
//                    }
//
//                    if (type == "ScreenTool" && screentool == "comment") {
//                        val toggleMode = view?.findViewById<View>(R.id.toggleMode) as ToggleButton
//                        if (!toggleMode.isChecked) {
//                            toggleMode.isChecked = true
//                        }
//                    }
//                } catch (e: Exception) {
//                    Log.e("DAON command : Exp.OZUserAction", e.toString())
//                }
//
//                if (type == "CommentDraw" || type == "CommentErase" || type == "MoveComp") {
//                    val memo = topViewer?.GetInformation("MEMO_DATA");
//
//                    val message = """
//                            {
//                                "roomId": "$roomId",
//                                "type": "broadcast",
//                                "value": {
//                                    "event": "commentDraw",
//                                    "memo": "$memo"
//                                }
//                            }
//                        """.trimIndent()
//                    try {
//                        webSocket?.send(message)
//                    } catch (e: Exception) {
//                        Log.e("DAON ws", e.toString())
//                    }
//                }
//            }
//
//            override fun OZPageChangeCommand(s: String) {
//                println("===========OZPageChangeCommand $s")
//
//                val currentPage =
//                    topViewer?.GetInformation("CURRENT_PAGE")?.toIntOrNull() ?: 1
//
//                txtPageNo.setText(currentPage.toString())
//
//                try {
//                    if (UserInfo.USER_ID == masterId) {
//                        val message = """
//                            {
//                                "roomId": "$roomId",
//                                "type": "broadcast",
//                                "value": {
//                                    "event": "movePage",
//                                    "page": "$currentPage"
//                                }
//                            }
//                        """.trimIndent()
//
//                        webSocket?.send(message)
//                    }
//                } catch (e: Exception) {
//                    Log.e("DAON ws", "error: ${e.message}")
//                }
//            }
//
//            override fun OZReportChangeCommand(s: String) {
//                println("===========OZReportChangeCommand $s")
//            }
//
//            override fun OZErrorCommand(
//                code: String,
//                message: String,
//                detailmessage: String,
//                reportname: String
//            ) {
//                Log.e(
//                    "command : OZError",
//                    "code:$code message:$message detailmessage:$detailmessage reportname:$reportname"
//                )
//            }
//
//            override fun OZUserEvent(s: String, s1: String, s2: String, docIndex: String): String {
//                return super.OZUserEvent(s, s1, s2, docIndex)
//            }
//
//
//            override fun OZEFormInputEventCommand(s: String, s1: String, s2: String, s3: String) {
//
//                super.OZEFormInputEventCommand(s, s1, s2, s3);
//
//                if (s2 == "OnValueChanged" || s2 == "OnClick") {
//                    didChange = true
//                }
//
//                if (s2 == "OnValueChanged" || s2 == "OnKillFocus") {
//                    val message = """
//                            {
//                                "roomId": "$roomId",
//                                "type": "broadcast",
//                                "value": {
//                                    "event": "setForm",
//                                    "formId": "$s1",
//                                    "value": "${getFormDataById(s1) ?: ""}"
//                                }
//                            }
//                        """.trimIndent()
//
//                    try {
//                        webSocket?.send(message)
//                    } catch (e: Exception) {
//                        Log.e("DAON ws", e.toString())
//                    }
//                }
//
//                if (s1 == "TextBox1" && s2 == "OnValueChanged" && PRSTS_CFY == "A") {
//                    // 서명시 승인버튼 실행
//                    onApprovalClickHandler(true)
//                }
//            }
//        }

        val externalStorageVolumes = ContextCompat.getExternalFilesDirs(requireContext(), null)
        val primaryExternalStorage = externalStorageVolumes[0]

        lifecycleScope.launch {

            val pjbHeader = getPjbData()

            var params = paramDefault
            params += paramFont

            var pjbHeaderJson = ""

            if (pjbHeader != null) {
                pjbHeaderJson = "{"
                pjbHeaderJson += "\"A080200001_tbx_1\":\"${pjbHeader.WRK_SCTN_NM}\","
                pjbHeaderJson += "\"A080200001_tbx_2\":\"${pjbHeader.MTNG_HSMPR_ID}\","
                pjbHeaderJson += "\"A080200001_tbx_3\":\"${pjbHeader.HOGI}\","
                pjbHeaderJson += "\"A080200001_tbx_4\":\"${pjbHeader.WRKOR_NO}\","
                pjbHeaderJson += "\"A080200001_tbx_5\":\"${pjbHeader.MTNG_DY}\","
                pjbHeaderJson += "\"A080200001_tbx_6\":\"${pjbHeader.MTNG_PLC_NM}\","
                pjbHeaderJson += "\"A080200001_tbx_7\":\"${pjbHeader.MTNG_PLC_NM}\","
                pjbHeaderJson += "\"A080200001_tbx_8\":\"${pjbHeader.WRK_NM}\","
                pjbHeaderJson += "\"A080200001_tbx_9\":\"${pjbHeader.PRCDOC_NO}(${pjbHeader.PRCDOC_RVSN_NO})\""
                pjbHeaderJson += "}"
            }

            params += "connection.reportname=$primaryExternalStorage/${procedureFileList[0]}\n";  //all_related_textbox.ozr
            params += "connection.openfile=$primaryExternalStorage/${procedureFileList[0]}\n" //all_related_textbox.ozr
            params += "connection.inputjson=$pjbHeaderJson\n"
            params += "viewer.external_functions_path=$primaryExternalStorage/gfn.js\n" //gfn.js
            //params += "viewer.externaleventshim=" + getCallshimStr() + "\n"

            var openfile = ""

            if (procedureFileList.size > 1) {
                var i = 1

                for (file in procedureFileList.subList(1, procedureFileList.size)) {
                    params += "child${i}.connection.reportname=$primaryExternalStorage/$file\n";  //all_related_textbox.ozr
                    params += "child${i}.connection.openfile=$primaryExternalStorage/$file\n" //all_related_textbox.ozr

                    openfile += "child${i}.connection.reportname=$primaryExternalStorage/$file\n";  //all_related_textbox.ozr
                    openfile += "child${i}.connection.openfile=$primaryExternalStorage/$file\n" //all_related_textbox.ozr
                    openfile += "child${i}.ozd.saveall=true\n"
                    i++
                }
            }


//            topViewer = OZReportAPI.createViewer(parent_layout, listener, params, "\n")
//
//            var memo = topViewer?.GetInformation("MEMO_DATA") ?: "";
//            memo = updateMemoDataUrl(memo)
//
//            topViewer?.Script("memo_data=" + memo)
//
//            if (PRSTS_CFY != "A") {
//                topViewer?.Script("DISABLE_INPUT_ALL")
//            }
        }
    }

    private fun startWebSocket() {
        if (readOnly) {
            return
        }

        val fullUrl = "ws://$wsUrl"

        try {
            val client = OkHttpClient()
            val request = Request.Builder().url(fullUrl).build()
            val listener = AndornotWebSocketListener(
                eventHandler = this,
                coroutineScope = CoroutineScope(Dispatchers.IO),
                createWebSocket = { startWebSocket() },
                tstUnqKyVal = roomId,
                syncMode = { syncMode(it) }
            )
            webSocket = client.newWebSocket(request, listener)
        } catch (_: Exception) {
        }
    }
}