package com.procedure.mobile.fragment.single_pdf_view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.procedure.mobile.R
import com.procedure.mobile.data.SignItem
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.data.parseSignList
import com.procedure.mobile.interface_class.MasterButtonListener
import com.procedure.mobile.isPhone
import com.procedure.mobile.network.baseUrl
import com.procedure.mobile.network.createRetrofitService
import com.procedure.mobile.paramDefault
import com.procedure.mobile.paramFont
import com.procedure.mobile.saveComplete
import com.procedure.mobile.saveFailed
import com.procedure.mobile.showMessageDialog
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray

class SignViewerFragment : Fragment(), MasterButtonListener {
    private var parentTag: String? = null

    private var parent_layout: ViewGroup? = null

    private var sign: SignItem? = null
    private var inputSignData: String = ""

    companion object {
        fun newInstance(isLeft: Boolean, tag: String): SignViewerFragment {
            val fragment = SignViewerFragment()
            val args = Bundle()
            args.putString("tag", tag)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        try {
            parent_layout?.removeAllViews()
        } catch (e: Exception) {}
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        parentTag = arguments?.getString("tag")

       // (activity as? MasterActivity)?.setMasterButtonListener(this)

//        TabStatusManager.getElementByParentTag(parentTag ?: "")?.let { tabStatus ->
//            TabStatusManager.setElement(
//                parentTag ?: "",
//                isLeft, null, tabStatus.formType
//            )
//        }

        return inflater.inflate(
            if (isPhone) R.layout.fragment_viewer_sign_phone else R.layout.fragment_viewer_sign,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        getData()
    }

    fun getData() {
        val service = createRetrofitService()

        lifecycleScope.launch {
            try {
                val xmlData = service.searchSign(UserInfo.PLANT!!, UserInfo.USER_ID!!)

                val items = parseSignList(xmlData)

                sign = items.firstOrNull()

                if (sign == null) {
                    showMessageDialog(
                        requireActivity(),
                        "오류",
                        "데이터를 불러오는데 실패했습니다."
                    )
                    return@launch
                }

                var fileNames = listOfNotNull(
                    sign?.OZR_SIGN ?: ""
                )

                fileNames = fileNames.filter { it.isNotEmpty() }
                fileNames = fileNames.map { it.replace(".ozr", ".ozd") }
                fileNames = fileNames.map { baseUrl + it }
                fileNames = fileNames.map { it.replace("//", "/") }

                val externalStorageVolumes =
                    requireActivity().getExternalFilesDirs(null)
                val primaryExternalStorage = externalStorageVolumes[0]

//                downloadFiles2(
//                    fileNames,
//                    fileNames.map {
//                        "$primaryExternalStorage/${
//                            it.substringAfterLast(
//                                "/"
//                            )
//                        }"
//                    },
//                    (activity as? MasterActivity)
//                ) {
//                    showDocument()
//                }

            } catch (e: Exception) {
                showMessageDialog(
                    requireActivity(),
                    "오류",
                    "데이터를 불러오는데 실패했습니다."
                )
            }
        }
    }

    override fun onSaveClickHandler(isLeft: Boolean) {
        super.onSaveClickHandler(isLeft)

        uploadSign()
    }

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
            view?.findViewById<View>(R.id.ozLayout) as ViewGroup // 오즈 뷰를 표시할 부모 뷰를 넣으시면 됩니다

        parent_layout?.removeAllViews()

//        listener = object : OZReportCommandListener() {
//            override fun OZEFormInputEventCommand(s: String, s1: String, s2: String, s3: String) {
//                super.OZEFormInputEventCommand(s, s1, s2, s3);
//
//                if (s2 == "OnValueChanged" || s2 == "OnKillFocus") {
//                    inputSignData = getFormDataById(s1) ?: ""
//                }
//            }
//        } // 오즈 리포트에서 UserActionCommand와 같은 Command 발생시 처리할 내용을 overriding 하시면 됩니다.

        val externalStorageVolumes = ContextCompat.getExternalFilesDirs(requireContext(), null)
        val primaryExternalStorage = externalStorageVolumes[0]
        ///storage/emulated/0/Android/data/com.example.ozsampleproject/files
        //내컴퓨터에서 찾아가는 경로 - > 내 PC\Android\내부 공유 저장용량\Android\data\com.example.ozsampleproject\files

        var params = paramDefault
        params += paramFont

        val signOzr = sign!!.OZR_SIGN.substringAfterLast("/").replace(".ozr", ".ozd")

        params += "connection.reportname=$primaryExternalStorage/$signOzr\n"
        params += "connection.openfile=$primaryExternalStorage/$signOzr\n" //all_related_textbox.ozr
        //params += "viewer.externaleventshim=" + getCallshimStr() + "\n"


//        inputSignData =
//            "${sign?.SIGN_DATA1}${sign?.SIGN_DATA2}${sign?.SIGN_DATA3}${sign?.SIGN_DATA4}${sign?.SIGN_DATA5}${sign?.SIGN_DATA6}${sign?.SIGN_DATA7}${sign?.SIGN_DATA8}${sign?.SIGN_DATA9}${sign?.SIGN_DATA10}"
//        setFormCallShim(topViewer!!, "A080700001_sgn_1", inputSignData)
    }

    fun uploadSign() {
        val service = createRetrofitService()

        //(activity as? MasterActivity)?.showLoading()

        lifecycleScope.launch {
            try {
                var response = service.uploadSign(
                    UserInfo.PLANT!!.toRequestBody("text/plain".toMediaTypeOrNull()),
                    UserInfo.USER_ID!!.toRequestBody("text/plain".toMediaTypeOrNull()),
                    UserInfo.USER_NAME!!.toRequestBody("text/plain".toMediaTypeOrNull()),
                    inputSignData.toRequestBody("text/plain".toMediaTypeOrNull()),
                )

                val responseString = response.string()

                if (responseString.contains("true")) {
                    showMessageDialog(
                        requireActivity(),
                        null,
                        saveComplete
                    )
                } else {
                    showMessageDialog(
                        requireActivity(),
                        null,
                        saveFailed
                    )
                }
            } catch (e: Exception) {
                showMessageDialog(
                    requireActivity(),
                    null,
                    saveFailed
                )
            }
            finally {
                //fragment_viewer_sign.xml
                //fragment_viewer_sign_phone.xml(activity as? MasterActivity)?.hideLoading()
            }
        }
    }
}