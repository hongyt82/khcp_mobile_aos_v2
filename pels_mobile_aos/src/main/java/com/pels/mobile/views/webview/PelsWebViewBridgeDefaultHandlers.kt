package com.pels.mobile.views.webview

import androidx.fragment.app.Fragment
import com.pels.mobile.R
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import org.json.JSONObject

/**
 * CommonFragmentWebViewContainer (메뉴 WebView)에서 JSBridge 이벤트를 받았을 때의 기본 처리 모음.
 *
 * 목적:
 * - `PelsMainFragmentRegistry` 에서 미리 훅을 연결해두되, 로직이 과도하게 길어지지 않게 공용화.
 * - Web → Android → Web(콜백) 흐름을 기본 제공하여, 웹 규약 변경/추가 시 확장 지점을 확보.
 *
 * 주의:
 * - 이 핸들러는 UI(다이얼로그) 표시를 포함하므로, Fragment가 attach 된 이후 호출되는 것을 전제로 한다.
 * - WebView 인스턴스는 Fragment root 에서 `@id/webView` 를 찾아 사용한다.
 */
object PelsWebViewBridgeDefaultHandlers {

    private fun findWebView(fragment: Fragment): PelsWebView? =
        fragment.view?.findViewById(R.id.webView)

    /**
     * UI 상에서 문제 없게 UI Thread 로 처리부 모두 Wrapping 합니다.
     */
    private fun runOnUiThread(fragment: Fragment, block: () -> Unit) {
        val activity = fragment.activity ?: return
        activity.runOnUiThread {
            // Fragment 가 detach 된 경우 UI 작업을 생략
            if (!fragment.isAdded) return@runOnUiThread
            block()
        }
    }

    /**
     * 현재의 ACK 함수는 각 웹으로부터 전달받은 사항에 대하여 전달을 받았다는 사항의 필수
     * 응답부이다. 현재의 사항은 웹과 앱 공통이다. 웹에서 전달을 줄때도 전달주고 앱에서 응닶을 받거나
     * 전달을 주고 나서도 반드시 넣어서 처리한다. 하단의 각 처리부들 참조
     */
    private fun sendAck(
        webView: PelsWebView?,
        method: String,
        rawPayload: String?,
        status: String,
        detail: JSONObject? = null
    ) {
        if (webView == null) return
        PelsWebViewJsCallbacks.sendBridgeAck(
            webView = webView,
            method = method,
            requestId = PelsWebViewJsCallbacks.extractRequestId(rawPayload),
            status = status,
            detail = detail
        )
    }

    /**
     * Alert 관련 처리 유형 (웹 => 앱)
     */
    fun handleShowNativeAlert(
        fragment: Fragment,
        method: String,
        message: String?,
        rawPayload: String?,
        isShowAlert: Boolean?
    ) {
        if (isShowAlert == true) {
            runOnUiThread(fragment) {
                val context = fragment.context ?: return@runOnUiThread
                val webView = findWebView(fragment)
                val text = message ?: context.getString(R.string.test_webview_bridge_alert_default)
                // JS alert 에 가까운 단순 확인 다이얼로그
                PelsAppAlertDialog.showJsAlert(
                    context = context,
                    message = text,
                    onConfirm = {
                        runOnUiThread(fragment) {
                            sendAck(
                                webView = findWebView(fragment),
                                method = method,
                                rawPayload = rawPayload,
                                status = "OK",
                                detail = null
                            )
                        }
                    },
                    cancelable = true
                )
            }
        } else {
            runOnUiThread(fragment) {
                sendAck(
                    webView = findWebView(fragment),
                    method = method,
                    rawPayload = rawPayload,
                    status = "OK",
                    detail = null
                )
            }
        }
    }

    /**
     * Input 형식 관련 유형 (앱 => 웹)
     */
    fun handleShowNativeInput(
        fragment: Fragment,
        method: String,
        field: String?,
        value: String?,
        rawPayload: String?
    ) {
        runOnUiThread(fragment) {
            val context = fragment.context ?: return@runOnUiThread
            val webView = findWebView(fragment) ?: return@runOnUiThread

            val safeField = field.orEmpty()
            val defaultValue = value.orEmpty()
            val message = context.getString(R.string.test_webview_bridge_input_message, safeField)

            // 입력을 받아 Web 쪽으로 onInputResult 콜백 전달
            PelsAppAlertDialog.showTextInput(
                context = context,
                message = message,
                defaultValue = defaultValue,
                onPositive = { input ->
                    runOnUiThread(fragment) {
                        val liveWebView = findWebView(fragment) ?: return@runOnUiThread
                        PelsWebViewJsCallbacks.sendInputResult(liveWebView, safeField, input)
                        sendAck(
                            webView = liveWebView,
                            method = method,
                            rawPayload = rawPayload,
                            status = "OK",
                            detail = JSONObject().apply {
                                put("field", safeField)
                                put("value", input)
                            }
                        )
                    }
                },
                onNegative = {
                    runOnUiThread(fragment) {
                        sendAck(
                            webView = findWebView(fragment),
                            method = method,
                            rawPayload = rawPayload,
                            status = "FAIL",
                            detail = JSONObject().apply {
                                put("reason", "CANCELLED")
                            }
                        )
                    }
                },
                cancelable = true
            )
        }
    }

    /**
     * API 형태의 처리 유형 (웹 => 앱)
     */
    fun handleCallNativeApi(
        fragment: Fragment,
        endpoint: String?,
        method: String?,
        params: Map<String, String>?,
        rawPayload: String?
    ) {
        runOnUiThread(fragment) {
            val context = fragment.context ?: return@runOnUiThread
            val webView = findWebView(fragment) ?: return@runOnUiThread

            val safeEndpoint = endpoint.orEmpty()
            val safeMethod = method ?: "GET"

            // params → query string(가시화)
            val query = if (params.isNullOrEmpty()) {
                ""
            } else {
                params.entries.joinToString("&") { "${it.key}=${it.value}" }
            }

            // 기본 동작: “Native 가 요청을 받았다”는 것을 사용자에게 보여주고,
            // Web 쪽에 onApiResult 로 에코 응답을 전달한다.
            val message = context.getString(
                R.string.test_webview_bridge_api_message,
                safeMethod,
                safeEndpoint,
                query
            )

            PelsAppAlertDialog.showJsAlert(
                context = context,
                message = message,
                onConfirm = {},
                cancelable = true
            )

            val body = JSONObject().apply {
                put("ok", true)
                put("echoEndpoint", safeEndpoint)
                put("echoMethod", safeMethod)
                put("echoParams", JSONObject(params ?: emptyMap<String, String>()))
            }.toString()

            PelsWebViewJsCallbacks.sendApiResult(
                webView = webView,
                endpoint = safeEndpoint,
                status = "OK",
                bodyJson = body
            )

            sendAck(
                webView = webView,
                method = PelsWebViewConfig.METHOD_CALL_NATIVE_API,
                rawPayload = rawPayload,
                status = "OK",
                detail = JSONObject().apply {
                    put("endpoint", safeEndpoint)
                    put("method", safeMethod)
                }
            )
        }
    }
}

