package com.pels.mobile.views.webview

import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import com.pels.mobile.views.webview.jsdialog.PelsWebViewJsDialogHandler

/**
 * PelsWebView 전용 WebChromeClient 구현체.
 *
 * - JS 기본 다이얼로그(alert/confirm/prompt)를 공용/커스텀 핸들러로 처리한다.
 * - 필요 시 콘솔 로그, file chooser 등 확장 포인트를 여기에 추가한다.
 */
class PelsWebViewChromeClient(
    private val jsDialogHandlerProvider: () -> PelsWebViewJsDialogHandler?,
    private val defaultJsDialogHandler: PelsWebViewJsDialogHandler
) : WebChromeClient() {

    override fun onJsAlert(
        view: WebView?,
        url: String?,
        message: String?,
        result: JsResult
    ): Boolean {
        val v = view ?: return false
        val handler = jsDialogHandlerProvider() ?: defaultJsDialogHandler
        return handler.onJsAlert(v, url, message, result)
    }

    override fun onJsConfirm(
        view: WebView?,
        url: String?,
        message: String?,
        result: JsResult
    ): Boolean {
        val v = view ?: return false
        val handler = jsDialogHandlerProvider() ?: defaultJsDialogHandler
        return handler.onJsConfirm(v, url, message, result)
    }

    override fun onJsPrompt(
        view: WebView?,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult
    ): Boolean {
        val v = view ?: return false
        val handler = jsDialogHandlerProvider() ?: defaultJsDialogHandler
        return handler.onJsPrompt(v, url, message, defaultValue, result)
    }
}

