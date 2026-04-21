package com.pels.mobile.views.webview.jsbridge

import android.webkit.JavascriptInterface
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags

/**
 * Web → Android JavaScript 브릿지 구현체.
 *
 * Web 측에서 `window.${com.pels.mobile.views.webview.PelsWebViewConfig.JS_BRIDGE_NAME}.postMessage(method, payload)`로 호출하면
 * Android 쪽에서 [postMessage]로 수신한다.
 *
 * 향후 브릿지 함수가 늘어날 것을 고려해, WebView 본체에서 분리된 전용 클래스로 유지한다.
 */
class PelsWebViewJsBridge(
    private val dispatch: (method: String, payload: String?) -> Unit
) {

    @JavascriptInterface
    fun postMessage(method: String, payload: String?) {
        val preview = payload?.let {
            if (it.length > 200) it.substring(0, 200) + "..." else it
        }
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "JsBridge.postMessage method=$method payload=$preview"
        )
        dispatch(method, payload)
    }
}

