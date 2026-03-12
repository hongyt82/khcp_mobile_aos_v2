package com.procedure.mobile.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson

object TokenManager {
    private var prefs: SharedPreferences? = null

    private val KEY_ACCESS_TOKEN = "access_token"
    private val KEY_REFRESH_TOKEN = "refresh_token"
    private val KEY_USER_INFO = "user_info"

    private val gson = Gson()

    fun init(context: Context) {
        prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    }

    /**
     * 토큰 저장
     */
    fun saveTokens(accessToken: String, refreshToken: String) {
        prefs?.edit()
            ?.putString(KEY_ACCESS_TOKEN, accessToken)
            ?.putString(KEY_REFRESH_TOKEN, refreshToken)
            ?.apply()
    }

    fun saveTokens(accessToken: String) {
        prefs?.edit()
            ?.putString(KEY_ACCESS_TOKEN, accessToken)
            ?.apply()
    }

    /**
     * Access Token 조회
     */
    fun getAccessToken(): String? {
        return prefs?.getString(KEY_ACCESS_TOKEN, null)
    }

    /**
     * Refresh Token 조회
     */
    fun getRefreshToken(): String {
        return prefs?.getString(KEY_REFRESH_TOKEN, null) ?: ""
    }

    /**
     * Bearer Token 형식으로 반환
     */
    fun getBearerToken(): String? {
        val token = getAccessToken()
        return if (token != null) "Bearer $token" else null
    }

    /**
     * 사용자 정보 저장
     */
    fun saveUserInfo(userInfo: UserInfo) {
        val json = gson.toJson(userInfo)
        prefs?.edit()?.putString(KEY_USER_INFO, json)?.apply()
    }

    /**
     * 사용자 정보 조회
     */
    fun getUserInfo(): UserInfo? {
        val json = prefs?.getString(KEY_USER_INFO, null) ?: return null
        return try {
            gson.fromJson(json, UserInfo::class.java)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 로그인 상태 확인
     */
    fun isLoggedIn(): Boolean {
        return !getAccessToken().isNullOrEmpty()
    }

    /**
     * 모든 토큰 및 사용자 정보 삭제
     */
    fun clearTokens() {
        prefs?.edit()
            ?.remove(KEY_ACCESS_TOKEN)
            ?.remove(KEY_REFRESH_TOKEN)
            ?.remove(KEY_USER_INFO)
            ?.apply()
    }
}