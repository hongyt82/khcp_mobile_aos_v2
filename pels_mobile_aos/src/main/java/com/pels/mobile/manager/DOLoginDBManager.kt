package com.pels.mobile.manager

import android.content.Context
import com.pels.mobile.api.data.dto.response.PelsLoginMResponse
import com.pels.mobile.db.PELSLoginDatabase
import com.pels.mobile.db.dao.LoginIdTableDao
import com.pels.mobile.db.dao.LoginUserDao


class DOLoginDBManager {
    companion object {
        @Volatile
        private var instance: DOLoginDBManager? = null

        fun getInstance(): DOLoginDBManager =
            instance ?: synchronized(this) {
                instance ?: DOLoginDBManager().also { instance = it }
            }
    }

    private lateinit var context: Context
    private lateinit var pelsDB: PELSLoginDatabase
    private lateinit var loginIdTableDao: LoginIdTableDao
    private lateinit var loginUserDao: LoginUserDao

    fun init(context: Context) {
        this.context = context
        pelsDB = PELSLoginDatabase(context)
        loginIdTableDao = LoginIdTableDao(pelsDB.writableDatabase)
        loginUserDao = LoginUserDao(pelsDB.writableDatabase)
    }

    fun getPELSDatabase(): PELSLoginDatabase {
        return pelsDB
    }

    fun insertLoginUser(user: PelsLoginMResponse){
        val userId = user.userId ?: return

        if (loginIdTableDao.get(userId) == null) {
            loginIdTableDao.insertWithLimit(userId)
        }

        val resp = loginUserDao.get(userId)

        if (resp == null) {
            loginUserDao.insert(user)
        }else{
            loginUserDao.update(user)
        }
    }

    fun getLoginUser(userId: String): PelsLoginMResponse? {
        return loginUserDao.get(userId)
    }

    fun getListLoginId(): List<String> {
        return loginIdTableDao.getAll()
    }
}