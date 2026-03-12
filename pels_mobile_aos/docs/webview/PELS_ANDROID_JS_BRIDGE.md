## Pels Android JS Bridge 실무 가이드

이 문서는 **웹(HTML/JSP)** 과 **Android 네이티브 코드**가 공용으로 사용하는
브리지 JS 파일 `pels_android_js_bridge.js` 의 규칙과 사용 방법을 정리한 것입니다.

이 한 세트만 공유하면 Web/Android 실무자가 바로 작업을 시작할 수 있습니다.

- 공용 JS 파일: `pels_android_js_bridge.js` (assets)
- 테스트 HTML 예시: `test_pels_android_js_bridge.html` (assets)
- Android 테스트 화면: `PelsTestAndroidJsBridgeActivity`

---

## 1. 공통 합의 사항 (필수 규칙)

### 1-1. 브리지 이름과 호출 형식

- Android 쪽에 등록된 브리지 이름: **`PelsAndroidBridge`**
- Web → Android 호출 형식(내부):

```javascript
window.PelsAndroidBridge.postMessage(method: string, payloadJson: string | null)
```

- 실제 Web 개발자는 이 함수를 직접 쓰지 않고,  
  `pels_android_js_bridge.js` 가 제공하는 **헬퍼 함수만 사용**합니다.

---

## 2. Web 개발자 가이드

### 2-1. 기본 설정 (모든 페이지 공통)

모든 페이지(또는 공통 레이아웃 JSP)에 아래 한 줄을 추가합니다.

```html
<script src="/static/js/pels_android_js_bridge.js"></script>
```

옵션: Android → Web 콜백용 네임스페이스가 필요하면 다음처럼 정의합니다.

```html
<script>
  window.PelsNative = {
    onInputResult: function(field, value) {
      // 예: 특정 input 값 갱신
      if (field === 'sampleInput') {
        var el = document.getElementById('sampleInput');
        if (el) el.value = value || '';
      }
    },
    onApiResult: function(endpoint, status, bodyJson) {
      // 예: API 결과 처리 (필요 시 사용)
      console.log('API result from native', endpoint, status, bodyJson);
    }
  };
</script>
```

### 2-2. 제공되는 공용 JS API

전역 객체: **`window.PelsAndroidBridge`**

#### 2-2-1. 기본 전송 함수

```javascript
// method + JSON payload 를 그대로 Android 로 보낼 때 사용
PelsAndroidBridge.send('METHOD_NAME', { any: 'json', value: 1 });
```

#### 2-2-2. UI: Alert 요청

```javascript
// 네이티브 AlertDialog 요청
PelsAndroidBridge.ui.showAlert('메시지 내용');
```

Android 측으로 전달되는 JSON:

```json
method: "SHOW_NATIVE_ALERT"
payload: { "message": "메시지 내용" }
```

#### 2-2-3. 입력 요청 (네이티브 입력 다이얼로그)

```javascript
// 필드명과 현재 값을 전달
PelsAndroidBridge.input.request('FIELD_NAME', currentValue);
```

Android 측으로 전달되는 JSON:

```json
method: "SHOW_NATIVE_INPUT"
payload: {
  "field": "FIELD_NAME",
  "value": "현재 값"
}
```

Android → Web 콜백 예시:

```javascript
// Android 에서 evaluateJavascript 로 호출
window.PelsNative.onInputResult(field, value);
```

#### 2-2-4. JSON 기반 API 호출 요청

```javascript
PelsAndroidBridge.api.call(
  '/v1/example',
  { code: 'A01', date: '2026-03-10' },
  'GET'
);
```

Android 측으로 전달되는 JSON:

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

Android 에서는 `endpoint`, `method`, `params` 를 그대로 Retrofit/OkHttp 등 네이티브 API 클라이언트의  
**URL / HTTP 메서드 / 쿼리 파라미터 / Body** 로 매핑해서 사용할 수 있습니다.

---

## 3. `pels_android_js_bridge.js` 구조 개요

```javascript
(function (global) {
  var ANDROID_BRIDGE_NAME = 'PelsAndroidBridge';

  function getAndroidBridge() {
    var bridge = global[ANDROID_BRIDGE_NAME];
    if (!bridge || typeof bridge.postMessage !== 'function') {
      console.log('[' + ANDROID_BRIDGE_NAME + '] not available');
      return null;
    }
    return bridge;
  }

  function send(method, payloadObj) {
    try {
      var bridge = getAndroidBridge();
      if (!bridge) return;
      var payload = payloadObj != null ? JSON.stringify(payloadObj) : null;
      bridge.postMessage(method, payload);
    } catch (e) {
      console.log('PelsAndroidBridge.send error', e);
    }
  }

  var api = {
    send: send,

    ui: {
      showAlert: function (message) {
        send('SHOW_NATIVE_ALERT', { message: String(message != null ? message : '') });
      }
    },

    input: {
      request: function (field, value) {
        send('SHOW_NATIVE_INPUT', {
          field: String(field != null ? field : ''),
          value: String(value != null ? value : '')
        });
      }
    },

    api: {
      call: function (endpoint, params, method) {
        send('CALL_NATIVE_API', {
          endpoint: String(endpoint != null ? endpoint : ''),
          method: String(method != null ? method : 'GET'),
          params: params || {}
        });
      }
    }
  };

  global.PelsAndroidBridge = api;
})(window);
```

> **중요**: 페이지마다 이 JS 를 여러 번 include 하더라도,  
> 전역 이름이 동일하고 재정의하지 않는 한 문제 없이 공유해서 사용할 수 있습니다.

---

## 4. Android 개발자 가이드 (요약)

### 4-1. 브리지 이벤트 수신

`PelsWebView` 를 사용하는 Fragment/Activity 에서:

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

### 4-2. Alert 처리 예

```kotlin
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

### 4-3. 입력 처리 + Web 콜백 예

```kotlin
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

### 4-4. JSON 기반 API 호출 처리 예

```kotlin
private fun handleCallNativeApi(payload: String?) {
    val json = try { payload?.let { JSONObject(it) } } catch (_: Exception) { null } ?: return

    val endpoint = json.optString("endpoint")
    val method = json.optString("method", "GET")
    val paramsObj = json.optJSONObject("params")

    // paramsObj → 쿼리 문자열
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

    // 실제 서비스: 여기서 Retrofit/OkHttp 로 endpoint/method/params 를 사용해 API 호출
    // 이 예시는 단순히 Alert 에 표시
    PelsAppAlertDialog.showJsAlert(
        context = this,
        message = "Native API 호출 예시\n\nmethod: $method\nendpoint: $endpoint\nquery: ${if (query.isNotEmpty()) query else "-"}",
        onConfirm = {},
        cancelable = true
    )
}
```

---

## 5. 테스트/샘플 화면 (PelsTestActivity)

실제 동작을 확인하려면:

1. 앱에서 **테스트 모드** 진입
2. `PelsTestActivity` 에서  
   **`ANDROID JS BRIDGE (실무용)`** 버튼 선택
3. `PelsTestAndroidJsBridgeActivity` 화면에서:
   - **Alert 요청 버튼** → 네이티브 Alert 호출
   - **입력 요청 버튼** → 네이티브 입력 다이얼로그 → 값이 input 에 반영
   - **API 호출 버튼** → endpoint/method/params 가 Android 에 JSON 으로 전달되는 구조 확인

---

## 6. 실제 프로젝트 적용 시 권장 패턴

1. **공용 JS (`pels_android_js_bridge.js`)는 레이아웃/공통 템플릿에 한 번만 include**
2. 각 페이지 JS 에서는 `PelsAndroidBridge` 객체만 사용 (`send`, `ui`, `input`, `api`)
3. method 이름 / payload JSON 스키마는 이 문서에 계속 추가·관리
4. Android 쪽에서도 동일 method 문자열 기준으로 분기 처리만 추가하면 바로 동작 확장 가능

위 규칙만 지키면, 웹·앱 양쪽에서 동일 파일과 문서를 공유하면서
브리지 규약을 안전하게 확장해 나갈 수 있습니다.

