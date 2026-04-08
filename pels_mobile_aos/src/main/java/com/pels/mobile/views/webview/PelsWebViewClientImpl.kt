package com.pels.mobile.views.webview

import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.pels.mobile.utils.config.PelsAppLog
import com.pels.mobile.utils.config.PelsLogTags

/**
 * PelsWebView 전용 WebViewClient 구현체.
 *
 * - page started/finished 이벤트를 Listener로 전달
 * - 네트워크 에러/HTTP 에러(메인 프레임 4xx/5xx)를 Listener로 전달
 */
class PelsWebViewClientImpl(
    private val getUiListener: () -> PelsWebViewListener?,
    private val getListener: () -> PelsWebViewListener?
) : WebViewClient() {

    /**
     * 현재 앱 서비스 내에서 \"내부 URL\"로 인정할 호스트인지 여부를 판단한다.
     *
     * - 기준: [PelsWebViewConfig.BASE_URL] 의 host 와 일치하면 내부로 간주
     * - 그 외 host 는 외부 URL 로 간주하여 WebView 가 직접 로드하지 않도록 막는다.
     */
    private fun isInternalUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val targetHost = try {
            Uri.parse(url).host
        } catch (_: Exception) {
            null
        } ?: return false

        val baseHost = try {
            Uri.parse(PelsWebViewConfig.BASE_URL).host
        } catch (_: Exception) {
            null
        } ?: return false

        return targetHost.equals(baseHost, ignoreCase = true)
    }

    private fun shouldOverride(url: String?): Boolean {
        val internal = isInternalUrl(url)
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "shouldOverrideUrlLoading url=$url internal=$internal"
        )
        // 내부 URL: WebView 가 그대로 로드(false), 외부 URL: 호스트 쪽에서 처리(true)
        return !internal
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
        return shouldOverride(url)
    }

    override fun shouldOverrideUrlLoading(
        view: WebView?,
        request: WebResourceRequest?
    ): Boolean {
        return shouldOverride(request?.url?.toString())
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "onPageStarted url=$url")
        getUiListener()?.onPageStarted(url.orEmpty())
        getListener()?.onPageStarted(url.orEmpty())
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "onPageFinished url=$url")
        getUiListener()?.onPageFinished(url.orEmpty())
        getListener()?.onPageFinished(url.orEmpty())
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onReceivedError(
        view: WebView?,
        errorCode: Int,
        description: String?,
        failingUrl: String?
    ) {
        super.onReceivedError(view, errorCode, description, failingUrl)
        PelsAppLog.e(
            PelsLogTags.WEB_VIEW,
            "onReceivedError code=$errorCode desc=$description url=$failingUrl"
        )
        getUiListener()?.onReceivedError(description, failingUrl)
        getListener()?.onReceivedError(description, failingUrl)
    }

    override fun onReceivedHttpError(
        view: WebView?,
        request: WebResourceRequest?,
        errorResponse: WebResourceResponse?
    ) {
        super.onReceivedHttpError(view, request, errorResponse)
        if (request?.isForMainFrame == true) {
            val code = errorResponse?.statusCode ?: -1
            if (code in 400..599) {
                PelsAppLog.e(
                    PelsLogTags.WEB_VIEW,
                    "onReceivedHttpError code=$code reason=${errorResponse?.reasonPhrase} url=${request.url}"
                )
                getUiListener()?.onReceivedHttpError(
                    code,
                    errorResponse?.reasonPhrase,
                    request.url?.toString()
                )
                getListener()?.onReceivedHttpError(
                    code,
                    errorResponse?.reasonPhrase,
                    request.url?.toString()
                )
            }
        }
    }
}

