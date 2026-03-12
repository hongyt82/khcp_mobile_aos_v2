## Pels Android JS Bridge 실무 배포 가이드

이 문서는 **실제 서비스에서 Web ↔ Android 가 함께 사용하는 공용 JS 브리지 파일**과  
그에 대응하는 Android 측 처리 규칙을 정리한 것입니다.

- 공용 JS 파일: `assets/pels_android_js_bridge.js`
- 테스트 HTML 예시: `assets/test_pels_android_js_bridge.html`
- Android 테스트 화면: `PelsTestAndroidJsBridgeActivity`

---

### 1. Web 측 사용 규칙 (요약)

#### 1-1. 공용 JS include

```html
<script src="pels_android_js_bridge.js"></script>

<script>
  // 옵션: Android → Web 콜백용 네임스페이스
  window.PelsNative = {
    onInputResult: function(field, value) {
      // 예: 특정 input 의 값을 갱신
    },
    onApiResult: function(endpoint, status, bodyJson) {
      // 예: API 결과 처리
    }
  };
</script>
```

#### 1-2. 제공되는 JS API

공용 객체: `window.PelsAndroidBridge`

- 저수준:

```javascript
PelsAndroidBridge.send(method, payloadObj);
// payloadObj 는 JS 객체이며, 브리지 내부에서 JSON 문자열로 변환되어 Android 로 전달됨.
```

- UI:

```javascript
// AlertDialog 요청
PelsAndroidBridge.ui.showAlert("메시지");
```

- 입력:

```javascript
// 네이티브 입력 다이얼로그 요청
PelsAndroidBridge.input.request("FIELD_NAME", currentValue);
```

- API:

```javascript
// JSON 기반 Native API 호출 요청
PelsAndroidBridge.api.call(
  "/v1/example",
  { code: "A01", date: "2026-03-10" },
  "GET"
);
```

---

### 2. Web → Android 전달 규약

#### 2-1. 공통 형식

Android 브리지 이름: `window.PelsAndroidBridge` (Kotlin: `PelsWebViewBridgeConstants.JS_BRIDGE_NAME`)

```javascript
window.PelsAndroidBridge.postMessage(method: string, payloadJson: string | null)
```

공용 JS 파일은 내부에서 위 함수를 사용하므로, Web 개발자는 `PelsAndroidBridge.xxx()` 만 호출하면 됩니다.

---

#### 2-2. method: `SHOW_NATIVE_ALERT`

- JS 호출:

```javascript
PelsAndroidBridge.ui.showAlert("메시지");
```

- Android 수신 규약:

```json
method: "SHOW_NATIVE_ALERT"
payload: { "message": "..." }
```

---

#### 2-3. method: `SHOW_NATIVE_INPUT`

- JS 호출:

```javascript
PelsAndroidBridge.input.request("FIELD_NAME", currentValue);
```

- Android 수신 규약:

```json
method: "SHOW_NATIVE_INPUT"
payload: {
  "field": "FIELD_NAME",
  "value": "현재 값"
}
```

- Android → Web 콜백(예시):

```javascript
// Android 에서 evaluateJavascript 로 호출:
window.PelsNative.onInputResult(field, value);
```

---

#### 2-4. method: `CALL_NATIVE_API`

- JS 호출:

```javascript
PelsAndroidBridge.api.call(
  "/v1/example",
  { code: "A01", date: "2026-03-10" },
  "GET"
);
```

- Android 수신 규약:

```json
method: "CALL_NATIVE_API"
payload: {
  "endpoint": "/v1/example",
  "method": "GET",
  "params": {
    "code": "A01",
    "date": "2026-03-10"
  }
}
```

Android 에서는 `endpoint`, `method`, `params` 를 그대로 **Retrofit/OkHttp 요청의 Path/Query/Body** 로 매핑할 수 있습니다.

---

### 3. Android 측 구현 예시 (핵심 부분만)

#### 3-1. JS 브리지 이벤트 수신

```kotlin
webView.setJavascriptBridgeListener(object : PelsWebViewJavascriptBridgeListener {
    override fun onJavascriptMessage(method: String, payload: String?) {
        when (method) {
            "SHOW_NATIVE_ALERT" -> runOnUiThread { handleShowNativeAlert(payload) }
            "SHOW_NATIVE_INPUT" -> runOnUiThread { handleShowNativeInput(webView, payload) }
            "CALL_NATIVE_API"   -> runOnUiThread { handleCallNativeApi(payload) }
        }
    }
})
```

> UI/다이얼로그/네트워크 호출은 반드시 `runOnUiThread { ... }` 안에서 실행해야 합니다.

#### 3-2. Alert 처리(요약)

```kotlin
private fun handleShowNativeAlert(payload: String?) {
    val message = JSONObject(payload ?: "{}").optString("message", "...")
    PelsAppAlertDialog.showJsAlert(
        context = this,
        message = message,
        onConfirm = {},
        cancelable = true
    )
}
```

#### 3-3. 입력 처리 + Web 콜백(요약)

```kotlin
private fun handleShowNativeInput(webView: PelsWebView, payload: String?) {
    val json = JSONObject(payload ?: "{}")
    val field = json.optString("field")
    val current = json.optString("value")

    PelsAppAlertDialog.showTextInput(
        context = this,
        message = "필드 \"$field\" 값을 입력하세요.",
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

#### 3-4. JSON 기반 API 호출 처리(요약)

```kotlin
private fun handleCallNativeApi(payload: String?) {
    val json = JSONObject(payload ?: "{}")
    val endpoint = json.optString("endpoint")
    val method = json.optString("method", "GET")
    val paramsObj = json.optJSONObject("params")

    // paramsObj 를 Retrofit/OkHttp 의 쿼리/Body 로 매핑
    // 예: queryMap, body DTO 등으로 변환

    // 테스트 예제에서는 Alert 로만 표시
    val query = ... // paramsObj → "key=value&..." 문자열
    PelsAppAlertDialog.showJsAlert(
        context = this,
        message = "Native API 호출 예시\n\nmethod: $method\nendpoint: $endpoint\nquery: $query",
        onConfirm = {},
        cancelable = true
    )
}
```

---

### 4. 테스트/검증 방법 (PelsTestActivity)

- `PelsTestActivity` → **"ANDROID JS BRIDGE (실무용)"** 버튼 선택
- `PelsTestAndroidJsBridgeActivity` 화면에서:
  1. **Alert 버튼**: `PelsAndroidBridge.ui.showAlert` → 네이티브 Alert 표시
  2. **입력 요청 버튼**: `PelsAndroidBridge.input.request` → 네이티브 입력 다이얼로그 → 결과가 input 필드에 반영
  3. **API 호출 버튼**: `PelsAndroidBridge.api.call` → Android 쪽에서 endpoint/method/params 를 조합한 정보를 Alert 로 표시

실제 업무에서는 이 예제를 그대로 복사/수정하여, 필요한 method 명과 JSON 스키마만 확장하면 됩니다.

