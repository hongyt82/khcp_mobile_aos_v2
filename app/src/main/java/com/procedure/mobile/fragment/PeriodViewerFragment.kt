package com.procedure.mobile.fragment

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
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
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import android.widget.ToggleButton
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.firebase.database.tubesock.WebSocketException
import com.google.firebase.database.tubesock.WebSocketMessage
import com.google.zxing.integration.android.IntentIntegrator
import com.google.zxing.integration.android.IntentResult
import com.procedure.mobile.PickerMode
import com.procedure.mobile.R
import com.procedure.mobile.activity.webview.WebViewActivity
import com.procedure.mobile.adapter.ChatMessage
import com.procedure.mobile.adapter.HistoryAdapter
import com.procedure.mobile.adapter.MessageType
import com.procedure.mobile.adapter.UserAdapter
import com.procedure.mobile.data.OutcomeHistoryItem
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.data.parseJsonOutcomeHistoryList
import com.procedure.mobile.dialog.MessageBottomSheet
import com.procedure.mobile.data.SocketUser
import com.procedure.mobile.interface_class.MasterButtonListener
import com.procedure.mobile.interface_class.MessageCommunicator
import com.procedure.mobile.interface_class.WebSocketEventHandler
import com.procedure.mobile.isPhone
import com.procedure.mobile.network.AndornotWebSocketListener
import com.procedure.mobile.network.baseUrl
import com.procedure.mobile.network.baseUrlLogIn
import com.procedure.mobile.network.createRetrofitService
import com.procedure.mobile.network.createRetrofitUploadService
import com.procedure.mobile.onRequestPermissionsResultCustom
import com.procedure.mobile.paramDefault
import com.procedure.mobile.paramDefaultWithNoComment
import com.procedure.mobile.paramFont
import com.procedure.mobile.saveComplete
import com.procedure.mobile.saveFailed
import com.procedure.mobile.showMessageDialog
import com.procedure.mobile.showTimePickerDialog
import com.procedure.mobile.updateMemoDataUrl
import com.procedure.mobile.updateMemoDataUrlReverse
import com.procedure.mobile.wsUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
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

class PeriodViewerFragment : Fragment(), WebSocketEventHandler, MessageCommunicator,
    MasterButtonListener, HistoryAdapter.OnItemClickListener {
    var TST_UNQ_KY_VAL: Int = 0
    var roomId: String = ""
    private var recentFormId: String = ""
    private lateinit var title: String
    private var originFileSize: Int = 0
    private var FRM_UNQ_KY_VAL: Int = 0
    lateinit var PRSTS_CFY: String
    lateinit var PRCDOC_NO: String
    lateinit var DOC_TYP: String
    lateinit var DOC_PART_NO: String
    lateinit var CHKPR_ID: String // 점검자ID
    lateinit var CNMR_ID: String // 확인자ID
    lateinit var ATWT_ID: String // 입회자ID

    private var isFirst: Boolean = false
    var readOnly: Boolean = false

    private var userCount = 0

    private var userList = mutableListOf<SocketUser>()

    private lateinit var topLayout: LinearLayout
    private lateinit var txtPageNo: EditText
    private lateinit var btnQrScan: ImageButton
    private lateinit var btnReturnPosition: ImageButton

    private var parent_layout: ViewGroup? = null

    private var procedureFileList: MutableList<String> = mutableListOf()

    private var activityStartTime: Long = 0

    private var atctCfy: String = ""

    var didChange = false

    private val activityResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data

            val intentResult: IntentResult? =
                IntentIntegrator.parseActivityResult(result.resultCode, data)
            if (intentResult != null) {
                try {
                    if (intentResult.contents != null) {
                        var qrData = intentResult.contents

                        val commaIndex =
                            qrData.mapIndexedNotNull { index, c -> if (c == ',') index else null }

                        if (commaIndex.isNotEmpty()) {
                            val docNo = qrData.substring(0, qrData.indexOf(","))

                            if (docNo == "주기-3691D") {
                                // 주기-3691D,윤활유 저장 탱크 서쪽,A-6.5,Y-01,N/A
                                val positionName =
                                    qrData.substring(commaIndex[0] + 1, commaIndex[1])
                                val typeNo = qrData.substring(commaIndex[1] + 1, commaIndex[2])
                                var no1 = qrData.substring(commaIndex[2] + 1, commaIndex[3])
                                var no2 =
                                    if (commaIndex.size == 4) qrData.substring(commaIndex[3] + 1) else ""

                                if (no1 == "N/A")
                                    no1 = "NA"

                                if (no2 == "N/A")
                                    no2 = "NA"

                                var formTag = "$typeNo,$no1,$no2"
                                if (formTag.endsWith(","))
                                    formTag = formTag.substring(0, formTag.length - 1)

                                val formId = getFormIdByDataWithTag(positionName, formTag)

                                if (formId != null) {
                                    sendToViewer("setHighlight", formId)
                                   // setFocusMode(topViewer!!, "${formId}_rdo_DB_1")

                                    lifecycleScope.launch {
                                        delay(5000)
                                        sendToViewer("removeHighlight", formId)
                                    }
                                }
                            } else if (docNo == "화학지침-7581-01") {
                                qrData = qrData.substring(qrData.indexOf(",") + 1)
                                val formId = getFormIdByData(qrData)

                                if (formId != null) {
                                    sendToViewer("setHighlight", formId)
//                                    setFocusMode(topViewer!!, "${formId}_rdo_DB_1")
//                                    setFocusMode(topViewer!!, "${formId}_rdo_DB_2")
//                                    setFocusMode(topViewer!!, "${formId}_rdo_DB_3")
//                                    setFocusMode(topViewer!!, "${formId}_rdo_DB_4")
//                                    setFocusMode(topViewer!!, "${formId}_rdo_DB_5")

                                    lifecycleScope.launch {
                                        delay(5000)
                                        sendToViewer("removeHighlight", formId)
                                    }
                                }
                            } else {
                                Toast.makeText(
                                    requireActivity(),
                                    "등록되지 않은 QR 코드 체계 입니다.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    } else {
                        Toast.makeText(requireActivity(), "인식된 QR 코드가 없습니다.", Toast.LENGTH_SHORT)
                            .show()
                    }
                } catch (e: Exception) {
                    showMessageDialog(
                        requireContext(),
                        "QR 코드 인식 오류",
                        "시스템 관리자에게 QR 코드 인식 오류를 문의하세요. 코드C : ${intentResult.contents}"
                    )
                }
            } else {
                Toast.makeText(requireActivity(), "QR 코드 인식을 실패했습니다.", Toast.LENGTH_SHORT).show()
            }

        }

    private var strReturnFormId: String = ""

    private var webSocket: WebSocket? = null

    private val viewModel: MessageViewModel by activityViewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var userRecyclerView: RecyclerView

    private lateinit var historyAdapter: HistoryAdapter
    private lateinit var userAdapter: UserAdapter

    private var items = listOf<OutcomeHistoryItem>()

    private lateinit var badgeUser: TextView
    private lateinit var badgeChat: TextView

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

                    if (UserInfo.USER_ID == CHKPR_ID) {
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

    private fun startWebSocket() {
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

    private var followPage: MaterialCheckBox? = null

    fun addMessage(message: ChatMessage) {
        requireActivity().runOnUiThread {
            viewModel.addMessage(roomId, message, didShowChatSheet)
        }
    }

    override fun onOriginViewHandler(isLeft: Boolean) {
        super.onOriginViewHandler(isLeft)



        val intent = Intent(requireContext(), WebViewActivity::class.java)
        intent.putExtra("TITLE", "절차서/도면")
        intent.putExtra(
            "URL",
            "${baseUrlLogIn}DocViewer_MPPS.do?DOC_UNQ_ID=${PRCDOC_NO}&DOC_TYP=${DOC_TYP}&DOC_PART_CD=${DOC_PART_NO}"
        )
        startActivity(intent)
    }

    override fun onDissatisfactionHandler(isLeft: Boolean) {
        super.onDissatisfactionHandler(isLeft)

        val currentPage = 1//topViewer?.GetInformation("CURRENT_PAGE")?.toIntOrNull() ?: 1

        val builder = AlertDialog.Builder(context)
        builder.setTitle("불만족")
        builder.setMessage("불만족 처리 방법을 선택하세요.")

        builder.setPositiveButton("불만족 일시정지") { dialog, _ ->
            dialog.dismiss()

            lifecycleScope.launch {
                val apiService = createRetrofitService()

                try {
                    var xmlData = apiService.setCfy(
                        TST_UNQ_KY_VAL,
                        "S",
                        currentPage.toString()
                    )

                    showMessageDialog(
                        requireContext(),
                        "불만족 처리",
                        "불만족 일시정지 처리 하였습니다."
                    )
                } catch (e: Exception) {
                    Log.e("DAON file exp", e.toString())

                    Toast.makeText(requireContext(), "오류 발생 !!!", Toast.LENGTH_LONG)
                        .show()
                }
            }
        }

        builder.setNeutralButton("취소") { dialog, _ ->
            dialog.dismiss()
        }

        builder.setNegativeButton("불만족 종료") { dialog, _ ->
            dialog.dismiss()

            lifecycleScope.launch {
                val apiService = createRetrofitService()

                try {
                    var xmlData = apiService.setCfy(
                        TST_UNQ_KY_VAL,
                        "X",
                        currentPage.toString()
                    )

                    showMessageDialog(
                        requireContext(),
                        "불만족 처리",
                        "불만족 종료 처리 하였습니다."
                    )
                } catch (e: Exception) {
                    Log.e("DAON file.exp", e.toString())

                    Toast.makeText(requireContext(), "오류 발생 !!!", Toast.LENGTH_LONG)
                        .show()
                }
            }
        }

        val alertDialog = builder.create()
        alertDialog.show()
    }

    override fun onSaveClickHandler(isLeft: Boolean) {

        //(activity as? MasterActivity)?.showLoading()

        val now = SimpleDateFormat("yyyyMMddHHmmss_SSS").format(Date())

        val externalStorageVolumes =
            ContextCompat.getExternalFilesDirs(requireContext(), null)
        val primaryExternalStorage = externalStorageVolumes[0]

        val paramSep = ";OZ;" //구분자

//        for (i in 0 until topViewer!!.GetInformation("REPORT_COUNT").toInt()) {
//            val toSvrMemo = updateMemoDataUrlReverse(topViewer!!.GetInformation("MEMO_DATA_AT=$i"))
//            topViewer?.Script("memo_data_at=$i=${toSvrMemo}")
//        }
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

        // 업로드
        val service = createRetrofitUploadService()

        val file = File("${primaryExternalStorage}/${now}.ozd")
        val requestFile = file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

        val tstUnqKyValRequestBody =
            TST_UNQ_KY_VAL.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val divRequestBody = "UPDATE".toRequestBody("text/plain".toMediaTypeOrNull())
        val classRequestBody = "FRM".toRequestBody("text/plain".toMediaTypeOrNull())
        val unqIdRequestBody = "".toRequestBody("text/plain".toMediaTypeOrNull())
        val regPrIdRequestBody =
            UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())
        val regPrNmRequestBody =
            UserInfo.USER_NAME!!.toRequestBody("text/plain".toMediaTypeOrNull())
        val userIdRequestBody =
            UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())

        lifecycleScope.launch {
            try {
                // 서비스 호출
                val response = service.uploadFile(
                    tstUnqKyValRequestBody,
                    divRequestBody,
                    classRequestBody,
                    regPrIdRequestBody,
                    regPrNmRequestBody,
                    unqIdRequestBody,
                    "".toRequestBody("text/plain".toMediaTypeOrNull()),
                    "".toRequestBody("text/plain".toMediaTypeOrNull()),
                    userIdRequestBody,
                    body
                )

                val responseString = response.string()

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
            } finally {
                //(activity as? MasterActivity)?.hideLoading()
            }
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

                    if (!readOnly && msgType == "chat") {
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
                    } else if (!readOnly && msgType == "request") {
                        if (UserInfo.USER_ID == CHKPR_ID) {
                            try {
//                                val msgData = json.getJSONObject("value")
//
//                                val ip = msgData.getString("ip")
//                                val port = msgData.getString("port")
//
//                                val jsonReport =
//                                    topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT")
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
//
//                                var memo = topViewer?.GetInformation("MEMO_DATA") ?: ""
//                                memo = updateMemoDataUrlReverse(memo)
//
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

                        if (followPage?.isChecked == true && event == "movePage") {
//                            val page = msgData.getString("page")
//                            topViewer?.Script("movepage=${page}")
                        } else if (event == "setForm") {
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
                        } else if (event == "commentDraw") {
//                            var memo = msgData.getString("memo")
//                            memo = updateMemoDataUrl(memo)
//
//                            val page = topViewer?.GetInformation("CURRENT_PAGE")?.toIntOrNull() ?: 1
//                            topViewer?.Script("memo_data=${memo}")
//                            topViewer?.Script("movepage=${page}")
                        } else if (event == "hierarchy") {
//                            val formId = msgData.getString("formId")
//                            val value = msgData.getString("value")
//
//                            val childFormIds = getChildFormIdByParentId(formId)
//
//                            Log.e(
//                                "DAON hierarchy",
//                                "childFormIds : ${childFormIds.size}, $childFormIds"
//                            )
//                            childFormIds.forEach {
//                                Log.e("DAON hierarchy", "child form id : $it")
//                                setFormCallShim(topViewer!!, it, value)
//                                didChange = true
//                            }
                        }
                    } else if (msgType == "clientList") {
                        val users = json.getJSONArray("users")

                        userList.clear()

                        for (i in 0 until users.length()) {
                            val user = users.getJSONObject(i)

                            val userId = user.getString("USER_ID")
                            val ty = when (userId) {
                                CHKPR_ID -> {
                                    "점검 수행자"
                                }

                                CNMR_ID -> {
                                    "확인자"
                                }

                                ATWT_ID -> {
                                    "입회자"
                                }

                                else -> {
                                    ""
                                }
                            }

                            if (userList.find { it.USER_ID == userId } == null) {
                                userList.add(
                                    SocketUser(
                                        userId,
                                        user.getString("USER_NAME"),
                                        user.getString("DEPT_NM"),
                                        ty
                                    )
                                )
                            }
                        }

                        Log.e("DAON ws", "userList.size, ${userList.size}")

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

    fun sendToViewer(arg1: String = "", arg2: String = "", arg3: String = "", arg4: String = "") {
        //topViewer?.Document()?.TriggerExternalEvent(arg1, arg2, arg3, arg4)
    }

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

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)

        Log.e("DAON", "onConfigurationChanged")

        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            Toast.makeText(requireContext(), "가로 모드", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(requireContext(), "세로 모드", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.e("DAON #.#lifecycle", "onCreate")
    }

    override fun onDetach() {
        super.onDetach()
        Log.e("DAON #.#lifecycle", "onDetach")

        //topViewer?.dispose()
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        Log.e("DAON #.#lifecycle", "onAttach")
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

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        isFirst = arguments?.getBoolean("isFirst") ?: false
        readOnly = arguments?.getBoolean("readOnly") ?: false

        TST_UNQ_KY_VAL = arguments?.getInt("TST_UNQ_KY_VAL") ?: -1
        roomId = "DOC$TST_UNQ_KY_VAL"

        atctCfy = arguments?.getString("atctCtfy") ?: ""
        title = arguments?.getString("title") ?: ""
        procedureFileList = arguments?.getStringArrayList("procedureFileList")?.toMutableList()
            ?: mutableListOf()

        originFileSize = arguments?.getInt("originFileSize") ?: 0
        FRM_UNQ_KY_VAL = arguments?.getInt("FRM_UNQ_KY_VAL") ?: 0
        PRSTS_CFY = arguments?.getString("PRSTS_CFY") ?: ""

        PRCDOC_NO = arguments?.getString("PRCDOC_NO") ?: ""
        DOC_TYP = arguments?.getString("DOC_TYP") ?: ""
        DOC_PART_NO = arguments?.getString("DOC_PART_NO") ?: ""

        CHKPR_ID = arguments?.getString("CHKPR_ID") ?: ""
        CNMR_ID = arguments?.getString("CNMR_ID") ?: ""
        ATWT_ID = arguments?.getString("ATWT_ID") ?: ""

       // (activity as? MasterActivity)?.setMasterButtonListener(this)

        return inflater.inflate(
            if (isPhone) R.layout.fragment_viewer_period_phone else R.layout.fragment_viewer_period,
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

        if (PRSTS_CFY == "C" || readOnly) {
            btnFabChat.visibility = View.GONE
            btnUser.visibility = View.GONE
            btnSync.visibility = View.GONE

            badgeUser.visibility = View.GONE
            badgeChat.visibility = View.GONE

            followPage?.visibility = View.GONE
            btnFollowPage.visibility = View.GONE

            val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
            progressBar.visibility = View.GONE

            val btnTodayCheck = view.findViewById<ImageButton>(R.id.btnTodayCheck)
            val btn3691O7DayCheck = view.findViewById<ImageButton>(R.id.btn3691O7DayCheck)
            val btn3691OOverallCheck = view.findViewById<ImageButton>(R.id.btn3691OOverallCheck)

            btnTodayCheck?.visibility = View.GONE
            btn3691O7DayCheck?.visibility = View.GONE
            btn3691OOverallCheck?.visibility = View.GONE
        } else {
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
                    Log.e("DAON ws", message)
                } catch (e: Exception) {
                    Log.e("DAON ws", "error: ${e.message}")
                }

            }


            if (UserInfo.USER_ID == CHKPR_ID) {
                followPage?.visibility = View.GONE
                btnFollowPage.visibility = View.GONE
            }

            btnFollowPage.setOnClickListener {
                followPage?.isChecked = !(followPage?.isChecked ?: false)
            }

            startWebSocket()
        }

        btnQrScan = view.findViewById(R.id.btnQrScan)

        if (atctCfy == "SHOWER" || PRCDOC_NO == "주기-3691D" || PRCDOC_NO == "화학지침-7581-01") {
            btnQrScan.visibility = View.VISIBLE
        } else {
            btnQrScan.visibility = View.GONE
        }

        showDocument()

        activityStartTime = SystemClock.elapsedRealtime()

        txtPageNo = view.findViewById(R.id.txtPageNo)
        topLayout = view.findViewById(R.id.ozLayout)
        btnReturnPosition = view.findViewById(R.id.btnReturnPosition)

        recyclerView = view.findViewById(R.id.historyRecyclerView)
        recyclerView.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        btnReturnPosition.setOnClickListener {
            if (strReturnFormId != "") {
                //topViewer?.Script("movepage=${strReturnFormId}")
            }

            btnReturnPosition.visibility = View.GONE
        }

//        val thumbnailBtn = view.findViewById<View>(R.id.thumbnailBtn) as ImageView
//        thumbnailBtn.setOnClickListener {
//            topViewer!!.Script("showthumbnail")
//        }
//        val btnHomePage = view.findViewById<View>(R.id.btnHomePage) as ImageView
//        btnHomePage.setOnClickListener {
//            topViewer?.Script("home")
//        }
//        val btnLastPage = view.findViewById<View>(R.id.btnLastPage) as ImageView
//        btnLastPage.setOnClickListener {
//            topViewer?.Script("end")
//        }
//        val btnPrevPage = view.findViewById<View>(R.id.btnPrevPage) as ImageView
//        btnPrevPage.setOnClickListener {
//            topViewer?.Script("prev")
//        }
//        val btnNextPage = view.findViewById<View>(R.id.btnNextPage) as ImageView
//        btnNextPage.setOnClickListener {
//            topViewer?.Script("next")
//        }
//        txtPageNo.setOnEditorActionListener { v, actionId, event ->
//            topViewer?.Script("movepage=${v.text}")
//
//            val imm =
//                requireActivity().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
//            imm.hideSoftInputFromWindow(v.windowToken, 0)
//
//            v.clearFocus()
//            true
//        }
//
//        val toggleMode = view.findViewById<View>(R.id.toggleMode) as ToggleButton
//        toggleMode.setOnCheckedChangeListener { buttonView, isChecked ->
//            if (isChecked) {
//                topViewer?.Script("mode_comment_all")
//            } else {
//                topViewer?.Script("mode_input_all")
//            }
//        }

        btnQrScan.setOnClickListener {
             val intentIntegrator = IntentIntegrator(requireActivity())

            intentIntegrator.setPrompt("QR코드 자동 인식 10초간 대기중")
            intentIntegrator.setOrientationLocked(false)
            intentIntegrator.setBeepEnabled(true)
            intentIntegrator.setTimeout(10000)
            activityResult.launch(intentIntegrator.createScanIntent())
        }

        if (PRSTS_CFY != "C" && PRCDOC_NO == "주기-3691O") {
            val btnTodayCheck = view.findViewById<ImageButton>(R.id.btnTodayCheck)
            val btn3691O7DayCheck = view.findViewById<ImageButton>(R.id.btn3691O7DayCheck)
            val btn3691OOverallCheck = view.findViewById<ImageButton>(R.id.btn3691OOverallCheck)

            btnTodayCheck.visibility = View.VISIBLE
            btn3691O7DayCheck.visibility = View.VISIBLE
            btn3691OOverallCheck.visibility = View.VISIBLE

            btnTodayCheck.setOnClickListener {
//                val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: ""
//
//                val dialogFragment = Check3691OFragment(json)
//                dialogFragment.show(parentFragmentManager, "CustomDialogFragment")
//
//                parentFragmentManager.setFragmentResultListener(
//                    "3691OKey",
//                    this
//                ) { key, bundle ->
//                    val classification = bundle.getString("classification")
//                    val subcategory = bundle.getString("subcategory")
//                    val itemName = bundle.getString("item_name")
//                    val formId = bundle.getString("form_id")
//                    val value = bundle.getString("value")
//                    val page = bundle.getString("page")
//
//                    if (page != null) {
//                        topViewer?.Script("movepage=${page}")
//                    }
//
//                    if (formId != null && value != null) {
//                        setFormCallShim(topViewer!!, formId, value)
//
//                        didChange = true
//                    }
//                }
            }

            btn3691O7DayCheck.setOnClickListener {
//                val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: ""
//
//                val dialogFragment = Check3691O7DayFragment(json)
//                dialogFragment.show(parentFragmentManager, "Check3691O7DayFragment")
//
//                parentFragmentManager.setFragmentResultListener(
//                    "3691O7DayKey",
//                    this
//                ) { key, bundle ->
//                    val classification = bundle.getString("classification")
//                    val subcategory = bundle.getString("subcategory")
//                    val itemName = bundle.getString("item_name")
//                    val formId = bundle.getString("form_id")
//                    val value = bundle.getString("value")
//                    val page = bundle.getString("page")
//
//                    // page이동
//                    if (page != null) {
//                        topViewer?.Script("movepage=${page}")
//                    }
//
//
//                    if (formId != null && value != null) {
//                        setFormCallShim(topViewer!!, formId, value)
//
//                        didChange = true
//                    }
//                }
            }

//            btn3691OOverallCheck.setOnClickListener {
//                val items = mutableListOf<MutableList<Element>>()
//
//                (activity as? MasterActivity)?.showLoading()
//
//                for (i in 0..30) {
//                    items.add(get3691OOverallItems(i))
//                }
//
//                try {
//                    val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: "[]"
//
//                    val jsonArray = JSONArray(json)
//
//                    for (i in 0 until jsonArray.length()) {
//                        val jsonObject = jsonArray.getJSONObject(i)
//                        val inputObject = jsonObject.getJSONObject("Input")
//
//                        items.forEachIndexed { index, element ->
//                            element.forEach { e ->
//                                if (inputObject.has(e.formId)) {
//                                    e.value = inputObject.getString(e.formId)
//                                }
//                            }
//                        }
//                    }
//                } catch (e: Exception) {
//                    Log.e("DAON ", "get3691OOverallItems error: ${e.message}")
//                }
//
//                val dialogFragment = Check3691OOverallFragment()
//
//                try {
//                    val bundle = Bundle()
//                    bundle.putSerializable("items", items as ArrayList<MutableList<Element>>)
//                    dialogFragment.arguments = bundle
//
//                    dialogFragment.show(parentFragmentManager, "Check3691OOverall")
//                } catch (e: Exception) {
//                    Log.e("DAON ", "Check3691OOverall error: ${e.message}")
//                    Toast.makeText(
//                        requireContext(),
//                        "데이터 직렬화를 실패하여 일일점검 화면을 호출할 수 없습니다.",
//                        Toast.LENGTH_SHORT
//                    ).show()
//                }
//
//                (activity as? MasterActivity)?.hideLoading()
//
//                parentFragmentManager.setFragmentResultListener(
//                    "3691OOverallKey",
//                    this
//                ) { key, bundle ->
//                    val formId = bundle.getString("form_id")
//                    val value = bundle.getString("value")
//
//                    if (formId != null && value != null) {
//                      setFormCallShim(topViewer!!, formId, value)
//
//                        didChange = true
//                    }
//                }
//            }
        }
    }

//    fun get3691OOverallItems(index: Int): MutableList<Element> {
//        // A080800_001_tbx_4 ~ A080800_001_tbx_10은 헤더
//        // A130300001_tbx_DB_4 ~ A080800_001_lab_63은 값
//        val items = mutableListOf<Element>()
//
//        for (i in 0..10) {
//            var title = "";
//
//            when (i) {
//                0 -> title = "PAB"
//                1 -> title = "SAB"
//                2 -> title = "FHB"
//                3 -> title = "RWB"
//                4 -> title = "ACB"
//                5 -> title = "T/B"
//                6 -> title = "EDG"
//                7 -> title = "ESW"
//                8 -> title = "CCW HX"
//                9 -> title = "COLD MACH. SHOP"
//                10 -> title = "FIRE & WATER"
//            }
//
//            val formId = "A130300001_tbx_DB_${index + 4 + (i * 31)}"
//
//            items.add(
//                Element(
//                    title,
//                    formId,
//                    ""
////                    getFormDataById(formId) ?: ""
//                )
//            )
//        }
//
//        return items
//    }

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

    fun getFormDataById(formId: String?): String? {
        if (formId == null)
            return null

//        val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: return null
//
//        Log.d("DAON json", json ?: "null")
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

    private fun getFormIdByData(data: String?): String? {
        if (data == null)
            return null

//        val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: return null
//
//        val jsonArray = JSONArray(json)
//
//        for (i in 0 until jsonArray.length()) {
//            val jsonObject = jsonArray.getJSONObject(i)
//            val inputObject = jsonObject.getJSONObject("Input")
//
//            for (key in inputObject.keys()) {
//                val findData =
//                    inputObject.getString(key).replace("\n", " ").replace("\\s+".toRegex(), " ")
//                        .trim()
//
//                if (findData == data) {
//                    return key
//                }
//            }
//        }
        return null
    }

    private fun getFormIdByDataWithTag(data: String?, tag: String?): String? {
        if (data == null)
            return null

//        val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: return null
//
//        val jsonArray = JSONArray(json)
//
//        for (i in 0 until jsonArray.length()) {
//            val jsonObject = jsonArray.getJSONObject(i)
//            val inputObject = jsonObject.getJSONObject("Input")
//
//            for (key in inputObject.keys()) {
//                val findData =
//                    inputObject.getString(key).replace("\n", " ").replace("\\s+".toRegex(), " ")
//                        .trim()
//
//                if (findData == data && tag == getTagCallShim(topViewer!!, key)) {
//                    return key
//                }
//            }
//        }
        return null
    }

    private fun getChildFormIdByParentId(parentFormId: String): List<String> {
//        val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: ""
//
//        val jsonArray = JSONArray(json)
        val childFormId = mutableListOf<String>()
//
//        for (i in 0 until jsonArray.length()) {
//            val jsonObject = jsonArray.getJSONObject(i)
//            val inputObject = jsonObject.getJSONObject("Input")
//
//            for (key in inputObject.keys()) {
//                if (key.startsWith(parentFormId) && key.endsWith("_blank")) {
//                    childFormId.add(key)
//                }
//            }
//        }

        return childFormId
    }

    private fun setTodayOnce() {
//        val json = topViewer?.GetInformation("INPUT_JSON_ALL_GROUP_BY_REPORT") ?: return
//
//        val jsonArray = JSONArray(json)
//
//        for (i in 0 until jsonArray.length()) {
//            val jsonObject = jsonArray.getJSONObject(i)
//            val inputObject = jsonObject.getJSONObject("Input")
//
//            for (key in inputObject.keys()) {
//                val findTag = getTagCallShim(topViewer!!, key)
//
//                if (findTag.startsWith("ONCE_")) {
//                    when (findTag) {
//                        "ONCE_yyyy-MM-dd" -> {
//                            //오늘 날짜
//                            val today = SimpleDateFormat("yyyy-MM-dd").format(Date())
//                            setFormCallShim(topViewer!!, key, today)
//                        }
//
//                        "ONCE_yyyy.MM.dd" -> {
//                            //오늘 날짜
//                            val today = SimpleDateFormat("yyyy.MM.dd").format(Date())
//                            setFormCallShim(topViewer!!, key, today)
//                        }
//
//                        "ONCE_yyyy년MM월dd일" -> {
//                            //오늘 날짜
//                            val today = SimpleDateFormat("yyyy년MM월dd일").format(Date())
//                            setFormCallShim(topViewer!!, key, today)
//                        }
//
//                        "ONCE_yyyy-MM" -> {
//                            //오늘 날짜
//                            val today = SimpleDateFormat("yyyy-MM").format(Date())
//                            setFormCallShim(topViewer!!, key, today)
//                        }
//                    }
//
//                    didChange = true
//                }
//            }
//        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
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
//                   var memo = topViewer?.GetInformation("MEMO_DATA") ?: ""
//                    memo = updateMemoDataUrlReverse(memo)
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
//                val currentPage =
//                    topViewer?.GetInformation("CURRENT_PAGE")?.toIntOrNull() ?: 1
//
//                txtPageNo.setText(currentPage.toString())
//
//                try {
//                    if (UserInfo.USER_ID == CHKPR_ID) {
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
//                    Log.e("DAON ws", e.toString())
//                }
//            }
//
//            override fun OZReportChangeCommand(s: String) {
//               println("===========OZReportChangeCommand $s")
//            }
//
//            override fun OZErrorCommand(
//                code: String,
//                message: String,
//                detailmessage: String,
//                reportname: String
//            ) {
//                Log.e(
//                    "DAON command : OZError",
//                    "$code $message $detailmessage $reportname"
//                )
//            }
//
//            override fun OZUserEvent(s: String, s1: String, s2: String, docIndex: String): String {
//                if (s == "searchDoc") {
//                    val intent = Intent(requireContext(), WebViewActivity::class.java)
//                    intent.putExtra("TITLE", "절차서/도면")
//                    intent.putExtra(
//                        "URL",
//                        "${baseUrl}Form_Draw.do?FRM_UNQ_KY_VAL=${FRM_UNQ_KY_VAL}&FRM_ID=${s1}"
//                    )
//                    startActivity(intent)
//                } else if (s == "returnBtn") {
//                    btnReturnPosition.visibility = View.VISIBLE
//                    strReturnFormId = topViewer?.GetInformation("CURRENT_PAGE") ?: "";
//                } else if (s == "hierarchy") {
//                    val childFormIds = getChildFormIdByParentId(s1)
//
//                    childFormIds.forEach {
//                        setFormCallShim(topViewer!!, it, s2)
//                        didChange = true
//                    }
//
//                    try {
//                        webSocket?.send(
//                            """
//                            {
//                                "roomId": "$roomId",
//                                "type": "broadcast",
//                                "value": {
//                                    "event": "hierarchy",
//                                    "formId": "$s1",
//                                    "value": "$s2"
//                                }
//                            }
//                        """.trimIndent()
//                        )
//                    } catch (e: Exception) {
//                        Log.e("DAON ws", e.toString())
//                    }
//                } else if (s == "movePage") {
//                    topViewer?.Script("movepage=1")
//                    topViewer?.Script("movepage=${s1}")
//                } else if (s == "setValue") {
//                    Log.d("DAON-setValue", "s1: $s1, s2: $s2")
//                    txtToDb(s1, s2, UserInfo.USER_ID!!, UserInfo.USER_NAME!!)
//                } else if (s == "HHPicker") {
//                    val pickerMode = PickerMode.HOUR_ONLY
//                    val is24ShowView = true
//
//                    showTimePickerDialog(
//                        requireContext(),
//                        pickerMode,
//                        is24ShowView
//                    ) { hour, minute ->
//                        setTime(hour, minute, pickerMode, is24ShowView, s1)
//                    }
//                } else if (s == "hhPicker") {
//                    val pickerMode = PickerMode.HOUR_ONLY
//                    val is24ShowView = false
//
//                    showTimePickerDialog(
//                        requireContext(),
//                        pickerMode,
//                        is24ShowView
//                    ) { hour, minute ->
//                        setTime(hour, minute, pickerMode, is24ShowView, s1)
//                    }
//                } else if (s == "mmPicker") {
//                    val pickerMode = PickerMode.MINUTE_ONLY
//                    val is24ShowView = false
//
//                    showTimePickerDialog(
//                        requireContext(),
//                        pickerMode,
//                        is24ShowView
//                    ) { hour, minute ->
//                        setTime(hour, minute, pickerMode, is24ShowView, s1)
//                    }
//                } else if (s == "HHmmPicker") {
//                    val pickerMode = PickerMode.TIME_MINUTE
//                    val is24ShowView = true
//
//                    showTimePickerDialog(
//                        requireContext(),
//                        pickerMode,
//                        is24ShowView
//                    ) { hour, minute ->
//                        setTime(hour, minute, pickerMode, is24ShowView, s1)
//                    }
//                } else if (s == "hhmmPicker") {
//                    val pickerMode = PickerMode.TIME_MINUTE
//                    val is24ShowView = false
//
//                    showTimePickerDialog(
//                        requireContext(),
//                        pickerMode,
//                        is24ShowView
//                    ) { hour, minute ->
//                        setTime(hour, minute, pickerMode, is24ShowView, s1)
//                    }
//                } else if (s == "resultSave") {
//                    txtToDb(s1, s2, UserInfo.USER_ID!!, UserInfo.USER_NAME!!)
//                }
//
//
//                return super.OZUserEvent(s, s1, s2, docIndex)
//            }
//
//            override fun OZEFormInputEventCommand(s: String, s1: String, s2: String, s3: String) {
//                super.OZEFormInputEventCommand(s, s1, s2, s3);
//
//                if (s2 == "OnValueChanged" || s2 == "OnClick") {
//                    didChange = true
//                }
//
//                if (s2 == "OnValueChanged" || s2 == "OnKillFocus") {
//                    Log.e("DAON ws", "${TST_UNQ_KY_VAL}, ${s1}, ${s2}")
//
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
//                    Log.d("DAON ws-sign", message)
//
//                    try {
//                        webSocket?.send(message)
//                        Log.d("DAON ws", message)
//                    } catch (e: Exception) {
//                        showMessageDialog(requireContext(), "동기화 오류", e.message ?: "알려지지 않은 문제")
//                        Log.e("DAON ws", "error: ${e.message}")
//                    }
//                }
//
//                if (s2 == "OnClick") {
//                    val formId = s1.replace("_num", "_blank")
//                    val value = getFormDataById(formId)
//
//                    val message = """
//                            {
//                                "roomId": "$roomId",
//                                "type": "broadcast",
//                                "value": {
//                                    "event": "setForm",
//                                    "formId": "$formId",
//                                    "value": "$value"
//                                }
//                            }
//                        """.trimIndent()
//
//                    try {
//                        webSocket?.send(message)
//                    } catch (e: Exception) {
//                        Log.e("DAON ws", e.toString())
//                    }
//                    return;
//                }
//
//                if (atctCfy == "SHOWER" && s2 == "OnValueChanged") {
//                    if (s1.contains("_rdo_")) {
//                        var value = getFormDataById(s1)
//
//                        Log.d(
//                            "DAON contains(_rdo)",
//                            "${TST_UNQ_KY_VAL}, ${s1}, ${value}"
//                        )
//
//                        if (value == "0" || value == "1") {
//                            Log.d(
//                                "DAON rdoToDb",
//                                "${roomId}, ${s1}, ${value}"
//                            )
//                            rdoToDb(s1, value, UserInfo.USER_ID!!, UserInfo.USER_NAME!!)
//                        }
//
//                    }
//                }
//
//                if (atctCfy != "SHOWER" && s2 == "OnValueChanged") {
//                    if (!s1.contains("sgn_DB") && s1.contains("_DB")) {
//                        var value = getFormDataById(s1)
//
//                        Log.d(
//                            "DAON txtToDB s1 : ",
//                            "${TST_UNQ_KY_VAL}, ${s1}, ${value}, ${s2}, ${s3}"
//                        )
//
//                        txtToDb(s1, value, UserInfo.USER_ID!!, UserInfo.USER_NAME!!)
//                    }
//                }
//
//                if (s1.contains("_rdo_") && s1.contains("_DB") && s2 == "OnValueChanged" && s3 == "true") {
//                    val value = getFormDataById(s1)
//
//                    Log.d(
//                        "DAON : 정주기 라디오",
//                        "${TST_UNQ_KY_VAL}, ${s1}, ${value}"
//                    )
//
//                    if (value == "0" || value == "1") {
//                        Log.d(
//                            "DAON : 정주기 라디오 저장",
//                            "${roomId}, ${s1}, ${value}"
//                        )
//                        rdoToDb(s1, value, UserInfo.USER_ID!!, UserInfo.USER_NAME!!)
//                    }
//                }
//
//                if (s1.contains("_DB")) {
//                    if (s2 == "OnKillFocus") {
//                        recyclerView.visibility = View.GONE
//                    }
//
//                    if (s2 == "OnFocus") {
//                        recentFormId = s1
//
//                        showHistory(s1)
//                    }
//                }
//            }
//        } // 오즈 리포트에서 UserActionCommand와 같은 Command 발생시 처리할 내용을 overriding 하시면 됩니다.

        val externalStorageVolumes = ContextCompat.getExternalFilesDirs(requireContext(), null)
        val primaryExternalStorage = externalStorageVolumes[0]

        var params = ""

        if (UserInfo.USER_ID == CHKPR_ID || UserInfo.USER_ID == CNMR_ID || UserInfo.USER_ID == ATWT_ID) {
            params += paramDefault
        } else {
            params += paramDefaultWithNoComment
        }

        params = paramDefault
        params += paramFont

        if (procedureFileList.size > 1) {
            params += "viewer.childcount=${originFileSize - 1}\n"
        }

        params += "connection.reportname=$primaryExternalStorage/${procedureFileList[0]}\n";  //all_related_textbox.ozr
        params += "connection.openfile=$primaryExternalStorage/${procedureFileList[0]}\n" //all_related_textbox.ozr
        params += "viewer.external_functions_path=$primaryExternalStorage/gfn.js\n" //gfn.js
        //params += "viewer.externaleventshim=" + getCallshimStr() + "\n"
        params += "information.debug=true\n"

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

//        topViewer = OZReportAPI.createViewer(parent_layout, listener, params, "\n")
//
//        for (i in 0 until topViewer!!.GetInformation("REPORT_COUNT").toInt()) {
//            var memo = topViewer?.GetInformation("MEMO_DATA_AT=$i") ?: "";
//            memo = updateMemoDataUrl(memo)
//
//            topViewer?.Script("memo_data_at=$i=${memo}")
//        }


        if (isFirst)
            setTodayOnce()

        if (PRSTS_CFY == "C" || (UserInfo.USER_ID != CHKPR_ID && UserInfo.USER_ID != CNMR_ID)) {
            //(activity as? MasterActivity)?.setMenuOff(isLeft)
            //topViewer?.Script("disable_input_all")
        }

        if (UserInfo.USER_ID != CHKPR_ID) {
            followPage?.isChecked = true
        } else {
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        onRequestPermissionsResultCustom(requestCode, permissions, grantResults)
    }

    @SuppressLint("NotifyDataSetChanged")
    fun showHistory(formId: String) {
        val service = createRetrofitService()

        lifecycleScope.launch {
            try {
                val xmlData = service.getOutcomeItemHistory(formId, FRM_UNQ_KY_VAL)

                items = parseJsonOutcomeHistoryList(xmlData)

                if (items.size > 3) {
                    items = items.subList(0, 3)
                }

                historyAdapter = HistoryAdapter(items, this@PeriodViewerFragment)
                recyclerView.adapter = historyAdapter

                recyclerView.visibility = View.VISIBLE

            } catch (e: Exception) {
                Log.e("DAON api-exp.", e.toString())
                showMessageDialog(
                    requireContext(),
                    "오류",
                    "데이터를 불러오는데 실패했습니다."
                )
            }
        }
    }

    override fun onHistoryItemClick(value: String) {
        if (value == "" || recentFormId == "") {
            return
        }

        try {
//            val reportCount =
//                (topViewer?.GetInformation("REPORT_COUNT"))?.toIntOrNull() ?: 0
//
//            val jsonData = "{ \"${recentFormId}\": \"${value}\" }"
//
//            for (i in 0 until reportCount) {
//                topViewer?.Document()
//                    ?.TriggerExternalEventByDocIndex(
//                        i,
//                        "call_shim_f_setvalues",
//                        jsonData,
//                        ""
//                    )
//            }

            txtToDb(recentFormId, value, UserInfo.USER_ID!!, UserInfo.USER_NAME!!)
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "경험 데이터 처리 중 오류가 발생하였습니다.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

//    private fun setTime(
//        hour: Int,
//        minute: Int,
//        pickerMode: PickerMode,
//        is24ShowView: Boolean,
//        formId: String
//    ) {
//        if (pickerMode == PickerMode.HOUR_ONLY) {
//            if (is24ShowView) {
//                val formattedTime =
//                    String.format(Locale.getDefault(), "%02d", hour)
//                setFormCallShim(topViewer!!, formId, formattedTime)
//            } else {
//                val amPm = if (hour < 12) "AM" else "PM"
//                val formattedTime = String.format(
//                    Locale.getDefault(),
//                    "%s %02d",
//                    amPm,
//                    if (hour > 12) hour - 12 else hour
//                )
//                setFormCallShim(topViewer!!, formId, formattedTime)
//            }
//        } else if (pickerMode == PickerMode.MINUTE_ONLY) {
//            val formattedTime = String.format(Locale.getDefault(), "%02d", minute)
//            setFormCallShim(topViewer!!, formId, formattedTime)
//        } else if (pickerMode == PickerMode.TIME_MINUTE) {
//            if (is24ShowView) {
//                val formattedTime =
//                    String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
//                setFormCallShim(topViewer!!, formId, formattedTime)
//            } else {
//                val amPm = if (hour < 12) "AM" else "PM"
//                val formattedTime = String.format(
//                    Locale.getDefault(),
//                    "%s %02d:%02d",
//                    amPm,
//                    if (hour > 12) hour - 12 else hour,
//                    minute
//                )
//                setFormCallShim(topViewer!!, formId, formattedTime)
//            }
//        }
//
//        didChange = true
//    }

    fun txtToDb(s1: String, value: String?, regPrId: String, regPrNm: String) {
        val service = createRetrofitService()

        lifecycleScope.launch {
            try {
                Log.d(
                    "DAON-txt svr",
                    "TST_UNQ_KY_VAL: $TST_UNQ_KY_VAL, s1: $s1, value: $value, regPrId: $regPrId, regPrNm: $regPrNm"
                )

                var xmlData = service.setToDb(
                    TST_UNQ_KY_VAL,
                    s1,
                    atctCfy,
                    value ?: "",
                    regPrId,
                    regPrNm
                )
                Log.e("DAON web - setDbTxt-insert", xmlData)

                val jsonObject = JSONObject(xmlData)
                val resultCd = jsonObject.getString("resultCd")

                if (resultCd != "true") {
                    showMessageDialog(
                        requireActivity(),
                        null,
                        saveFailed
                    )
                }
            } catch (e: Exception) {
                Log.e("DAON  --- s1 exception", e.message ?: "db error")
                showMessageDialog(
                    requireActivity(),
                    null,
                    saveFailed
                )
            }
        }
    }

    fun rdoToDb(s1: String, value: String?, regPrId: String, regPrNm: String) {
        val service = createRetrofitService()

        lifecycleScope.launch {
            try {
                Log.d(
                    "DAON-rdo svr",
                    "TST_UNQ_KY_VAL: $TST_UNQ_KY_VAL, s1: $s1, value: $value, regPrId: $regPrId, regPrNm: $regPrNm"
                )
                var xmlData = service.setToDb(
                    TST_UNQ_KY_VAL,
                    s1,
                    atctCfy,
                    value ?: "",
                    regPrId,
                    regPrNm
                )
                Log.e("DAON web - setRdo-insert", xmlData)

                val jsonObject = JSONObject(xmlData)
                val resultCd = jsonObject.getString("resultCd")

                if (resultCd != "true") {
                    showMessageDialog(
                        requireActivity(),
                        null,
                        saveFailed
                    )
                }
            } catch (e: Exception) {
                Log.e("DAON exp", e.message ?: "db error")
                showMessageDialog(
                    requireActivity(),
                    null,
                    saveFailed
                )
            }
        }
    }
}