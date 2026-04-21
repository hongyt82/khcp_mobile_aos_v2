package com.pels.mobile.views.webview

import android.webkit.WebView
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import org.json.JSONObject

/**
 * WebView ↔ Web(JavaScript) 간 공통 콜백(JS 함수 호출) 유틸.
 *
 * - WebView.evaluateJavascript 로 호출해야 하는 공통 JS 함수를
 *   Activity/Fragment 에서 직접 문자열로 만들지 않고, 이 유틸로 모아 관리한다.
 */
object PelsWebViewJsCallbacks {

    /**
     * Android → Web 입력 결과 전달.
     *
     * JS 규약:
     *   window.PelsNative.onInputResult(field, value)
     */
    fun sendInputResult(webView: WebView, field: String, value: String) {
        val js = """
            (function() {
              try {
                if (window.PelsNative && window.PelsNative.onInputResult) {
                  window.PelsNative.onInputResult(
                    ${JSONObject.quote(field)},
                    ${JSONObject.quote(value)}
                  );
                }
              } catch (e) {}
            })();
        """.trimIndent()

        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "PelsWebViewJsCallbacks.sendInputResult field=$field valuePreview=${value.take(50)}"
        )
        webView.evaluateJavascript(js, null)
    }

    /**
     * Web → Android payload(raw JSON 문자열) 에서 requestId 추출.
     *
     * - ACK/Promise 브리지에서 공통으로 사용.
     * - payload 가 null 이거나 파싱 실패 시 null 반환.
     */
    fun extractRequestId(rawPayload: String?): String? =
        try {
            rawPayload?.let { JSONObject(it).optString("requestId", null) }
        } catch (_: Exception) {
            null
        }

    /**
     * Android → Web API 결과 전달.
     *
     * JS 규약(선택 사항):
     *   window.PelsNative.onApiResult(endpoint, status, bodyJson)
     *
     * @param bodyJson JSON 문자열 또는 null
     */
    fun sendApiResult(webView: WebView, endpoint: String, status: String, bodyJson: String?) {
        val safeBody = bodyJson ?: "null"
        val js = """
            (function() {
              try {
                if (window.PelsNative && window.PelsNative.onApiResult) {
                  window.PelsNative.onApiResult(
                    ${JSONObject.quote(endpoint)},
                    ${JSONObject.quote(status)},
                    $safeBody
                  );
                }
              } catch (e) {}
            })();
        """.trimIndent()

        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "PelsWebViewJsCallbacks.sendApiResult endpoint=$endpoint status=$status bodyPreview=${
                safeBody.take(
                    80
                )
            }"
        )
        webView.evaluateJavascript(js, null)
    }

    /**
     * Android → Web ACK 전달.
     *
     * JS 규약:
     *   window.PelsNative.onBridgeAck(method, requestId, status, detailJson)
     */
    fun sendBridgeAck(
        webView: WebView,
        method: String,
        requestId: String?,
        status: String,
        detail: JSONObject?
    ) {
        val detailJson = detail?.toString() ?: "null"
        val js = """
            (function() {
              try {
                if (window.PelsNative && window.PelsNative.onBridgeAck) {
                  window.PelsNative.onBridgeAck(
                    ${JSONObject.quote(method)},
                    ${JSONObject.quote(requestId ?: "")},
                    ${JSONObject.quote(status)},
                    $detailJson
                  );
                }
              } catch (e) {
              }
            })();
        """.trimIndent()

        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "PelsWebViewJsCallbacks.sendBridgeAck method=$method requestId=$requestId status=$status detail=$detailJson"
        )
        webView.evaluateJavascript(js, null)
    }
}

