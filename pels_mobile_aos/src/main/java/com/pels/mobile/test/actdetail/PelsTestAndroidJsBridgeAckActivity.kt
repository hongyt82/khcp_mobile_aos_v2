package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.webkit.WebSettings
import com.pels.mobile.R
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.ActivityTestWebviewBridgeBinding
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.views.webview.PelsWebView
import com.pels.mobile.views.webview.PelsWebViewBridgeHandler
import com.pels.mobile.views.webview.PelsWebViewJsCallbacks
import com.pels.mobile.views.webview.PelsWebViewJsonUtils
import com.pels.mobile.views.webview.PelsWebViewListener
import org.json.JSONObject

/**
 * Android JS Bridge ACK 테스트용 Activity.
 *
 * - HTML: assets/test_pels_android_js_bridge_ack.html
 * - JS:   pels_android_js_bridge.js + pels_android_js_bridge_ack.js
 */
class PelsTestAndroidJsBridgeAckActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestWebviewBridgeBinding
    private lateinit var webView: PelsWebView

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestWebviewBridgeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupTestToolbar(binding.toolbar, getString(R.string.test_android_js_bridge_ack_title))
        binding.tvDescription.text = getString(R.string.test_android_js_bridge_ack_description)

        webView = binding.webView
        webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE

        webView.setListener(object : PelsWebViewListener {
            override fun onPageStarted(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "AndroidJsBridgeAck onPageStarted url=$url")
            }

            override fun onPageFinished(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "AndroidJsBridgeAck onPageFinished url=$url")
            }

            override fun onReceivedError(description: String?, failingUrl: String?) {
                PelsAppLog.d(
                    PelsLogTags.WEB_VIEW,
                    "AndroidJsBridgeAck onReceivedError desc=$description url=$failingUrl"
                )
            }

            override fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {
                PelsAppLog.d(
                    PelsLogTags.WEB_VIEW,
                    "AndroidJsBridgeAck onReceivedHttpError code=$statusCode desc=$description url=$url"
                )
            }
        })

        webView.setJavascriptBridgeListener(
            PelsWebViewBridgeHandler(
                object : PelsWebViewBridgeHandler.Listener {
                    override fun onShowNativeAlert(message: String?, rawPayload: String?) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "AndroidJsBridgeAck onShowNativeAlert message=$message payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                        runOnUiThread {
                            handleShowNativeAlert(rawPayload)
                            sendBridgeAck(
                                method = "SHOW_NATIVE_ALERT",
                                requestId = PelsWebViewJsCallbacks.extractRequestId(rawPayload),
                                status = "OK",
                                detail = null
                            )
                        }
                    }

                    override fun onShowNativeInput(
                        field: String?,
                        value: String?,
                        rawPayload: String?
                    ) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "AndroidJsBridgeAck onShowNativeInput field=$field valuePreview=${
                                value?.take(
                                    50
                                )
                            } payload=${rawPayload?.take(200)}"
                        )
                        runOnUiThread {
                            handleShowNativeInput(webView, rawPayload)
                            sendBridgeAck(
                                method = "SHOW_NATIVE_INPUT",
                                requestId = PelsWebViewJsCallbacks.extractRequestId(rawPayload),
                                status = "OK",
                                detail = JSONObject().apply {
                                    put("field", field ?: "")
                                }
                            )
                        }
                    }

                    override fun onCallNativeApi(
                        endpoint: String?,
                        method: String?,
                        params: Map<String, String>?,
                        rawPayload: String?
                    ) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "AndroidJsBridgeAck onCallNativeApi endpoint=$endpoint method=$method params=$params payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                        runOnUiThread {
                            handleCallNativeApi(rawPayload)
                            val detail = JSONObject().apply {
                                put("endpoint", endpoint ?: "")
                                put("method", method ?: "")
                            }
                            sendBridgeAck(
                                method = "CALL_NATIVE_API",
                                requestId = PelsWebViewJsCallbacks.extractRequestId(rawPayload),
                                status = "OK",
                                detail = detail
                            )
                        }
                    }
                }
            )
        )

        // ACK 테스트용 HTML 로드
        webView.loadUrl("file:///android_asset/test_pels_android_js_bridge_ack.html")
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun sendBridgeAck(
        method: String,
        requestId: String?,
        status: String,
        detail: JSONObject?
    ) {
        PelsWebViewJsCallbacks.sendBridgeAck(
            webView = webView,
            method = method,
            requestId = requestId,
            status = status,
            detail = detail
        )
    }

    private fun handleShowNativeAlert(payload: String?) {
        val message = PelsWebViewJsonUtils.parseAlertMessage(payload)
            ?: getString(R.string.test_webview_bridge_alert_default)

        PelsAppAlertDialog.showJsAlert(
            context = this,
            message = message,
            onConfirm = {},
            cancelable = true
        )
    }

    private fun handleShowNativeInput(webView: PelsWebView, payload: String?) {
        val (field, current) = PelsWebViewJsonUtils.parseInputFieldAndValue(payload)
        if (field.isBlank()) {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "AndroidJsBridgeAck.handleShowNativeInput: field is blank, skip"
            )
            return
        }

        PelsAppAlertDialog.showTextInput(
            context = this,
            message = getString(R.string.test_webview_bridge_input_message, field),
            defaultValue = current,
            onPositive = { value ->
                PelsWebViewJsCallbacks.sendInputResult(webView, field, value)
            },
            onNegative = {},
            cancelable = true
        )
    }

    private fun handleCallNativeApi(payload: String?) {
        val api = PelsWebViewJsonUtils.parseApiPayload(payload) ?: return
        val endpoint = api.endpoint
        val method = api.method ?: "GET"
        val paramsObj = api.params

        val query = PelsWebViewJsonUtils.buildQueryFromParams(paramsObj)
        val message = getString(
            R.string.test_webview_bridge_api_message,
            method,
            endpoint,
            if (query.isNotEmpty()) query else "-"
        )
        PelsAppAlertDialog.showJsAlert(
            context = this,
            message = message,
            onConfirm = {},
            cancelable = true
        )

        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "AndroidJsBridgeAck.handleCallNativeApi: method=$method endpoint=$endpoint query=$query"
        )
    }
}

