package com.pels.mobile.views.webview.jsdialog

import android.content.Context
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebView
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog

/**
 * `PelsAppAlertDialog` 를 사용해 WebView 의 JS alert/confirm/prompt 를 처리하는 공용 핸들러.
 *
 * - Fragment/Activity 어디서든 Context 하나만 넘겨서 재사용 가능하다.
 */
class PelsWebViewAppAlertJsDialogHandler(
    private val context: Context
) : PelsWebViewJsDialogHandler {

    override fun onJsAlert(
        view: WebView,
        url: String?,
        message: String?,
        result: JsResult
    ): Boolean {
        PelsAppAlertDialog.showJsAlert(
            context = context,
            message = message.orEmpty(),
            onConfirm = { result.confirm() },
            cancelable = false
        )
        return true
    }

    override fun onJsConfirm(
        view: WebView,
        url: String?,
        message: String?,
        result: JsResult
    ): Boolean {
        PelsAppAlertDialog.showJsConfirm(
            context = context,
            message = message.orEmpty(),
            onConfirm = { result.confirm() },
            onCancel = { result.cancel() },
            cancelable = false
        )
        return true
    }

    override fun onJsPrompt(
        view: WebView,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult
    ): Boolean {
        PelsAppAlertDialog.showTextInput(
            context = context,
            message = message.orEmpty(),
            defaultValue = defaultValue.orEmpty(),
            onPositive = { input -> result.confirm(input) },
            onNegative = { result.cancel() },
            cancelable = false
        )
        return true
    }
}

