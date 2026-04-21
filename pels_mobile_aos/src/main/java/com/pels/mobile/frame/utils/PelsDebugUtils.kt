package com.pels.mobile.frame.utils

import android.content.Context
import android.content.pm.ApplicationInfo

/**
 * 디버그 빌드 여부 등 빌드/실행 환경 관련 유틸.
 * 전역적으로 [isDebuggable] 등을 사용할 때 이 클래스를 사용한다.
 */
object PelsDebugUtils {

    /**
     * 현재 앱이 디버그 빌드(debuggable)로 설치되어 있는지 여부.
     * ApplicationInfo.FLAG_DEBUGGABLE 기준. Release 빌드에서는 false.
     */
    @JvmStatic
    fun isDebuggable(context: Context): Boolean {
        return (context.applicationContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
}
