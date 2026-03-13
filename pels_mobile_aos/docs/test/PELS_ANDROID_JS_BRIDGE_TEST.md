## PelsTestAndroidJsBridgeActivity (실무용 Android JS Bridge 테스트)

이 문서는 `PelsTestAndroidJsBridgeActivity` 화면을 기준으로,  
실무용 JS 브리지(`pels_android_js_bridge.js`)를 어떻게 테스트/디버깅하는지 정리한 것이다.

대상 코드:

- Activity: `pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeActivity.kt`
- WebView: `pels_mobile_aos/src/main/java/com/pels/mobile/views/webview/PelsWebView.kt`
- 테스트 HTML: `assets/test_pels_android_js_bridge.html`
- Web ↔ Android 규약:
  - Web: `PelsAndroidBridge.ui.showAlert / input.request / api.call`
  - Android: `"SHOW_NATIVE_ALERT"`, `"SHOW_NATIVE_INPUT"`, `"CALL_NATIVE_API"`

---

## 1. 화면 개요

`PelsTestAndroidJsBridgeActivity` 는 실무에서 사용하는 JS 브리지 파일  
`pels_android_js_bridge.js` 를 기준으로 Web ↔ Android 연동을 검증하기 위한 전용 테스트 Activity 이다.

```1:104:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeActivity.kt
class PelsTestAndroidJsBridgeActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestWebviewBridgeBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestWebviewBridgeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupTestToolbar(binding.toolbar, getString(R.string.test_android_js_bridge_title))

        val webView: PelsWebView = binding.webView
        webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE

        webView.setListener(object : PelsWebViewListener { ... })

        webView.setJavascriptBridgeListener(
            PelsWebViewBridgeHandler(
                object : PelsWebViewBridgeHandler.Listener {
                    override fun onShowNativeAlert(...)

                    override fun onShowNativeInput(...)

                    override fun onCallNativeApi(...)
                }
            )
        )

        // 실무용 브리지 테스트 HTML 로드
        webView.loadUrl("file:///android_asset/test_pels_android_js_bridge.html")
    }
}
```

핵심 포인트:

- 레이아웃/툴바는 `PelsTestBaseActivity` 의 테스트용 스타일을 사용
- `PelsWebView` 에 WebChromeClient/WebViewClient/JS Bridge 가 공통 설정으로 붙어 있음
- `test_pels_android_js_bridge.html` 은 실무 브리지 스크립트와 함께 올라가는 테스트용 HTML

---

## 2. Web ↔ Android 브리지 규약

### 2.1 Web → Android

문서 주석 기준 규약:

```16:25:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeActivity.kt
/**
 * 실무용 JS 브리지 파일(`pels_android_js_bridge.js`)을 기준으로 한 테스트 화면.
 *
 * Web ↔ Android 규약:
 * - Web: PelsAndroidBridge.ui.showAlert / input.request / api.call
 * - Android:
 *   - SHOW_NATIVE_ALERT
 *   - SHOW_NATIVE_INPUT
 *   - CALL_NATIVE_API
 */
```

즉, Web 쪽에서:

- `PelsAndroidBridge.ui.showAlert(...)`
- `PelsAndroidBridge.ui.input.request(...)`
- `PelsAndroidBridge.api.call(...)`

처럼 호출하면, 내부적으로 **JSON payload + method 문자열** 로 Android 쪽에 전달되고,

Android 쪽에서는 `PelsWebViewBridgeHandler` 를 통해 아래 Listener 콜백이 호출된다.

```66:98:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeActivity.kt
override fun onShowNativeAlert(message: String?, rawPayload: String?) { ... }

override fun onShowNativeInput(field: String?, value: String?, rawPayload: String?) { ... }

override fun onCallNativeApi(endpoint: String?, method: String?, params: Map<String, String>?, rawPayload: String?) { ... }
```

### 2.2 Android → Web

Android 쪽에서 입력값을 다시 Web 으로 돌려줄 때:

```126:157:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeActivity.kt
PelsAppAlertDialog.showTextInput(
    context = this,
    message = getString(R.string.test_webview_bridge_input_message, field),
    defaultValue = current,
    onPositive = { value ->
        val js = """
            (function() {
              try {
                if (window.PelsNative && window.PelsNative.onInputResult) {
                  window.PelsNative.onInputResult(${JSONObject.quote(field)}, ${JSONObject.quote(value)});
                }
              } catch (e) {}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    },
    onNegative = {},
    cancelable = true
)
```

- JS Bridge JS 파일(`pels_android_js_bridge.js`)에서는 `window.PelsNative.onInputResult(...)` 를 구독해  
  UI/상태를 업데이트하게 되어 있을 것이다.

---

## 3. 각 콜백의 동작

### 3.1 SHOW_NATIVE_ALERT → `handleShowNativeAlert`

```111:124:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeActivity.kt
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
```

- payload JSON 예시: `{ "message": "알림 내용" }`
- 메시지가 있으면 그대로 AlertDialog, 없으면 기본 메시지(`test_webview_bridge_alert_default`) 사용
- JS 측에서 **네이티브 Alert** 을 띄우고 싶을 때 사용하는 패턴

### 3.2 SHOW_NATIVE_INPUT → `handleShowNativeInput`

```126:157:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeActivity.kt
private fun handleShowNativeInput(webView: PelsWebView, payload: String?) {
    val json = try {
        payload?.let { JSONObject(it) }
    } catch (_: Exception) {
        null
    }
    val field = json?.optString("field").orEmpty()
    val current = json?.optString("value").orEmpty()
    if (field.isBlank()) {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "AndroidJsBridge.handleShowNativeInput: field is blank, skip")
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
                      window.PelsNative.onInputResult(${JSONObject.quote(field)}, ${JSONObject.quote(value)});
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
```

- payload JSON 예시: `{ "field": "userName", "value": "기존값" }`
- 흐름:
  1. Web 이 `input.request` 로 필드 이름 + 현재값을 보냄
  2. Android 가 텍스트 입력 다이얼로그를 띄움
  3. 사용자가 입력을 완료하면 `window.PelsNative.onInputResult(field, value)` 를 호출해 Web 으로 되돌려 줌

### 3.3 CALL_NATIVE_API → `handleCallNativeApi`

```160:203:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestAndroidJsBridgeActivity.kt
private fun handleCallNativeApi(payload: String?) {
    val json = try {
        payload?.let { JSONObject(it) }
    } catch (_: Exception) {
        null
    }
    if (json == null) {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "AndroidJsBridge.handleCallNativeApi: invalid payload")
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

    PelsAppLog.d(
        PelsLogTags.WEB_VIEW,
        "AndroidJsBridge.handleCallNativeApi: method=$method endpoint=$endpoint query=$query"
    )
}
```

- payload JSON 예시:
  ```json
  {
    "endpoint": "/v1/sample",
    "method": "POST",
    "params": {
      "name": "홍길동",
      "age": "30"
    }
  }
  ```
- 현재 구현은 **실제 네트워크 호출은 하지 않고**,  
  - method/endpoint/query 를 Dialog + Log 로 출력하는 **“동작 확인용 샘플”** 상태이다.
- 실무에 적용할 때는:
  - 이 함수 안에서 Retrofit API 호출 → 결과를 `evaluateJavascript` 로 Web 에 다시 전달하는 식으로 확장하면 된다.

---

## 4. chrome://inspect 와 함께 쓰는 방법

이 Activity 역시 `PelsWebView` 를 사용하므로,  
`WEBVIEW_BRIDGE_CHROME_INSPECT.md` 의 절차 그대로 **chrome://inspect** 로 디버깅할 수 있다.

핵심 요약:

1. 앱에서 `WebView.setWebContentsDebuggingEnabled(true)` (디버그 빌드 전용) 설정
2. USB 디버깅 활성화된 단말 + PC Chrome 에서 `chrome://inspect/#devices` 접속
3. `file:///android_asset/test_pels_android_js_bridge.html` WebView 선택 → "inspect"
4. DevTools Console 에서 JS 브리지 함수 호출:
   - `PelsAndroidBridge.ui.showAlert(...)`
   - `PelsAndroidBridge.ui.input.request(...)`
   - `PelsAndroidBridge.api.call(...)`
5. Android Studio Logcat 에서 `PelsLogTags.WEB_VIEW` 필터로 로그 확인

이렇게 하면:

- Web 쪽 JS 로직
- Android 쪽 Bridge Handler 처리
- UI (AlertDialog, TextInputDialog) 동작

을 동시에 보면서 실무 브리지 규약이 제대로 작동하는지 빠르게 검증할 수 있다.

---

## 5. 작업자용 전체 절차 요약

1. **디버그 빌드 준비**
   - WebView 디버깅 허용 + Test Mode 진입 조건 확인
2. **PelsTestAndroidJsBridgeActivity 실행**
   - `PelsTestActivity` → "ANDROID JS BRIDGE (실무용)" 버튼
3. **chrome://inspect 에서 WebView 선택**
   - `test_pels_android_js_bridge.html` 이 로드된 항목을 선택
4. **JS Bridge 호출 시나리오 테스트**
   - showAlert / input.request / api.call 케이스별로 호출
   - Android Log + Dialog 동작 확인
5. **필요 시 실제 API 연동 코드로 확장**
   - `handleCallNativeApi` 안에 Retrofit 호출 추가
   - 응답 결과를 다시 `evaluateJavascript` 로 Web에 전달하는 패턴 적용

이 문서를 참고하면, 실무용 JS 브리지(`pels_android_js_bridge.js`)가  
Android 네이티브와 어떤 프로토콜로 통신하는지,  
그리고 해당 테스트 Activity 를 통해 어떻게 디버깅/검증할 수 있는지 한눈에 파악할 수 있다.

