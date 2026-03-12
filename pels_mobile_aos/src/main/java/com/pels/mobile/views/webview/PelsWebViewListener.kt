package com.pels.mobile.views.webview

/**
 * WebView 페이지 이벤트/에러 콜백.
 *
 * 화면(Fragment/Activity)에서 필요 시 구현하여 [PelsWebView.setListener]로 주입한다.
 *
 * - 공용 UI 프레임(로딩/에러/재시도) 처리는 [PelsWebView.bindCommonFrame]에서 별도로 수행된다.
 * - HTTP 에러는 메인 프레임 4xx/5xx 에 대해서만 콜백된다. (구현: [PelsWebViewClientImpl])
 */
interface PelsWebViewListener {
    fun onPageStarted(url: String) {}
    fun onPageFinished(url: String) {}
    fun onReceivedError(description: String?, failingUrl: String?) {}
    fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {}
}

