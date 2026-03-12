package com.procedure.mobile.apiTest.api.repository

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.procedure.mobile.activity.LoginViewModel
import com.procedure.mobile.apiTest.DOLoginViewModel
import com.procedure.mobile.apiTest.api.DOApiClientLogin
import com.procedure.mobile.apiTest.api.DOApiService
import com.procedure.mobile.apiTest.api.data.DOLoginRequest
import com.procedure.mobile.apiTest.api.data.DOLoginResult
import com.procedure.mobile.network.repository.LoginRepository

class DOLoginRepository  {
    suspend fun login(id: String, password: String): DOLoginResult {
        return DOApiClientLogin.getService().login(DOLoginRequest(id, password))
    }
}

class DOLoginViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DOLoginViewModel(
            DOLoginRepository()
        ) as T
    }
}