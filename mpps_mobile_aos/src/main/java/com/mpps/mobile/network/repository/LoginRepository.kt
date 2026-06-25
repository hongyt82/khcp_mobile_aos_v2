package com.mpps.mobile.network.repository

import com.mpps.mobile.data.AccountStorage
import com.mpps.mobile.network.ApiService
import okhttp3.ResponseBody

class LoginRepository(
    private val api: ApiService,
    private val storage: AccountStorage
) {

    suspend fun login(sabun: String): String {
        return api.getLogIn(sabun)
    }

    fun saveAccount(sabun: String) = storage.saveAccount(sabun)

    fun loadAccounts(): List<String> = storage.loadAccounts()
}