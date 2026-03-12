package com.procedure.mobile.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.procedure.mobile.network.repository.LoginRepository

class LoginViewModelFactory(
    private val repo: LoginRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return LoginViewModel(repo) as T
    }
}