package com.pels.mobile.views.webview

import android.os.Handler
import android.os.Looper
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import org.json.JSONObject

/**
 * WebView JavaScript Bridge 에서 넘어오는 method/payload 를 공통으로 해석하고,
 * 화면(Fragment/Activity) 쪽에는 **콜백 인터페이스 형태로 전달**하는 헬퍼.
 *
 * - Web → Android 규약(method/payload JSON) 은 이 클래스에서 중앙 관리한다.
 * - 화면에서는 [Listener] 만 구현하면 되고, JSON 파싱·로그 등은 여기에서 처리한다.
 *
 * 현재 지원하는 method (PelsWebViewConfig 에 상수로 정의):
 * - [PelsWebViewConfig.METHOD_SHOW_NATIVE_ALERT] : 단순 Alert 요청
 * - [PelsWebViewConfig.METHOD_SHOW_NATIVE_INPUT] : 입력 요청 (field, value)
 * - [PelsWebViewConfig.METHOD_CALL_NATIVE_API]   : JSON 기반 API 호출 요청 (endpoint/method/params)
 *
 * 그 외 method 는 onUnknown 으로 전달된다.
 */
class PelsWebViewBridgeHandler(
    private val listener: Listener
) : PelsWebViewJavascriptBridgeListener {

    interface Listener {
        /** Alert 요청 */
        fun onShowNativeAlert(message: String?, rawPayload: String?) {}

        /** 입력 요청 (필드명 + 현재 값) */
        fun onShowNativeInput(field: String?, value: String?, rawPayload: String?) {}

        /** JSON 기반 API 호출 요청 */
        fun onCallNativeApi(
            endpoint: String?,
            method: String?,
            params: Map<String, String>?,
            rawPayload: String?
        ) {
        }

        /** 정의되지 않은 method */
        fun onUnknown(method: String, rawPayload: String?) {}
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onJavascriptMessage(method: String, payload: String?) {
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "BridgeHandler.onJavascriptMessage method=$method payload=${payload?.take(200)}"
        )

        // 1차 방어선: payload 가 올바른 JSON 객체인지 공통 유효성 검사.
        // - 비정상인 경우에는 바로 로그를 남기고, onUnknown 으로 넘겨 작업자가 원인 파악 가능하도록 한다.
        if (!PelsWebViewJsonUtils.isValidJsonObject(payload)) {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "BridgeHandler.onJavascriptMessage: invalid JSON payload, method=$method, payload=${
                    payload?.take(
                        200
                    )
                }"
            )
            mainHandler.post {
                listener.onUnknown(method, payload)
            }
            return
        }

        // WebView JSBridge 콜백은 WebView 전용 스레드에서 호출될 수 있으므로,
        // Listener 쪽에서는 항상 메인(UI) 스레드에서 동작하도록 보장한다.
        mainHandler.post {
            when (method) {
                PelsWebViewConfig.METHOD_SHOW_NATIVE_ALERT -> handleShowNativeAlert(payload)
                PelsWebViewConfig.METHOD_SHOW_NATIVE_INPUT -> handleShowNativeInput(payload)
                PelsWebViewConfig.METHOD_CALL_NATIVE_API -> handleCallNativeApi(payload)
                else -> listener.onUnknown(method, payload)
            }
        }
    }

    private fun handleShowNativeAlert(payload: String?) {
        val message = try {
            payload?.let { JSONObject(it).optString("message", null) }
        } catch (_: Exception) {
            null
        }
        listener.onShowNativeAlert(message, payload)
    }

    private fun handleShowNativeInput(payload: String?) {
        val json = try {
            payload?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        }
        val field = json?.optString("field", null)
        val value = json?.optString("value", null)
        listener.onShowNativeInput(field, value, payload)
    }

    private fun handleCallNativeApi(payload: String?) {
        val json = try {
            payload?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        } ?: run {
            listener.onCallNativeApi(null, null, null, payload)
            return
        }

        val endpoint = json.optString("endpoint", null)
        val method = json.optString("method", null)
        val paramsObj = json.optJSONObject("params")
        val paramsMap = paramsObj?.let { obj ->
            buildMap<String, String> {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optString(key, ""))
                }
            }
        }

        listener.onCallNativeApi(endpoint, method, paramsMap, payload)
    }
}

