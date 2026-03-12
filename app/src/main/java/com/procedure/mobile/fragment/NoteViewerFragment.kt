package com.procedure.mobile.fragment

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.text.InputType
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.ToggleButton
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.procedure.mobile.R
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.interface_class.MasterButtonListener
import com.procedure.mobile.isPhone
import com.procedure.mobile.network.createRetrofitUploadService
import com.procedure.mobile.paramDefault
import com.procedure.mobile.paramFont
import com.procedure.mobile.saveComplete
import com.procedure.mobile.saveFailed
import com.procedure.mobile.showMessageDialog
import com.procedure.mobile.updateMemoDataUrlReverse
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

class NoteViewerFragment : Fragment(), MasterButtonListener {
    private lateinit var txtPageNo: EditText

    private var parent_layout: ViewGroup? = null
    private var procedureFileList: MutableList<String> = mutableListOf()

    private var activityStartTime: Long = 0

    private var tstUnqKyVal: Int = -1
    private var unqKyVal: Int = -1
    private var pdf: String = ""
    private var isInsert: Boolean = false

    var didChange = false

    private var title = ""

    fun sendToViewer(arg1: String = "", arg2: String = "", arg3: String = "", arg4: String = "") {
        //ozViewer?.Document()?.TriggerExternalEvent(arg1, arg2, arg3, arg4)
    }

    override fun onDestroyView() {
        super.onDestroyView()

    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        activityStartTime = SystemClock.elapsedRealtime()

        tstUnqKyVal = arguments?.getInt("TST_UNQ_KY_VAL") ?: -1

        unqKyVal = arguments?.getInt("UNQ_KY_VAL") ?: -1
        isInsert = (arguments?.getInt("originFileSize") ?: -1) != -1
        title = arguments?.getString("title") ?: ""
        pdf = arguments?.getString("PDF") ?: ""
        procedureFileList =
            arguments?.getStringArrayList("fileNames")?.toMutableList() ?: mutableListOf()

//        (activity as? MasterActivity)?.setMasterButtonListener(this)
//
        return inflater.inflate(
            if (isPhone) R.layout.fragment_viewer_note_phone else R.layout.fragment_viewer_note,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        activityStartTime = SystemClock.elapsedRealtime()

        txtPageNo = view.findViewById(R.id.txtPageNo)

        showDocument()

//        val thumbnailBtn = view.findViewById<View>(R.id.thumbnailBtn) as ImageView
//        thumbnailBtn.setOnClickListener {
//            ozViewer!!.Script("showthumbnail")
//        }
//        val btnHomePage = view.findViewById<View>(R.id.btnHomePage) as ImageView
//        btnHomePage.setOnClickListener {
//            ozViewer?.Script("home")
//        }
//        val btnLastPage = view.findViewById<View>(R.id.btnLastPage) as ImageView
//        btnLastPage.setOnClickListener {
//            ozViewer?.Script("end")
//        }
//        val btnPrevPage = view.findViewById<View>(R.id.btnPrevPage) as ImageView
//        btnPrevPage.setOnClickListener {
//            ozViewer?.Script("prev")
//        }
//        val btnNextPage = view.findViewById<View>(R.id.btnNextPage) as ImageView
//        btnNextPage.setOnClickListener {
//            ozViewer?.Script("next")
//        }
//        txtPageNo.setOnEditorActionListener { v, actionId, event ->
//            ozViewer?.Script("movepage=${v.text}")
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
//                ozViewer?.Script("mode_comment_all")
//            } else {
//                ozViewer?.Script("mode_input_all")
//            }
//        }
    }

    override fun onSaveClickHandler(isLeft: Boolean) {
        super.onSaveClickHandler(isLeft)

//        if (isLeft != this.isLeft) {
//            return
//        }

        if (title == "") {
            var input = EditText(requireContext()).apply {
                inputType = InputType.TYPE_CLASS_TEXT
            }

            AlertDialog.Builder(requireContext()).apply {
                setTitle("점검지 제목")
                setView(input)
                setPositiveButton("저장") { dialog, which ->
                    title = input.text.toString()

                    if (title.length < 2) {
                        dialog.cancel()
                        return@setPositiveButton
                    }

                    //(activity as? MasterActivity)?.showLoading()

                    val now = SimpleDateFormat("yyyyMMddHHmmss_SSS").format(Date())

                    val externalStorageVolumes =
                        ContextCompat.getExternalFilesDirs(requireContext(), null)
                    val primaryExternalStorage = externalStorageVolumes[0]

                    val paramSep = ";OZ;" //구분자

//                    val toSvrMemo = updateMemoDataUrlReverse(ozViewer!!.GetInformation("MEMO_DATA"))
//                    ozViewer?.Script("memo_data=${toSvrMemo}")

//                            ozViewer?.Script("movereport=0") //0번째 ozr로 이동
//                    ozViewer?.ScriptEx(
//                        "save",
//                        "export.format=ozd" + paramSep +
//                                "export.mode=silent" + paramSep +
//                                "export.confirmsave=false" + paramSep +
//                                "export.path=${primaryExternalStorage}" + paramSep +
//                                "export.filename=" + "${now}.ozd" + paramSep,
//                        paramSep
//                    )

                    // 업로드
                    val service = createRetrofitUploadService()
                    val file = File("${primaryExternalStorage}/${now}.ozd")

                    val requestFile =
                        file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
                    val body =
                        MultipartBody.Part.createFormData("file", file.name, requestFile)

                    val tstUnqKyValRequestBody =
                        tstUnqKyVal.toString()
                            .toRequestBody("text/plain".toMediaTypeOrNull())
                    val unqKyValRequestBody =
                        unqKyVal.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                    var divRequestBody =
                        "INSERT".toRequestBody("text/plain".toMediaTypeOrNull())

                    val classRequestBody =
                        "ETC_FRM".toRequestBody("text/plain".toMediaTypeOrNull())
                    val unqIdRequestBody =
                        "".toRequestBody("text/plain".toMediaTypeOrNull())
                    val regPrIdRequestBody =
                        UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())
                    val regPrNmRequestBody =
                        UserInfo.USER_NAME!!.toRequestBody("text/plain".toMediaTypeOrNull())
                    val userIdRequestBody =
                        UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())

                    lifecycleScope.launch {
                        try {
                            // 서비스 호출
                            val response = service.uploadFormNoteFile(
                                tstUnqKyValRequestBody,
                                unqKyValRequestBody,
                                divRequestBody,
                                classRequestBody,
                                regPrIdRequestBody,
                                regPrNmRequestBody,
                                unqIdRequestBody,
                                title.toRequestBody("text/plain".toMediaTypeOrNull()),
                                "PDF".toRequestBody("text/plain".toMediaTypeOrNull()),
                                userIdRequestBody,
                                body,

                                )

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
                setNegativeButton("취소") { dialog, which ->
                    dialog.cancel()
                }
                show()
            }
        } else {
            AlertDialog.Builder(requireContext()).apply {
                setMessage("점검지($title)를 저장 하시겠습니까?")
                setPositiveButton("예") { dialog, which ->
                    val now = SimpleDateFormat("yyyyMMddHHmmss_SSS").format(Date())

                    val externalStorageVolumes =
                        ContextCompat.getExternalFilesDirs(requireContext(), null)
                    val primaryExternalStorage = externalStorageVolumes[0]

                    val paramSep = ";OZ;" //구분자

//                    val toSvrMemo = updateMemoDataUrlReverse(ozViewer!!.GetInformation("MEMO_DATA"))
//                    ozViewer?.Script("memo_data=${toSvrMemo}")
//
////                            ozViewer?.Script("movereport=0") //0번째 ozr로 이동
//                    ozViewer?.ScriptEx(
//                        "save",
//                        "export.format=ozd" + paramSep +
//                                "export.mode=silent" + paramSep +
//                                "export.confirmsave=false" + paramSep +
//                                "export.path=${primaryExternalStorage}" + paramSep +
//                                "export.filename=" + "${now}.ozd" + paramSep,
//                        paramSep
//                    )


                    // 업로드
                    val service = createRetrofitUploadService()
                    val file = File("${primaryExternalStorage}/${now}.ozd")

                    val requestFile =
                        file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
                    val body =
                        MultipartBody.Part.createFormData("file", file.name, requestFile)

                    val tstUnqKyValRequestBody =
                        tstUnqKyVal.toString()
                            .toRequestBody("text/plain".toMediaTypeOrNull())
                    val unqKyValRequestBody =
                        unqKyVal.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                    var divRequestBody =
                        "UPDATE".toRequestBody("text/plain".toMediaTypeOrNull())

                    val classRequestBody =
                        "ETC_FRM".toRequestBody("text/plain".toMediaTypeOrNull())
                    val unqIdRequestBody =
                        "".toRequestBody("text/plain".toMediaTypeOrNull())
                    val regPrIdRequestBody =
                        UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())
                    val regPrNmRequestBody =
                        UserInfo.USER_NAME!!.toRequestBody("text/plain".toMediaTypeOrNull())
                    val userIdRequestBody =
                        UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull())

                    lifecycleScope.launch {
                        try {
                            val response = service.uploadFormNoteFile(
                                tstUnqKyValRequestBody,
                                unqKyValRequestBody,
                                divRequestBody,
                                classRequestBody,
                                regPrIdRequestBody,
                                regPrNmRequestBody,
                                unqIdRequestBody,
                                title.toRequestBody("text/plain".toMediaTypeOrNull()),
                                "PDF".toRequestBody("text/plain".toMediaTypeOrNull()),
                                userIdRequestBody,
                                body,

                                )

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
                    }


                }
                setNegativeButton("아니오") { dialog, which ->
                    dialog.dismiss()
                }
                setCancelable(false)
                create()
                show()
            }


        }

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
//            }
//
//            override fun OZPageChangeCommand(s: String) {
//                println("===========OZPageChangeCommand $s")
//
//                Log.e("DAON command : page-change", s)
//
//                txtPageNo.setText(ozViewer?.GetInformation("CURRENT_PAGE") ?: "0")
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
//            override fun OZEFormInputEventCommand(s: String, s1: String, s2: String, s3: String) {
//                super.OZEFormInputEventCommand(s, s1, s2, s3);
//
//                if (s2 == "OnValueChanged" || s2 == "OnClick") {
//                    didChange = true
//                }
//
//                Log.e("DAON command : OZEForm ", "$s $s1 $s2 $s3")
//            }
//        }
//
//        val externalStorageVolumes = ContextCompat.getExternalFilesDirs(requireContext(), null)
//        val primaryExternalStorage = externalStorageVolumes[0]
//
//        var params = paramDefault
//        params += paramFont
//
//        params += "connection.reportname=$primaryExternalStorage/${procedureFileList[0]}\n";  //all_related_textbox.ozr
//        params += "connection.openfile=$primaryExternalStorage/${procedureFileList[0]}\n" //all_related_textbox.ozr
//        params += "connection.pcount=1\n" //pdf 합치기1
//        params += "connection.args1=pdf=$primaryExternalStorage/$pdf\n" //pdf 합치기2
//
//        ozViewer = OZReportAPI.createViewer(parent_layout, listener, params, "\n")
    }
}