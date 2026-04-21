package com.pels.mobile.frame.config

import android.app.Application
import android.content.Context
import com.pels.mobile.frame.utils.PelsDebugUtils
import com.pels.mobile.frame.bugreport.PelsErrorLogFeature
import android.util.Log as AndroidLog

/**
 * 디버그 빌드에서만 로그를 출력하는 전역 로깅 유틸.
 * Release 빌드에서는 로그 호출이 무시되어 성능·보안에 유리하다.
 *
 * [init]을 Application.onCreate()에서 한 번 호출해야 한다. (AppX에서 호출)
 * 사용: AppLog.d(LogTags.XXX, "message")
 */
object PelsAppLog {

    @Volatile
    private var debugEnabled: Boolean = false

    @Volatile
    private var appContext: Context? = null

    /**
     * Application 시작 시 한 번 호출. 디버그 가능 여부를 [DebugUtils.isDebuggable]로 설정한다.
     */
    @JvmStatic
    fun init(context: Context) {
        appContext = context.applicationContext
        debugEnabled = PelsDebugUtils.isDebuggable(context)
    }

    private val enabled: Boolean
        get() = debugEnabled

    fun v(tag: String, msg: String) {
        if (enabled) AndroidLog.v(tag, msg)
    }

    fun d(tag: String, msg: String) {
        if (enabled) AndroidLog.d(tag, msg)
    }

    fun i(tag: String, msg: String) {
        if (enabled) AndroidLog.i(tag, msg)
    }

    fun w(tag: String, msg: String) {
        if (enabled) AndroidLog.w(tag, msg)
    }

    fun w(tag: String, msg: String, tr: Throwable?) {
        if (enabled) AndroidLog.w(tag, msg, tr)
    }

    fun e(tag: String, msg: String) {
        captureError(tag, msg, null)
        if (enabled) AndroidLog.e(tag, msg)
    }

    fun e(tag: String, msg: String, tr: Throwable?) {
        captureError(tag, msg, tr)
        if (enabled) AndroidLog.e(tag, msg, tr)
    }

    /**
     * Logcat 출력과 별개로, 에러 로그를 파일 누적 저장한다.
     * (필요 시 android.util.Log.e(...) 호출부에서도 같이 호출하여 파일 저장 범위를 확장한다.)
     */
    fun captureError(tag: String, msg: String, tr: Throwable?) {
        (appContext as? Application)?.let { app ->
            PelsErrorLogFeature.tryCapture(app, tag, msg, tr)
        }
    }
}
