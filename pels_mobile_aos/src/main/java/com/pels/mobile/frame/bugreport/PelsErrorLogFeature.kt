package com.pels.mobile.frame.bugreport

import android.app.Application
import com.pels.mobile.frame.preferences.PelsPrefsKeys
import com.pels.mobile.frame.preferences.PelsSharedPrefsProvider

/**
 * 앱 내부 에러 로그(PelsAppLog.e) 파일 누적 기능.
 *
 * 요구사항:
 * - 응급 Activity에서 활성화했을 때만 수집
 * - 에러 로그만 수집
 * - 누적 용량이 100MB 초과 시 자동 삭제(스토어에서 처리)
 */
object PelsErrorLogFeature {

    fun isEnabled(app: Application): Boolean {
        val prefs = PelsSharedPrefsProvider.Companion.getInstance(app).getAppTyped()
        return prefs.getBoolean(PelsPrefsKeys.App.BUG_REPORT_ERROR_LOG_ENABLED, false)
    }

    fun setEnabled(app: Application, enabled: Boolean) {
        PelsSharedPrefsProvider.Companion.getInstance(app).getAppTyped()
            .putBoolean(PelsPrefsKeys.App.BUG_REPORT_ERROR_LOG_ENABLED, enabled)
    }

    fun tryCapture(app: Application, tag: String, msg: String, tr: Throwable?) {
        if (!isEnabled(app)) return
        PelsErrorLogStore.appendError(app, tag, msg, tr)
    }
}

