package com.pels.mobile.views.webview

import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebView
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.views.webview.jsdialog.PelsWebViewJsDialogHandler

/**
 * JS 기본 다이얼로그(alert/confirm/prompt) 앱 공용 기본 구현.
 *
 * 네이티브 AlertDialog로 표시하고 JsResult/JsPromptResult를 confirm/cancel 한다.
 */
class PelsWebViewDefaultJsDialogHandler : PelsWebViewJsDialogHandler {

    override fun onJsAlert(
        view: WebView,
        url: String?,
        message: String?,
        result: JsResult
    ): Boolean {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "onJsAlert url=$url message=$message")
        AlertDialog.Builder(view.context)
            .setMessage(message.orEmpty())
            .setCancelable(false)
            .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
            .setOnCancelListener { result.cancel() }
            .show()
        return true
    }

    override fun onJsConfirm(
        view: WebView,
        url: String?,
        message: String?,
        result: JsResult
    ): Boolean {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "onJsConfirm url=$url message=$message")
        AlertDialog.Builder(view.context)
            .setMessage(message.orEmpty())
            .setCancelable(false)
            .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
            .setNegativeButton(android.R.string.cancel) { _, _ -> result.cancel() }
            .setOnCancelListener { result.cancel() }
            .show()
        return true
    }

    override fun onJsPrompt(
        view: WebView,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult
    ): Boolean {
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "onJsPrompt url=$url message=$message default=$defaultValue"
        )
        val input = EditText(view.context).apply { setText(defaultValue.orEmpty()) }
        AlertDialog.Builder(view.context)
            .setMessage(message.orEmpty())
            .setView(input)
            .setCancelable(false)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                result.confirm(
                    input.text?.toString().orEmpty()
                )
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> result.cancel() }
            .setOnCancelListener { result.cancel() }
            .show()
        return true
    }
}

