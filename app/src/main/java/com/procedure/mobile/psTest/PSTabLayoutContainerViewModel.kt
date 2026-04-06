package com.procedure.mobile.psTest


import android.content.Context
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daon.pdf_frame.data.OverlayInfo
import com.google.gson.Gson
import com.procedure.mobile.apiTest.api.data.DOPdfInfo
import com.procedure.mobile.apiTest.api.data.DOTemplateData
import com.procedure.mobile.apiTest.chats.DOMessageCommunicator
import com.procedure.mobile.apiTest.websocket.DOWebSocketEventHandler
import com.procedure.mobile.fragment.PdfViewerFragment
import com.procedure.mobile.psTest.api.ExamItem
import com.procedure.mobile.psTest.api.createRetrofitService
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.http.Part
import java.io.File

class PSTabLayoutContainerViewModel()  : ViewModel() {
    lateinit var pdfListFragment: PSPdfListFragment
    var pdfViewerFragment: PdfViewerFragment? = null
    private var pdfInfo: ExamItem? = null
    var overlayInfo: OverlayInfo? = null
    var openDocInfo: PSOpenDocumentInfo? = null

    val eventOpenDocument = MutableLiveData<PSOpenDocumentInfo>()
    val eventUploadedOverlayJson = MutableLiveData<Boolean>()
    val eventErrorMessage = MutableLiveData<String>()

    /** Room 동기화 연결 여부 (UI 인디케이터용) */
    val syncConnected = MutableLiveData<Boolean>(false)

    // ======================
    // Overlay 업로드
    // ======================
    fun uploadOverlay(context: Context){
        val openDoc = eventOpenDocument.value
        val userId = "test01"
        val userNm = "test01"
        val frmOverJson = Gson().toJson(openDoc?.overlayInfo ?: "")
        val frmConsJson = Gson().toJson(openDoc?.constraintsInfo ?: "")

        val file = File(context.filesDir, "overlay_${openDoc?.pdfInfo?.TST_UNQ_KY_VAL}.json")
        file.writeText(frmOverJson)

        viewModelScope.launch {
            try {
                val apiService = createRetrofitService()
                val tstUnqKyValRequestBody = openDoc?.pdfInfo?.TST_UNQ_KY_VAL.toString()
                        .toRequestBody("text/plain".toMediaTypeOrNull())
                val userIdRequestBody = userId.toString()
                        .toRequestBody("text/plain".toMediaTypeOrNull())
                val userNmRequestBody = userNm.toString()
                        .toRequestBody("text/plain".toMediaTypeOrNull())
                val pdfPathRequestBody = "".toString()
                        .toRequestBody("text/plain".toMediaTypeOrNull())
                val frmOverJsonRequestBody =
                    frmOverJson.toString()
                        .toRequestBody("text/plain".toMediaTypeOrNull())
                val frmConsJsonRequestBody =
                    frmConsJson.toString()
                        .toRequestBody("text/plain".toMediaTypeOrNull())

                val response = apiService.checkJsonSaveM(
                    tstUnqKyValRequestBody,
                    userIdRequestBody,
                    userNmRequestBody,
                    pdfPathRequestBody,
                    frmOverJsonRequestBody,
                    frmConsJsonRequestBody
                )

                if (!response.isSuccessful) {
                    eventErrorMessage.value = "데이터를 전송하는데 실패했습니다."
                    eventUploadedOverlayJson.postValue(false)
                }

                eventUploadedOverlayJson.postValue(true)
            }catch (e: Exception) {
                eventErrorMessage.value = "데이터를 전송하는데 실패했습니다.\n${e.message}"
            }finally {

            }
        }
    }
}