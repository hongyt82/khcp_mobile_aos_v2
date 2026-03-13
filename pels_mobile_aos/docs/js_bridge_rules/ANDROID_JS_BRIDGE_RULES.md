## Android JS Bridge 규약 (ALL / ACK 전용)

이 문서는 **ACK / Promise 기반 JS Bridge** 를 Android 쪽에서 구현/유지보수할 때 필요한 규약을 정리한다.  
대상 코드:

- `pels_mobile_aos/src/main/assets/pels_android_js_bridge_all.js`
- `pels_mobile_aos/src/main/assets/test_pels_android_js_bridge_all.html`
- `pels_mobile_aos/src/main/java/com/pels/mobile/views/webview/PelsWebViewBridgeHandler.kt`
- `pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeAllActivity.kt`

ALL 버전은 **기본 브리지 JS 없이**, Android 가 주입한 네이티브 브리지와 ACK / Promise 패턴만으로 구성된다.  
현재 구현에서는 `PelsTestAndroidJsBridgeAllActivity` 에서도 `window.PelsNative.onBridgeAck(...)` 를 호출하여  
Web 측 Promise 가 실제로 resolve/reject 되도록 ACK 신호까지 모두 연결되어 있다.

---

### 1. 전체 흐름 (ALL 기준, ACK 연결 포함)

1. **Web → Android**
   - JS: `PelsAndroidBridge.ui.showAlertWithAck` / `input.requestWithAck` / `api.callWithAck`
   - JS 브리지: `pels_android_js_bridge_all.js` 가
     - `requestId` 생성
     - payload 에 `requestId` / `channel` 등을 포함
     - `window.PelsAndroidBridge.postMessage(method, payloadJson)` 호출
2. **Android 내부 처리**
   - `PelsWebViewJavascriptBridge` → `PelsWebViewBridgeHandler.onJavascriptMessage(method, payloadJson)`
   - `PelsWebViewBridgeHandler` 가 JSON 을 파싱해
     - `onShowNativeAlert(message, rawPayload)`
     - `onShowNativeInput(field, value, rawPayload)`
     - `onCallNativeApi(endpoint, method, params, rawPayload)`
     로 분기
   - `PelsTestAndroidJsBridgeAllActivity` 가 Listener 인터페이스를 구현해 실제 UI / Dialog / Alert 등을 처리
3. **Android → Web (결과/콜백)**
   - 입력 결과 등은 필요 시 `window.PelsNative.onInputResult(field, value)` 로 Web 쪽에 전달
4. **Android → Web (ACK)**
   - `PelsTestAndroidJsBridgeAllActivity` 에서 Alert/Input/API 처리 후  
     `window.PelsNative.onBridgeAck(method, requestId, status, detailJson)` 을 호출한다.
   - JS 쪽(`pels_android_js_bridge_all.js`) 은 이를 받아 `pendingAcks` 맵에서 Promise 를 찾아 resolve/reject 한다.

즉, ALL Activity 는 **실제 Web ↔ Android ↔ Web 전체 ACK / Promise 플로우**를 검증하는 역할을 한다.

---

### 2. PelsWebViewBridgeHandler 규약 (method / payload)

ACK 유무와 관계 없이, Android 쪽에서 해석해야 하는 **method / payload JSON** 규약은 공통이다.

```16:20:pels_mobile_aos/src/main/java/com/pels/mobile/views/webview/PelsWebViewBridgeHandler.kt
 * 현재 지원하는 method:
 * - "SHOW_NATIVE_ALERT" : 단순 Alert 요청
 * - "SHOW_NATIVE_INPUT" : 입력 요청 (field, value)
 * - "CALL_NATIVE_API"   : JSON 기반 API 호출 요청 (endpoint/method/params)
```

#### 2.1 Alert

```66:73:pels_mobile_aos/src/main/java/com/pels/mobile/views/webview/PelsWebViewBridgeHandler.kt
private fun handleShowNativeAlert(payload: String?) {
    val message = try {
        payload?.let { JSONObject(it).optString("message", null) }
    } catch (_: Exception) {
        null
    }
    listener.onShowNativeAlert(message, payload)
}
```

Web JSON:

```json
{
  "requestId": "...",
  "channel": "ui",
  "message": "..."
}
```

#### 2.2 Input

```75:83:pels_mobile_aos/src/main/java/com/pels/mobile/views/webview/PelsWebViewBridgeHandler.kt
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
```

Web JSON:

```json
{
  "requestId": "...",
  "channel": "input",
  "field": "sampleInputAck",
  "value": "..."
}
```

#### 2.3 API

```86:109:pels_mobile_aos/src/main/java/com/pels/mobile/views/webview/PelsWebViewBridgeHandler.kt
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
```

Web JSON:

```json
{
  "requestId": "...",
  "channel": "api",
  "endpoint": "/v1/example",
  "method": "GET",
  "params": {
    "code": "ACK01",
    "date": "2026-03-13"
  }
}
```

---

### 3. PelsTestAndroidJsBridgeAllActivity 의 역할 (ACK 포함)

`PelsTestAndroidJsBridgeAllActivity` 는 **ALL 브리지를 실제 화면에서 검증하기 위한 테스트 Activity** 이다.

```22:31:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeAllActivity.kt
class PelsTestAndroidJsBridgeAllActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestWebviewBridgeBinding
    private lateinit var webView: PelsWebView

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestWebviewBridgeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupTestToolbar(binding.toolbar, getString(R.string.test_android_js_bridge_all_title))
        binding.tvDescription.text = getString(R.string.test_android_js_bridge_all_description)
```

- HTML 로드:

```105:107:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeAllActivity.kt
// ALL 테스트용 HTML 로드
webView.loadUrl("file:///android_asset/test_pels_android_js_bridge_all.html")
```

- Listener 구현:
  - `onShowNativeAlert` → Alert Dialog 표시
  - `onShowNativeInput` → 입력 Dialog → 결과를 `window.PelsNative.onInputResult(field, value)` 로 Web 에 전달
  - `onCallNativeApi` → endpoint/method/params 를 Alert 로 표시

이 Activity 는 Alert/Input/API 처리 후 **ACK 신호까지 함께 보내도록** 구성되어 있다.  
구조는 ACK 전용 Activity(`PelsTestAndroidJsBridgeAckActivity`) 와 유사하지만,  
ALL(A형) JS 브리지(`pels_android_js_bridge_all.js`)를 대상으로 동작한다.

#### 3.1 requestId 추출 및 ACK 전송 유틸

```138:177:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeAllActivity.kt
private fun extractRequestId(rawPayload: String?): String? =
    try {
        rawPayload?.let { JSONObject(it).optString("requestId", null) }
    } catch (_: Exception) {
        null
    }

private fun sendBridgeAck(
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
        "AndroidJsBridgeAll sendBridgeAck method=$method requestId=$requestId status=$status detail=$detailJson"
    )
    webView.evaluateJavascript(js, null)
}
```

#### 3.2 콜백별 ACK 호출

- Alert:

```63:76:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeAllActivity.kt
override fun onShowNativeAlert(message: String?, rawPayload: String?) {
    ...
    runOnUiThread {
        handleShowNativeAlert(rawPayload)
        sendBridgeAck(
            method = PelsWebViewConfig.METHOD_SHOW_NATIVE_ALERT,
            requestId = extractRequestId(rawPayload),
            status = "OK",
            detail = null
        )
    }
}
```

- Input:

```78:98:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeAllActivity.kt
override fun onShowNativeInput(field: String?, value: String?, rawPayload: String?) {
    ...
    runOnUiThread {
        handleShowNativeInput(webView, rawPayload)
        sendBridgeAck(
            method = PelsWebViewConfig.METHOD_SHOW_NATIVE_INPUT,
            requestId = extractRequestId(rawPayload),
            status = "OK",
            detail = JSONObject().apply {
                put("field", field ?: "")
            }
        )
    }
}
```

- API:

```96:117:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeAllActivity.kt
override fun onCallNativeApi(endpoint: String?, method: String?, params: Map<String, String>?, rawPayload: String?) {
    ...
    runOnUiThread {
        handleCallNativeApi(rawPayload)
        val detail = JSONObject().apply {
            put("endpoint", endpoint ?: "")
            put("method", method ?: "")
        }
        sendBridgeAck(
            method = PelsWebViewConfig.METHOD_CALL_NATIVE_API,
            requestId = extractRequestId(rawPayload),
            status = "OK",
            detail = detail
        )
    }
}
```

이 패턴 덕분에 Web 쪽 `PelsAndroidBridge.*WithAck` 호출은  
ALL Activity 에서도 `then` / `catch` 를 통해 **실제 ACK 결과**를 전달받을 수 있다.
