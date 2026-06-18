package com.pels.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsLoginMRequest
import com.pels.mobile.R
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.manager.DOLoginDBManager
import com.pels.mobile.frame.model.PelsLoginStatus
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.frame.config.PelsGlobalConfig
import com.pels.mobile.frame.network.NetworkMonitor
import com.pels.mobile.frame.utils.PelsValidationUtils
import kotlinx.coroutines.launch

/**
 * Login 처리 ViewModel (API 선언분 대한 처리 부분 포함)
 */
class PelsLoginViewModel(application: Application) : AndroidViewModel(application) {
    private val _loginStatus = MutableLiveData<PelsLoginStatus>(PelsLoginStatus.Idle)
    val loginStatus: LiveData<PelsLoginStatus> = _loginStatus

    //운영모드/개발모드 설정 (서버 접속 url 변경)
    private val _isProductionMode = MutableLiveData(PelsGlobalConfig.isProductionMode)
    val isProductionMode: LiveData<Boolean> = _isProductionMode

    private var countChangeProductionMode = 0
    private val maxCountCPM = 6

    fun performLogin(employeeId: String) {
        PelsAppLog.d(PelsLogTags.LOGIN, "performLogin(employeeId=$employeeId)")
        if (employeeId.isEmpty()) {
            PelsAppLog.e(PelsLogTags.LOGIN, "performLogin blocked: empty employeeId")
            _loginStatus.value =
                PelsLoginStatus.Error(getApplication<Application>().getString(R.string.prompt_employee_id))
            return
        }
//        if (!PelsValidationUtils.isNonBlankAlphaNumeric(employeeId)) {
//            PelsAppLog.e(PelsLogTags.LOGIN, "performLogin blocked: invalid employeeId=$employeeId")
//            _loginStatus.value =
//                PelsLoginStatus.Error(getApplication<Application>().getString(R.string.prompt_employee_id_invalid))
//            return
//        }

        viewModelScope.launch {
            PelsAppLog.d(PelsLogTags.LOGIN, "login coroutine started")
            _loginStatus.value = PelsLoginStatus.Loading
            val request = PelsLoginMRequest(employeeId)
            PelsAppLog.d(PelsLogTags.LOGIN, "calling API: Login_M.do (USER_ID=${request.userId})")
            val result = PelsApiClient.pelsApi().login(request)
            _loginStatus.value = result.fold(
                onSuccess = { resp ->
                    PelsAppLog.d(
                        PelsLogTags.LOGIN,
                        "API success. resp.userId=${resp?.userId}, resp.userName=${resp?.userName}, resp.deptName=${resp?.deptNm}"
                    )
                    if (resp != null) {
                        if(resp.status?.lowercase() == "f"  || resp.userId.isNullOrEmpty() || resp.userName.isNullOrEmpty()) {
                            _loginStatus.value =
                                PelsLoginStatus.Error("등록된 사번이 아닙니다.")
                            return@launch
                        }else {
                            PelsLoginSessionStore.setLoginResponse(resp)
                            DOLoginDBManager.getInstance().insertLoginUser(resp)
                            PelsAppLog.d(PelsLogTags.LOGIN, "session stored: userId=${resp.userId}")
                        }
                    } else {
                        PelsAppLog.e(PelsLogTags.LOGIN, "session not stored: response is null")
                    }
                    val userId = resp?.userId?.takeIf { it.isNotBlank() } ?: employeeId
                    PelsLoginStatus.Success(userId)
                },
                onFailure = { e ->
                    PelsAppLog.e(PelsLogTags.LOGIN, "API failure", e)
                    PelsLoginStatus.Error(
                        e.message ?: getApplication<Application>().getString(R.string.load_failed)
                    )
                }
            )
            PelsAppLog.d(PelsLogTags.LOGIN, "login coroutine finished")
        }
    }

    fun resetStatus() {
        PelsAppLog.d(PelsLogTags.LOGIN, "resetStatus() -> Idle")
        _loginStatus.value = PelsLoginStatus.Idle
    }

    fun onClickedLayoutVersion(){
        countChangeProductionMode++
        if (countChangeProductionMode >= maxCountCPM) {
            countChangeProductionMode = 0
            _isProductionMode.value = !(_isProductionMode.value ?: true)
        }
    }
}
