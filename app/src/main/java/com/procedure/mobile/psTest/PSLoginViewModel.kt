package com.procedure.mobile.psTest

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.procedure.mobile.apiTest.api.data.DOLoginResult
import com.procedure.mobile.apiTest.api.data.DOUserInfo
import com.procedure.mobile.data.GlobalData
import com.procedure.mobile.psTest.api.createRetrofitServiceStroke
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch


class PSLoginViewModel  : ViewModel(){
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    val idText = MutableLiveData<String>("admin")
    val passwordText = MutableLiveData<String>("daon123!")//("admin")//("daonhs123!")//("Rap246810*")
    val showToastEvent = MutableLiveData<String>()
    val loginSuccessEvent = MutableLiveData<DOLoginResult>()
    val loginFailEvent = MutableLiveData<String>()
    val showLoadingDialog = MutableLiveData<Boolean>()
    val networkIP = MutableLiveData<String>(GlobalData.BASE_URL)

    fun onLoginClick(){
        loginSuccessEvent.postValue(DOLoginResult(
            "","","","","",
            DOUserInfo(0, "", "", "", 0, "", "")))
    }

    fun onGetStrockes(){
        scope.launch {
            try {
                val apiService = createRetrofitServiceStroke()
                val tstUnqKyVal = 11
                Log.d("test", "start onGetStrockes tstUnqKyVal=${tstUnqKyVal}")
                val response = apiService.getStrokes(tstUnqKyVal)

                val responseBody = response.body() ?: return@launch

                val contentType = response.headers()["Content-Type"]!!
                val boundary = contentType.substringAfter("boundary=")

                val bytes = responseBody.bytes()
                val boundaryBytes = "--$boundary".toByteArray()

                val parts = bytes.split(boundaryBytes)

                parts.forEach { part ->
                    if (part.isEmpty()) return@forEach

                    val headerEnd = part.indexOf("\r\n\r\n".toByteArray())
                    if (headerEnd == -1) return@forEach

                    val headers = String(part.copyOfRange(0, headerEnd))
                    val body = part.copyOfRange(headerEnd + 4, part.size)

                    if (headers.contains("name=\"meta\"")) {
                        val json = String(body)
                        Log.d("test", "META JSON: $json")
                    }

                    if (headers.contains("name=\"files\"")) {
                        Log.d("test", "Binary file size: ${body.size}")
                    }
                }
            } catch (e: Exception) {
                Log.e("test", "[error]onGetStrockes -> ${e.message}")
            }
        }
    }

    private fun ByteArray.split(delimiter: ByteArray): List<ByteArray> {
        val result = mutableListOf<ByteArray>()
        var start = 0
        var index = indexOf(delimiter, start)

        while (index >= 0) {
            result.add(copyOfRange(start, index))
            start = index + delimiter.size
            index = indexOf(delimiter, start)
        }

        if (start <= size) {
            result.add(copyOfRange(start, size))
        }

        return result
    }

    private fun ByteArray.indexOf(
        target: ByteArray,
        startIndex: Int = 0
    ): Int {
        outer@ for (i in startIndex..this.size - target.size) {
            for (j in target.indices) {
                if (this[i + j] != target[j]) continue@outer
            }
            return i
        }
        return -1
    }
}