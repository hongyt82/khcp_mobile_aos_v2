package com.procedure.mobile.network.repository

import com.procedure.mobile.data.AccountStorage
import com.procedure.mobile.network.ApiService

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