package com.pels.mobile.frame.preferences

import android.content.Context
import android.content.SharedPreferences

/**
 * 앱 전역 SharedPreferences 진입점 (싱글톤).
 *
 * - 용도별 prefs: getSessionPrefs(), getUserPrefs(), getAppPrefs()
 * - 자료형별 접근: getSessionTyped(), getUserTyped(), getAppTyped()
 * - 임의 이름: getPrefs(name), getTyped(name)
 */
class PelsSharedPrefsProvider private constructor(context: Context) {

    private val appContext = context.applicationContext

    // --- 용도별 Raw SharedPreferences ---
    fun getSessionPrefs(): SharedPreferences = getPrefs(PelsPrefsNames.SESSION)
    fun getUserPrefs(): SharedPreferences = getPrefs(PelsPrefsNames.USER)
    fun getAppPrefs(): SharedPreferences = getPrefs(PelsPrefsNames.APP)

    // --- 용도별 TypedPrefs (자료형별 get/put) ---
    fun getSessionTyped(): PelsTypedPrefs = PelsTypedPrefs(getSessionPrefs())
    fun getUserTyped(): PelsTypedPrefs = PelsTypedPrefs(getUserPrefs())
    fun getAppTyped(): PelsTypedPrefs = PelsTypedPrefs(getAppPrefs())

    // --- 임의 이름 (새 용도 추가 시) ---
    fun getPrefs(name: String): SharedPreferences =
        appContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun getTyped(name: String): PelsTypedPrefs = PelsTypedPrefs(getPrefs(name))

    companion object {
        @Volatile
        private var instance: PelsSharedPrefsProvider? = null

        fun getInstance(context: Context): PelsSharedPrefsProvider =
            instance ?: synchronized(this) {
                instance ?: PelsSharedPrefsProvider(context.applicationContext).also { instance = it }
            }
    }
}
