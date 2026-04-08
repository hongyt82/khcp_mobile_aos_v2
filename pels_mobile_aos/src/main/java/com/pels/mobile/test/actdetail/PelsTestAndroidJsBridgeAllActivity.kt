package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.webkit.WebSettings
import com.pels.mobile.R
import com.pels.mobile.utils.config.PelsAppLog
import com.pels.mobile.utils.config.PelsLogTags
import com.pels.mobile.databinding.ActivityTestWebviewBridgeBinding
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.views.webview.PelsWebView
import com.pels.mobile.views.webview.PelsWebViewBridgeHandler
import com.pels.mobile.views.webview.PelsWebViewConfig
import com.pels.mobile.views.webview.PelsWebViewJsCallbacks
import com.pels.mobile.views.webview.PelsWebViewJsonUtils
import com.pels.mobile.views.webview.PelsWebViewListener
import org.json.JSONObject

/**
 * Android JS Bridge ALL 테스트용 Activity.
 *
 * - HTML: assets/test_pels_android_js_bridge_all.html
 * - JS:   pels_android_js_bridge_all.js
 */
class PelsTestAndroidJsBridgeAllActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestWebviewBridgeBinding
    private lateinit var webView: PelsWebView

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestWebviewBridgeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupTestToolbar(binding.toolbar, getString(R.string.test_android_js_bridge_all_title))
        binding.tvDescription.text = getString(R.string.test_android_js_bridge_all_description)

        webView = binding.webView
        webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE

        webView.setListener(object : PelsWebViewListener {
            override fun onPageStarted(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "AndroidJsBridgeAll onPageStarted url=$url")
            }

            override fun onPageFinished(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "AndroidJsBridgeAll onPageFinished url=$url")
            }

            override fun onReceivedError(description: String?, failingUrl: String?) {
                PelsAppLog.d(
                    PelsLogTags.WEB_VIEW,
                    "AndroidJsBridgeAll onReceivedError desc=$description url=$failingUrl"
                )
            }

            override fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {
                PelsAppLog.d(
                    PelsLogTags.WEB_VIEW,
                    "AndroidJsBridgeAll onReceivedHttpError code=$statusCode desc=$description url=$url"
                )
            }
        })

        webView.setJavascriptBridgeListener(
            PelsWebViewBridgeHandler(
                object : PelsWebViewBridgeHandler.Listener {
                    override fun onShowNativeAlert(message: String?, rawPayload: String?) {
                        if (message.isNullOrBlank()) return
                        val obj = try {
                            JSONObject(message)
                        } catch (e: Exception) {
                            null
                        } ?: return
                        val type = obj.optString("type", "")
                        val pagesJson = obj.optJSONArray("item_page")
                        val pages = mutableListOf<Int>()
                        if (pagesJson != null) {
                            for (i in 0 until pagesJson.length()) pages += pagesJson.optInt(i)
                        }

                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "AndroidJsBridgeAll onShowNativeAlert pages element=${pagesJson[0]} pagesJsonType=$type payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )

                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "AndroidJsBridgeAll onShowNativeAlert message=$message payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                        runOnUiThread {
                            handleShowNativeAlert(rawPayload)
                            sendBridgeAck(
                                method = PelsWebViewConfig.METHOD_SHOW_NATIVE_ALERT,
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
                            "AndroidJsBridgeAll onShowNativeInput field=$field valuePreview=${
                                value?.take(
                                    50
                                )
                            } payload=${rawPayload?.take(200)}"
                        )
                        runOnUiThread {
                            handleShowNativeInput(webView, rawPayload)
                            sendBridgeAck(
                                method = PelsWebViewConfig.METHOD_SHOW_NATIVE_INPUT,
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
                            "AndroidJsBridgeAll onCallNativeApi endpoint=$endpoint method=$method params=$params payload=${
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
                                method = PelsWebViewConfig.METHOD_CALL_NATIVE_API,
                                requestId = PelsWebViewJsCallbacks.extractRequestId(rawPayload),
                                status = "OK",
                                detail = detail
                            )
                        }
                    }
                }
            )
        )

        // ALL 테스트용 HTML 로드
        webView.loadUrl("file:///android_asset/test_pels_android_js_bridge_all.html")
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
                "AndroidJsBridgeAll.handleShowNativeInput: field is blank, skip"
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
            query.ifEmpty { "-" }
        )
        PelsAppAlertDialog.showJsAlert(
            context = this,
            message = message,
            onConfirm = {},
            cancelable = true
        )
    }
}

