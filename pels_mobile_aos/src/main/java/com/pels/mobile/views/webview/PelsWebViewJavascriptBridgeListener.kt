package com.pels.mobile.views.webview

/**
 * JavaScript → Android 브릿지 콜백.
 *
 * Web 측에서 `window.${PelsWebViewConfig.JS_BRIDGE_NAME}.postMessage(method, payload)` 형태로 호출하면
 * [onJavascriptMessage]로 전달된다.
 */
interface PelsWebViewJavascriptBridgeListener {
    fun onJavascriptMessage(method: String, payload: String?)
}

