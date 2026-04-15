package com.pels.mobile.views.webview

import com.pels.mobile.BuildConfig
import com.pels.mobile.utils.config.PelsGlobalConfig.BASE_WEBVIEW_URL_DEBUG
import com.pels.mobile.utils.config.PelsGlobalConfig.BASE_WEBVIEW_URL_RELEASE

/**
 * WebView 기반 화면에서 공용으로 사용하는 설정/엔드포인트.
 *
 * Debug/Release 빌드에 따라 URL을 분기할 수 있도록 공용화한다.
 *
 * 화면에서는 URL 상수를 직접 들고 있지 않고, 여기의 값을 통해 로드한다.
 */
object PelsWebViewConfig {

    /** WebView JavaScript 브릿지 이름 (window.<bridgeName>.postMessage) */
    const val JS_BRIDGE_NAME: String = "PelsAndroidBridge"

    /**
     * Web → Android JS Bridge method 상수.
     *
     * - Web / Android 양쪽에서 동일한 문자열을 사용해야 하므로
     *   이곳에서 한 번만 정의하고 코드에서는 상수만 참조한다.
     */
    const val METHOD_SHOW_NATIVE_ALERT: String = "SHOW_NATIVE_ALERT"
    const val METHOD_SHOW_NATIVE_INPUT: String = "SHOW_NATIVE_INPUT"
    const val METHOD_CALL_NATIVE_API: String = "CALL_NATIVE_API"

    /**
     * 공통 Root URL (호스트 기준).
     *
     * - Debug / Release 에 따라 다른 호스트로 전환할 수 있도록 분리한다.
     * - 각 메뉴별 엔드포인트는 이 BASE_URL 을 기준으로 subpath 를 조합해 사용한다.
     */

    val BASE_URL: String
        get() = if (BuildConfig.DEBUG) BASE_WEBVIEW_URL_DEBUG else BASE_WEBVIEW_URL_RELEASE

}

