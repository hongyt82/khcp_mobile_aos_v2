## WebView JS Bridge 규약 가이드

이 문서는 **Web (HTML/JS)** 과 **Android (Kotlin)** 사이에서 공통으로 사용하는 JS Bridge 규약을 정리한 것입니다.  
테스트 예시는 `PelsTestWebViewBridgeActivity` / `test_webview_bridge.html` / `pels_android_bridge.js` 를 기준으로 작성되었습니다.

- **Bridge 이름(양측 공통)**: `PelsAndroidBridge`
- **호출 형식(Web → Android)**:
  - `window.PelsAndroidBridge.postMessage(method: string, payloadJson: string | null)`
  - 실사용에서는 공용 JS 헬퍼 `PelsBridge.send(method, payloadObj)` 를 사용하는 것을 권장

---

### 1. 공용 JS 파일(`pels_android_bridge.js`) 구조

웹과 앱이 **동일한 브리지 이름 / JSON 포맷을 공유하기 위해** 하나의 공용 JS 파일을 둡니다.

- 위치: `assets/pels_android_bridge.js`
- 전역 객체: `window.PelsBridge`

#### 1-1. 기본 전송 함수

- **역할**: method + payload(JSON) 를 Android 에 그대로 전달
- Web 코드 예:

```javascript
// 공용 전송 함수
PelsBridge.send('SOME_METHOD', { any: 'json', value: 1 });
```

- JS 내부 구현 개념:

```javascript
var BRIDGE_NAME = 'PelsAndroidBridge';

function getBridge() {
  var bridge = window[BRIDGE_NAME];
  if (!bridge || typeof bridge.postMessage !== 'function') {
    console.log('[' + BRIDGE_NAME + '] not available');
    return null;
  }
  return bridge;
}

function send(method, payloadObj) {
  var bridge = getBridge();
  if (!bridge) return;
  var payload = payloadObj != null ? JSON.stringify(payloadObj) : null;
  bridge.postMessage(method, payload);
}
```

> **포인트**: Web 은 JS 객체를 넘기고, JS 파일이 JSON 문자열로 변환해 Android 에 전달합니다.

---

### 2. Web → Android 규약 (예시 3가지)

#### 2-1. Alert 요청: `SHOW_NATIVE_ALERT`

- **목적**: Web 에서 Android 네이티브 AlertDialog 표시
- **Web 호출 예**:

```javascript
PelsBridge.showAlert('Web → Android Alert 요청 예시입니다.');
// 내부적으로:
//   method: "SHOW_NATIVE_ALERT"
//   payload: { "message": "Web → Android Alert 요청 예시입니다." }
```

- **Android 처리(`PelsTestWebViewBridgeActivity`)**:

```kotlin
webView.setJavascriptBridgeListener(object : PelsWebViewJavascriptBridgeListener {
    override fun onJavascriptMessage(method: String, payload: String?) {
        when (method) {
            "SHOW_NATIVE_ALERT" -> runOnUiThread { handleShowNativeAlert(payload) }
            // ...
        }
    }
})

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

---

#### 2-2. 입력 요청: `SHOW_NATIVE_INPUT`

- **목적**: Web 입력 필드를 Android 네이티브 입력 다이얼로그로 대체/보완
- **Web 호출 예(`test_webview_bridge.html`)**:

```javascript
function requestNativeInput() {
  var current = document.getElementById('bridgeInput').value;
  PelsBridge.requestInput('bridgeInput', current);
}
```

- **전달 규약**:

```json
method: "SHOW_NATIVE_INPUT"
payload: {
  "field": "bridgeInput",
  "value": "현재 값"
}
```

- **Android 처리 + Web 으로 콜백**:

```kotlin
when (method) {
    "SHOW_NATIVE_INPUT" -> runOnUiThread { handleShowNativeInput(webView, payload) }
}

private fun handleShowNativeInput(webView: PelsWebView, payload: String?) {
    val json = try { payload?.let { JSONObject(it) } } catch (_: Exception) { null }
    val field = json?.optString("field").orEmpty()
    val current = json?.optString("value").orEmpty()
    if (field.isBlank()) return

    PelsAppAlertDialog.showTextInput(
        context = this,
        message = getString(R.string.test_webview_bridge_input_message, field),
        defaultValue = current,
        onPositive = { value ->
            // Android → Web 콜백: 입력 결과를 Web 필드에 반영
            val js = """
                (function() {
                  try {
                    if (window.PelsTestBridge && window.PelsTestBridge.onNativeInputResult) {
                      window.PelsTestBridge.onNativeInputResult(${JSONObject.quote(field)}, ${JSONObject.quote(value)});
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

- **Web 콜백 구현 예(`test_webview_bridge.html`)**:

```javascript
window.PelsTestBridge = {
  onNativeInputResult: function(field, value) {
    if (field === 'bridgeInput') {
      var el = document.getElementById('bridgeInput');
      if (el) el.value = value || '';
    }
  }
};
```

> **패턴**:  
> 1) Web → Android 로 JSON 전달  
> 2) Android 네이티브 UI 처리  
> 3) Android → Web 으로 JS 콜백 호출(evaluateJavascript)

---

#### 2-3. JSON 기반 API 호출 요청: `CALL_NATIVE_API`

- **목적**: Web 이 **endpoint/method/params 전체를 JSON 으로 넘기고**, Android 가 이를 네이티브 API 호출의 쿼리파라미터/Body 로 재사용하는 패턴

- **Web 호출 예(`test_webview_bridge.html`)**:

```html
<!-- 버튼 -->
<button onclick="PelsBridge.requestApi('/v1/example', { code: 'A01', date: '2026-03-10' }, 'GET')">
  JSON 기반 API 호출 요청
</button>
```

- **전달 규약(JSON)**:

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

- **Android 처리 예(`PelsTestWebViewBridgeActivity`)**:

```kotlin
when (method) {
    "CALL_NATIVE_API" -> runOnUiThread { handleCallNativeApi(payload) }
}

private fun handleCallNativeApi(payload: String?) {
    val json = try { payload?.let { JSONObject(it) } } catch (_: Exception) { null } ?: return

    val endpoint = json.optString("endpoint")
    val method = json.optString("method", "GET")
    val paramsObj = json.optJSONObject("params")

    // 쿼리 파라미터 문자열로 변환 (예시)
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
    val fullUrl = if (query.isNotEmpty()) "$endpoint?$query" else endpoint

    // 실제 서비스 코드에서는 여기서 Retrofit/OkHttp 등으로 API 호출.
    // 테스트 예제에서는 Alert 로만 표시.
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
        "TestBridge.handleCallNativeApi: method=$method endpoint=$endpoint query=$query fullUrl=$fullUrl"
    )
}
```

> **실제 적용 시 확장 포인트**  
> - `endpoint`, `method`, `params` 를 그대로 Retrofit 인터페이스의 Path/Query/Body 로 매핑  
> - API 응답(JSON)을 다시 Web 에 전달하고 싶다면:
>   - `evaluateJavascript("window.PelsTestBridge.onApiResult(...)", null)` 과 같은 패턴으로 콜백 정의

---

### 3. Web 쪽 구현 패턴 (요약)

1. **공용 JS 포함**

```html
<script src="pels_android_bridge.js"></script>
<script>
  // 필요 시 화면별 콜백/헬퍼 정의
  window.PelsTestBridge = {
    onNativeInputResult: function(field, value) { ... },
    onApiResult: function(endpoint, status, bodyJson) { ... } // 선택
  };
</script>
```

2. **Web → Android 호출**

```javascript
// Alert
PelsBridge.showAlert('메시지');

// 입력 요청
PelsBridge.requestInput('fieldName', currentValue);

// JSON 기반 API 호출
PelsBridge.requestApi('/v1/example', { code: 'A01', date: '2026-03-10' }, 'GET');
```

3. **Android → Web 콜백(evaluateJavascript) 패턴**

- 공통 형식:

```kotlin
val js = """
    (function() {
      try {
        if (window.PelsTestBridge && window.PelsTestBridge.onApiResult) {
          window.PelsTestBridge.onApiResult(
            ${JSONObject.quote(endpoint)},
            $statusCode,
            ${JSONObject.quote(responseBodyJson)}
          );
        }
      } catch (e) {}
    })();
""".trimIndent()
webView.evaluateJavascript(js, null)
```

---

### 4. Android 쪽 구현 체크리스트

- `PelsWebView` 에 JS Bridge 추가:
  - 이미 `PelsWebView` 내부에서 `PelsWebViewJsBridge` 를 `PelsWebViewBridgeConstants.JS_BRIDGE_NAME` 이름(`"PelsAndroidBridge"`)으로 등록.
- 화면별로 JS Bridge 이벤트 수신:

```kotlin
webView.setJavascriptBridgeListener(object : PelsWebViewJavascriptBridgeListener {
    override fun onJavascriptMessage(method: String, payload: String?) {
        when (method) {
            "SHOW_NATIVE_ALERT" -> ...
            "SHOW_NATIVE_INPUT" -> ...
            "CALL_NATIVE_API"   -> ...
            // 새 규약 추가 시 여기만 확장
        }
    }
})
```

- UI 작업/다이얼로그는 반드시 `runOnUiThread { ... }` 안에서 실행
- 네트워크/API 호출은 ViewModel/Repository 계층으로 위임하여, WebView 화면이 과도하게 비대해지지 않도록 분리

---

### 5. 실제 서비스에 적용할 때의 권장 전략

1. **method 명 네이밍 규칙 합의**
   - 예: `SHOW_NATIVE_ALERT`, `OPEN_CAMERA`, `CALL_API_DOC_SEARCH`, `CALL_API_GUIDE_DETAIL` 등
2. **payload JSON 스키마 문서화**
   - 필수/선택 필드, 타입, 예시 JSON 을 이 문서처럼 `.md` 에 정리
3. **공용 JS 파일 1개 유지**
   - `pels_android_bridge.js` 에 공통 헬퍼/유틸리티와 기본 규약을 정의
   - 서비스별/페이지별 함수는 이 파일을 통해 `PelsBridge.xxx(...)` 형태로만 추가
4. **테스트 환경 정비**
   - 현재의 `PelsTestWebViewBridgeActivity` / `test_webview_bridge.html` 을 개발자용 샌드박스로 유지
   - 새 규약 추가 시, 항상 이 테스트 화면에 예시 버튼/문구를 추가해서 상호 호환성을 검증

이 가이드를 기준으로 하면, **웹 개발자는 JS 파일과 메서드 목록만 보고 구현**할 수 있고,  
**Android 개발자는 method/payload 정의만 맞추면 네이티브 기능/네트워크 호출을 자유롭게 확장**할 수 있습니다.

