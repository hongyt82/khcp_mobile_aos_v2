package com.pels.mobile.views.webview.jsdialog

import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebView

/**
 * Web 페이지에서 호출하는 기본 JS 다이얼로그(alert/confirm/prompt)를 처리하는 핸들러.
 *
 * - 처리했으면 true 반환 (WebView 기본 처리 차단)
 * - 처리하지 않으면 false 반환 (WebView 기본 처리로 위임)
 *
 * 앱 기본 구현은 [com.pels.mobile.views.webview.PelsWebViewDefaultJsDialogHandler]에서 제공한다.
 */
interface PelsWebViewJsDialogHandler {

    fun onJsAlert(view: WebView, url: String?, message: String?, result: JsResult): Boolean

    fun onJsConfirm(view: WebView, url: String?, message: String?, result: JsResult): Boolean

    fun onJsPrompt(
        view: WebView,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult
    ): Boolean
}

