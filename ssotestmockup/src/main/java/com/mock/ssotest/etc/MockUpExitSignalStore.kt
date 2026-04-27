package com.mock.ssotest.etc

import android.content.Context

/**
 * 특정 시점에 종료 처리(clear)가 발생한다"는 전제를 위한 MockUp 시그널 저장소.
 *
 * - 실제로는 로그아웃/세션만료/보안정책 같은 명확한 조건이 있어야 하지만,
 *   현재는 조건이 없으므로 토글 기반으로 동작 시점을 흉내낸다.
 * - 현재의 사항은 사용할지 말지는 상황에 따라 유동변경이라는 부분을 전제로 한다.
 *
 */
object MockUpExitSignalStore {
    private const val PREF_NAME = "mock_exit_signal_store"
    private const val KEY_CLEAR_ON_DESTROY = "clearOnDestroy"

    fun isClearOnDestroyEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_CLEAR_ON_DESTROY, false)
    }

    fun setClearOnDestroyEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CLEAR_ON_DESTROY, enabled)
            .apply()
    }

    fun toggleClearOnDestroy(context: Context): Boolean {
        val next = !isClearOnDestroyEnabled(context)
        setClearOnDestroyEnabled(context, next)
        return next
    }
}