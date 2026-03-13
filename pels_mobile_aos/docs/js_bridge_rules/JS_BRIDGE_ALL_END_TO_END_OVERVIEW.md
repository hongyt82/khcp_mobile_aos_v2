## JS Bridge ALL(A형) End-to-End 개요

이 문서는 **현재 구성된 A형(ALL) JS Bridge** 의 전체 흐름을 한 눈에 정리한 개요 문서이다.  
상세 규약/코드 레벨 설명은 다음 문서를 참고한다.

- Web 규약 요약: `WEB_JS_BRIDGE_RULES.md`
- Web 작업자 상세 가이드: `WEB_JS_BRIDGE_WEB_DEV_A_GUIDE.md`
- Web-only 디버깅 가이드: `WEB_JS_BRIDGE_ALL_WEB_ONLY_DEBUG.md`
- Android 규약: `ANDROID_JS_BRIDGE_RULES.md`

여기서는 **“한 번의 호출이 실제로 어떻게 흐르는지”** 에 집중해 설명한다.

---

### 1. 구성요소 한 줄 요약

- **JS 브리지(A형)**: `pels_android_js_bridge_all.js`
  - `PelsAndroidBridge.ui.showAlertWithAck(...)`
  - `PelsAndroidBridge.input.requestWithAck(...)`
  - `PelsAndroidBridge.api.callWithAck(...)`
  - 내부에서 `requestId` 생성, `postMessage`, Promise 관리, ACK 타임아웃 처리

- **테스트 HTML**: `test_pels_android_js_bridge_all.html`
  - 위 JS 브리지를 include 하고, 버튼 + 사용 예시를 제공

- **Android WebView 프레임**: `PelsWebView`
  - 공통 설정, JS Bridge 인터페이스, WebViewClient/WebChromeClient 설정
  - Debug 모드에서만 `WebView.setWebContentsDebuggingEnabled(true)` 호출 → `chrome://inspect` 허용

- **Bridge 핸들러**: `PelsWebViewBridgeHandler`
  - `onJavascriptMessage(method, payloadJson)` 을 받아 JSON 파싱 후 Listener 로 전달
  - 현재 지원 method:
    - `SHOW_NATIVE_ALERT`
    - `SHOW_NATIVE_INPUT`
    - `CALL_NATIVE_API`
  - method 문자열은 `PelsWebViewConfig.METHOD_*` 상수에서 중앙 관리

- **테스트 Activity (ALL)**: `PelsTestAndroidJsBridgeAllActivity`
  - WebView 를 띄우고 `test_pels_android_js_bridge_all.html` 을 로드
  - Alert/Input/API 에 대한 실제 UI 처리
  - 처리 후 `window.PelsNative.onBridgeAck(...)` 호출 → Web Promise resolve/reject

---

### 2. 전체 호출 흐름 (Alert 예시 기준)

#### 2.1 Web 측 (test_pels_android_js_bridge_all.html)

```js
function sendAlertWithAck() {
  PelsAndroidBridge.ui
    .showAlertWithAck("ACK 포함 Alert 예시입니다.")
    .then(function (res) {
      console.log("[Web] showAlertWithAck OK", res);
    })
    .catch(function (err) {
      console.log("[Web] showAlertWithAck FAIL", err);
    });
}
```

1. 사용자가 버튼 클릭 → `sendAlertWithAck()` 실행
2. `pels_android_js_bridge_all.js` 내부:
   - `requestId` 생성
   - payload 에 `requestId` + `channel: "ui"` + `message` 추가
   - `window.PelsAndroidBridge.postMessage("SHOW_NATIVE_ALERT", payloadJson)` 호출
   - `pendingAcks["SHOW_NATIVE_ALERT:requestId"] = { resolve, reject, ... }` 로 Promise 등록

#### 2.2 Android WebView → BridgeHandler

3. 네이티브 WebView 브리지(`PelsWebViewJsBridge`) 가 `onJavascriptMessage("SHOW_NATIVE_ALERT", payloadJson)` 호출
4. `PelsWebViewBridgeHandler`:

```kotlin
override fun onJavascriptMessage(method: String, payload: String?) {
    mainHandler.post {
        when (method) {
            PelsWebViewConfig.METHOD_SHOW_NATIVE_ALERT -> handleShowNativeAlert(payload)
            ...
        }
    }
}
```

5. `handleShowNativeAlert(payload)` 가 JSON 을 파싱하고,
   - `message` 를 추출해
   - Listener (`PelsTestAndroidJsBridgeAllActivity`) 의 `onShowNativeAlert(message, rawPayload)` 를 호출

#### 2.3 Activity 쪽 처리 + ACK 전송

6. `PelsTestAndroidJsBridgeAllActivity`:

```kotlin
override fun onShowNativeAlert(message: String?, rawPayload: String?) {
    runOnUiThread {
        handleShowNativeAlert(rawPayload) // AlertDialog 표시
        sendBridgeAck(
            method = PelsWebViewConfig.METHOD_SHOW_NATIVE_ALERT,
            requestId = extractRequestId(rawPayload),
            status = "OK",
            detail = null
        )
    }
}
```

7. `extractRequestId(rawPayload)`:
   - `JSONObject(rawPayload).optString("requestId", null)` 로 Web 이 보낸 `requestId` 를 꺼낸다.

8. `sendBridgeAck(...)`:

```kotlin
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
webView.evaluateJavascript(js, null)
```

9. 이 JS 가 WebView 안에서 실행되면서, JS 측 `window.PelsNative.onBridgeAck(...)` 가 호출된다.

#### 2.4 Web 측 Promise 완료

10. `pels_android_js_bridge_all.js` 내:

```js
global.PelsNative.onBridgeAck = function (method, requestId, status, detailJson) {
  var key = method + ":" + requestId;
  var entry = pendingAcks[key];
  // ...
  if (status === "OK") {
    entry.resolve({ ok: true, method, requestId, detail });
  } else {
    entry.reject({ ok: false, method, requestId, detail });
  }
};
```

11. 등록해 두었던 Promise 가 `resolve` 되어 Web 코드의 `then(res)` 로 이어진다.
12. 오류나 취소의 경우에는 `status` 를 `"ERROR"` 등으로 보내면 `catch(err)` 로 흐른다.

---

### 3. Input / API 흐름 (요약)

- **Input (`SHOW_NATIVE_INPUT`)**
  - Web: `PelsAndroidBridge.input.requestWithAck(field, value)`
  - Android:
    - Dialog 에서 값을 입력받고 `window.PelsNative.onInputResult(field, value)` 로 Web 필드에 반영
    - 동시에 `sendBridgeAck("SHOW_NATIVE_INPUT", requestId, "OK", { field: field })` 호출
  - Web: Promise `then(res)` 로 ACK 상세 `{ detail: { field: "..." } }` 확인 가능

- **API (`CALL_NATIVE_API`)**
  - Web: `PelsAndroidBridge.api.callWithAck(endpoint, params, method)`
  - Android:
    - 실제 Native API 호출 혹은 샘플 Alert 로 endpoint/method/params 표시
    - `sendBridgeAck("CALL_NATIVE_API", requestId, "OK", { endpoint, method })` 호출
  - Web: API 요청 자체의 최종 성공/실패 여부는 구현에 따라 추가 필드로 전달 가능  
    (예: `detail.statusCode`, `detail.resultCode` 등).

---

### 4. chrome://inspect 에서 양쪽 로그 같이 보기

1. Debug 빌드에서 `PelsWebView.initSettings()` 가  
   `WebView.setWebContentsDebuggingEnabled(true)` 를 호출한다.
2. PC Chrome/Edge 에서 `chrome://inspect/#devices` 접속 → 해당 WebView 의 "inspect" 클릭
3. Console 에서:
   - `[PelsAndroidBridge] sendWithAck ...`
   - `[PelsAndroidBridge] ACK from native ...`
   - `[Web] ... OK/FAIL ...`
   와
   - `AndroidJsBridgeAll onShowNative...`
   - `AndroidJsBridgeAll sendBridgeAck method=... requestId=... status=...`
   을 함께 확인하면,  
   한 번의 호출이 Web → Android → Web 으로 정상 흐르는지 쉽게 검증할 수 있다.

---

### 5. 변경/확장 시 기억해야 할 포인트

1. **method 이름은 PelsWebViewConfig 에서만 관리**
   - `PelsWebViewConfig.METHOD_SHOW_NATIVE_ALERT` 등 상수를 추가/변경하고,
   - JS/Android 양쪽에서 이 상수를 기준으로 맞춘다.
2. **새 method 추가 시**
   - JS: `sendWithAck("NEW_METHOD", {...})` 기반 함수 추가
   - Android:
     - `PelsWebViewBridgeHandler` 에 `when (method)` 분기 추가
     - 해당 Activity 의 Listener 에서 처리 & `sendBridgeAck("NEW_METHOD", ...)` 호출
3. **ACK 가 안 오면 항상 ACK_TIMEOUT**
   - ACK Timeout 은 “Android 가 `onBridgeAck` 를 호출하지 않았다”는 의미
   - 먼저 Activity 쪽에서 `sendBridgeAck` 호출이 빠진 곳이 없는지 확인한다.

이 개요 문서와 함께 각 세부 `.md` 문서를 보면,  
Web·Android 팀 모두가 A형 ALL JS Bridge 의 전체 구조와 변경 포인트를 쉽게 파악할 수 있다.

