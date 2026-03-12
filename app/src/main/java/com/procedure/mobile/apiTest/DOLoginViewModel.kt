package com.procedure.mobile.apiTest

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.procedure.mobile.apiTest.api.data.DOLoginResult
import com.procedure.mobile.apiTest.api.repository.DOLoginRepository
import com.procedure.mobile.data.GlobalData
import kotlinx.coroutines.launch

class DOLoginViewModel(
    var repo: DOLoginRepository
) : ViewModel(){
    val idText = MutableLiveData<String>("admin")
    val passwordText = MutableLiveData<String>("daon123!")//("admin")//("daonhs123!")//("Rap246810*")
    val showToastEvent = MutableLiveData<String>()
    val loginSuccessEvent = MutableLiveData<DOLoginResult>()
    val loginFailEvent = MutableLiveData<String>()
    val showLoadingDialog = MutableLiveData<Boolean>()
    val networkIP = MutableLiveData<String>(GlobalData.BASE_URL)



    fun onLoginClick(){
        val id = idText.value ?: ""
        val password = passwordText.value ?: ""

        if(id.isEmpty() || password.isEmpty()) {
            showToastEvent.value = "아이디와 비밀번호를 입력해주세요."
            return
        }
        showLoadingDialog.value = true

        viewModelScope.launch {
            try {
                val result = repo.login(id, password)
                loginSuccessEvent.postValue(result)
            }catch (e: Exception){
                loginFailEvent.postValue("네트워크 확인이 필요합니다.\n${e.message}")
            }
        }
    }
}