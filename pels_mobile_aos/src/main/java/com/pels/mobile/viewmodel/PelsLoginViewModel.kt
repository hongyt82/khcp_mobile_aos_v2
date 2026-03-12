package com.pels.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.pels.mobile.R
import com.pels.mobile.model.PelsLoginStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PelsLoginViewModel(application: Application) : AndroidViewModel(application) {

    private val _loginStatus = MutableLiveData<PelsLoginStatus>(PelsLoginStatus.Idle)
    val loginStatus: LiveData<PelsLoginStatus> = _loginStatus

    fun performLogin(employeeId: String) {
        if (employeeId.isEmpty()) {
            _loginStatus.value = PelsLoginStatus.Error(getApplication<Application>().getString(R.string.prompt_employee_id))
            return
        }

        viewModelScope.launch {
            _loginStatus.value = PelsLoginStatus.Loading
            
            // 더미 네트워크 통신 (1초 대기)
            delay(1000)

            // 특정 사번(예: 1234) 혹은 모든 입력에 대해 성공 상태값 반환 시뮬레이션
            // 여기서는 입력만 있으면 성공 처리하는 로직으로 구성
            _loginStatus.value = PelsLoginStatus.Success(employeeId)
        }
    }
    
    fun resetStatus() {
        _loginStatus.value = PelsLoginStatus.Idle
    }
}
