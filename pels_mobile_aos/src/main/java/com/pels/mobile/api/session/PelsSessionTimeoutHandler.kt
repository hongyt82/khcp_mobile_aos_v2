package com.pels.mobile.api.session

import android.content.Context
import com.pels.mobile.utils.config.PelsSessionConfig
import com.pels.mobile.utils.preferences.PelsPrefsKeys
import com.pels.mobile.utils.preferences.PelsSharedPrefsProvider

/**
 * 세션 유휴 시간 관리. (자동 로그아웃 시 사용)
 *
 * [isAutoLogoutEnabled] true 일 때만 의미 있음.
 * - 마지막 활동 시각 저장
 * - [PelsSessionConfig.AUTO_LOGOUT_IDLE_MS] 경과 여부 판단
 * - 로그아웃 시 세션 초기화
 *
 * 세션 데이터는 공용 [SharedPrefsProvider] 의 세션 prefs 를 사용.
 */
class PelsSessionTimeoutHandler private constructor(context: Context) {

    private val typed = PelsSharedPrefsProvider.getInstance(context).getSessionTyped()

    /** 자동 로그아웃 사용 여부 (PelsSessionConfig.ENABLE_AUTO_LOGOUT 를 클래스 내부에서 함수로 리턴) */
    fun isAutoLogoutEnabled(): Boolean = PelsSessionConfig.ENABLE_AUTO_LOGOUT

    fun updateLastActive() {
        typed.putLong(PelsPrefsKeys.Session.LAST_ACTIVE_MS, System.currentTimeMillis())
    }

    fun isSessionExpired(): Boolean {
        if (!isAutoLogoutEnabled()) return false
        val last = typed.getLong(PelsPrefsKeys.Session.LAST_ACTIVE_MS, 0L)
        if (last == 0L) return true
        return System.currentTimeMillis() - last > PelsSessionConfig.AUTO_LOGOUT_IDLE_MS
    }

    fun clearSession() {
        typed.remove(PelsPrefsKeys.Session.LAST_ACTIVE_MS)
        PelsLoginSessionStore.clear()
    }

    companion object {
        @Volatile
        private var instance: PelsSessionTimeoutHandler? = null

        fun getInstance(context: Context): PelsSessionTimeoutHandler =
            instance ?: synchronized(this) {
                instance ?: PelsSessionTimeoutHandler(context.applicationContext).also { instance = it }
            }
    }
}
