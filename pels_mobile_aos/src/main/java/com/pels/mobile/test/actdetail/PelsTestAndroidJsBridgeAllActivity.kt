package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.webkit.WebSettings
import com.pels.mobile.R
import com.pels.mobile.config.PelsAppLog
import com.pels.mobile.config.PelsLogTags
import com.pels.mobile.databinding.ActivityTestWebviewBridgeBinding
import com.pels.mobile.dialogs.alerts.PelsAppAlertDialog
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.views.webview.PelsWebView
import com.pels.mobile.views.webview.PelsWebViewBridgeHandler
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

    private fun handleShowNativeAlert(payload: String?) {
        val message = try {
            payload?.let { JSONObject(it).optString("message") }
        } catch (_: Exception) {
            null
        } ?: getString(R.string.test_webview_bridge_alert_default)

        PelsAppAlertDialog.showJsAlert(
            context = this,
            message = message,
            onConfirm = {},
            cancelable = true
        )
    }

    private fun handleShowNativeInput(webView: PelsWebView, payload: String?) {
        val json = try {
            payload?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        }
        val field = json?.optString("field").orEmpty()
        val current = json?.optString("value").orEmpty()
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
                val js = """
                    (function() {
                      try {
                        if (window.PelsNative && window.PelsNative.onInputResult) {
                          window.PelsNative.onInputResult(${JSONObject.quote(field)}, ${
                    JSONObject.quote(
                        value
                    )
                });
                        }
                      } catch (e) {}
                    })();
                """.trimIndent()
                webView.evaluateJavascript(js, null)
            },
            onNegative = {},
            cancelable = true
        )
    }

    private fun handleCallNativeApi(payload: String?) {
        val json = try {
            payload?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        }
        if (json == null) {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "AndroidJsBridgeAll.handleCallNativeApi: invalid payload"
            )
            return
        }

        val endpoint = json.optString("endpoint")
        val method = json.optString("method", "GET")
        val paramsObj = json.optJSONObject("params")

        val queryBuilder = StringBuilder()
        paramsObj?.let { obj ->
            val names = obj.keys()
            var first = true
            while (names.hasNext()) {
                val key = names.next()
                val value = obj.optString(key)
                if (!first) queryBuilder.append("&") else first = false
                queryBuilder.append(key).append("=").append(value)
            }
        }
        val query = queryBuilder.toString()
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
    }
}

