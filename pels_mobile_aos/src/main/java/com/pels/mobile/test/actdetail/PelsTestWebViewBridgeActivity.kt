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
import com.pels.mobile.views.webview.PelsWebViewListener
import com.pels.mobile.views.webview.PelsWebViewBridgeHandler
import org.json.JSONObject

/**
 * JS Bridge ↔ Android 네이티브 간 **명시적인 규약**을 가진 예제 WebView 화면.
 *
 * - HTML 은 `assets/test_webview_bridge.html` 에 위치.
 * - Web → Android:
 *   - method: "SHOW_NATIVE_ALERT"  payload: `{ "message": "..." }`
 *   - method: "SHOW_NATIVE_INPUT"  payload: `{ "field": "name", "value": "..." }`
 * - Android → Web:
 *   - `webView.evaluateJavascript("window.PelsTestBridge.onNativeValue(...)")`
 */
class PelsTestWebViewBridgeActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestWebviewBridgeBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestWebviewBridgeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupTestToolbar(binding.toolbar, getString(R.string.test_webview_bridge_title))

        val webView: PelsWebView = binding.webView
        // 테스트에서는 확대/디버깅을 위해 기본 줌/디버그 옵션만 약간 조정
        webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE

        webView.setListener(object : PelsWebViewListener {
            override fun onPageStarted(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "TestBridge onPageStarted url=$url")
            }

            override fun onPageFinished(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "TestBridge onPageFinished url=$url")
            }

            override fun onReceivedError(description: String?, failingUrl: String?) {
                PelsAppLog.d(
                    PelsLogTags.WEB_VIEW,
                    "TestBridge onReceivedError desc=$description url=$failingUrl"
                )
            }

            override fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {
                PelsAppLog.d(
                    PelsLogTags.WEB_VIEW,
                    "TestBridge onReceivedHttpError code=$statusCode desc=$description url=$url"
                )
            }
        })

        webView.setJavascriptBridgeListener(
            PelsWebViewBridgeHandler(
                object : PelsWebViewBridgeHandler.Listener {
                    override fun onShowNativeAlert(message: String?, rawPayload: String?) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "TestBridge onShowNativeAlert message=$message payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                        runOnUiThread { handleShowNativeAlert(rawPayload) }
                    }

                    override fun onShowNativeInput(
                        field: String?,
                        value: String?,
                        rawPayload: String?
                    ) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "TestBridge onShowNativeInput field=$field valuePreview=${value?.take(50)} payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                        runOnUiThread { handleShowNativeInput(webView, rawPayload) }
                    }

                    override fun onCallNativeApi(
                        endpoint: String?,
                        method: String?,
                        params: Map<String, String>?,
                        rawPayload: String?
                    ) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "TestBridge onCallNativeApi endpoint=$endpoint method=$method params=$params payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                        runOnUiThread { handleCallNativeApi(rawPayload) }
                    }
                }
            )
        )

        // 로컬 HTML 파일 로드
        webView.loadUrl("file:///android_asset/test_webview_bridge.html")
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
        if (field.isBlank()) return

        PelsAppAlertDialog.showTextInput(
            context = this,
            message = getString(R.string.test_webview_bridge_input_message, field),
            defaultValue = current,
            onPositive = { value ->
                val js = """
                    (function() {
                      try {
                        window.PelsTestBridge.onNativeValue(${JSONObject.quote(field)}, ${
                    JSONObject.quote(
                        value
                    )
                });
                      } catch(e) {}
                    })();
                """.trimIndent()
                webView.evaluateJavascript(js, null)
            },
            onNegative = null
        )
    }

    private fun handleCallNativeApi(payload: String?) {
        val url = try {
            payload?.let { JSONObject(it).optString("url") }
        } catch (_: Exception) {
            null
        }.orEmpty()

        PelsAppAlertDialog.showJsAlert(
            context = this,
            message = if (url.isBlank()) "payload.url 이 비어 있습니다." else "CALL_NATIVE_API url=$url",
            onConfirm = {},
            cancelable = true
        )
    }
}

