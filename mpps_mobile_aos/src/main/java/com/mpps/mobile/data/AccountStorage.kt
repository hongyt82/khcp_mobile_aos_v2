package com.mpps.mobile.data

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi

class AccountStorage(context: Context) {

    private val prefs = context.getSharedPreferences("UserAccounts", Context.MODE_PRIVATE)

    fun saveAccount(account: String) {
        val accounts = prefs.getString("accounts_list", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toMutableList() ?: mutableListOf()

        accounts.remove(account)
        accounts.add(0, account)

        if (accounts.size > 10) accounts.removeAt(account.length-1)

        prefs.edit().putString("accounts_list", accounts.joinToString(",")).apply()
    }

    fun loadAccounts(): List<String> {
        return prefs.getString("accounts_list", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }
}