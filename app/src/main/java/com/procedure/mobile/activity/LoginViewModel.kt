package com.procedure.mobile.activity

import androidx.lifecycle.*
import com.procedure.mobile.R
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.data.parseJsonUser
import com.procedure.mobile.network.repository.LoginRepository
import com.procedure.mobile.onlyCheckMode
import kotlinx.coroutines.launch
import com.procedure.mobile.network.baseUrl

class LoginViewModel(
    private val repo: LoginRepository
) : ViewModel() {

    val versionText = MutableLiveData<String>()
    val versionTextColor = MutableLiveData<Int>()

    val sabunText = MutableLiveData<String>()

    val showAccountSelectEvent = MutableLiveData<List<String>>()
    val showToastEvent = MutableLiveData<String>()
    val loginSuccessEvent = MutableLiveData<Unit>()
    val loginFailEvent = MutableLiveData<String>()
    val toggleTestEvent = MutableLiveData<Unit>()
    val showLoadingDialog = MutableLiveData<Boolean>()

    private var modeCount = 2
    var testCount = 0

    fun init() {
        versionTextColor.value = R.color.daon_dark_gray
        onVersionClick()
    }

    fun onVersionClick() {
        modeCount++

//        if (modeCount == 3) {
//            if (baseUrl == "http://10.53.0.21:8200/") {
//                onlyCheckMode = false
//                versionTextColor.value = R.color.daon_red
//                baseUrl = "http://10.53.0.21:7200/"
//                showToastEvent.postValue("개발 서버 접속")
//            } else {
//                onlyCheckMode = true
//                versionTextColor.value = R.color.black
//                baseUrl = "http://10.53.0.21:8200/"
//                showToastEvent.postValue("운영 서버 접속")
//            }
//        } else if (modeCount == 6) {
//            modeCount = 0
//            onlyCheckMode = false
//            baseUrl = "http://10.53.0.21:8200/"
//            versionTextColor.value = R.color.daon_blue
//            showToastEvent.postValue("운영 서버, 전체 기능 활성화")
//        }
    }

    fun onLoginClick() {
//        val id = sabunText.value ?: ""
//
//        if (id.length < 5) {
//            showToastEvent.value = "사번을 입력해주세요."
//            return
//        }
//
//        showLoadingDialog.value = true
//
//        viewModelScope.launch {
//            try {
//                val xml = repo.login(id)
//                parseJsonUser(xml)
//
//                if (UserInfo.USER_ID.isNullOrEmpty()){
//                    showToastEvent.value = "등록되지 않은 사용자 입니다."
//                    return@launch
//                }
//
//                repo.saveAccount(id)
//                loginSuccessEvent.postValue(Unit)
//            } catch (e: Exception) {
//                loginFailEvent.postValue("네트워크 확인이 필요합니다.")
//            }
//        }
        loginSuccessEvent.postValue(Unit)
    }

    fun onRecentLoginClick() {
        showAccountSelectEvent.value = repo.loadAccounts()
    }
}