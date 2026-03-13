## Web-only 디버깅 가이드 (pels_android_js_bridge_all.js, 안드로이드 단말 없이)

이 문서는 **Android 단말 / WebView 없이도**  
`pels_android_js_bridge_all.js` 를 HTML/JSP 페이지에서 **정상 호출·디버깅·동작 확인** 할 수 있는 방법을 정리한다.

- 대상 JS: `pels_mobile_aos/src/main/assets/pels_android_js_bridge_all.js`
- 대상 HTML 예시: `pels_mobile_aos/src/main/assets/test_pels_android_js_bridge_all.html`

핵심 아이디어는:

1. 브라우저(Chrome/Edge)에서 직접 HTML을 띄우고,
2. **가짜 Android 브리지** (`window.PelsAndroidBridge.postMessage`) 와  
   **가짜 ACK 콜백** (`window.PelsNative.onBridgeAck`) 을 JavaScript 로 만들어,
3. 브리지가 보내는 payload 와 Promise 흐름을 **브라우저 Console 에서 확인**하는 것이다.

---

### 1. 기본 HTML 세팅 (로컬 or 서버)

#### 1.1 최소 HTML 뼈대

Android 없이도 브라우저에서 바로 열 수 있는 HTML 예시는 다음과 같다.

```html
<!DOCTYPE html>
<html lang="ko">
<head>
  <meta charset="UTF-8" />
  <title>PelsAndroid JS Bridge (Web-only)</title>
  <script src="pels_android_js_bridge_all.js"></script>
</head>
<body>
  <button onclick="sendAlertWithAck()">[ACK] Alert 테스트</button>

  <script>
    // 여기에서 mock 브리지 · ACK 콜백을 구성하고,
    // PelsAndroidBridge.*WithAck 함수를 호출한다.
  </script>
</body>
</html>
```

> 실제 프로젝트에서는 JSP/템플릿으로 변환해도 상관없다.  
> 중요한 것은 `pels_android_js_bridge_all.js` 를 include 한 뒤,  
> 아래에 나오는 mock 코드를 넣을 수 있으면 된다.

---

### 2. 안드로이드 없이도 동작시키기 위한 “가짜 브리지” 만들기

`pels_android_js_bridge_all.js` 는 **전제**로:

- `window.PelsAndroidBridge.postMessage(method, payloadJson)` 가 존재한다고 가정한다.

브라우저 단독 실행 시에는 이 객체가 없으므로, **Web-only 테스트용 mock** 을 하나 만든다.

```js
// 1) 가짜 Android 브리지 생성
window.PelsAndroidBridge = {
  postMessage: function (method, payloadJson) {
    console.log("[MockNative] postMessage called:", method, payloadJson);

    // 여기에서 payloadJson 을 파싱한 뒤,
    // 실제 안드로이드가 할 일을 "흉내" 내고,
    // 마지막에 onBridgeAck(...) 를 직접 호출해 준다.

    try {
      var payload = payloadJson ? JSON.parse(payloadJson) : null;
      console.log("[MockNative] parsed payload:", payload);

      // 아주 단순한 예: 300ms 후에 ACK OK 응답
      setTimeout(function () {
        if (window.PelsNative && typeof window.PelsNative.onBridgeAck === "function") {
          window.PelsNative.onBridgeAck(
            method,
            payload && payload.requestId ? payload.requestId : "",
            "OK",
            JSON.stringify({ mock: true, note: "Web-only ACK" })
          );
        }
      }, 300);
    } catch (e) {
      console.error("[MockNative] payload parse error", e);
    }
  }
};
```

이렇게 해 두면:

1. `pels_android_js_bridge_all.js` 가 로드될 때,  
   `window.PelsAndroidBridge.postMessage` 를 발견하고 내부 초기화가 진행된다.
2. 이후 `PelsAndroidBridge.ui.showAlertWithAck(...)` 등을 호출하면
   - 실제 Android 대신 위 **MockNative** 가 `postMessage` 를 받아서 Console 에 찍는다.
   - `setTimeout` 으로 `window.PelsNative.onBridgeAck(...)` 를 호출해 줌으로써  
     Web 의 Promise 가 `then` 으로 이어진다.

---

### 3. Web-only 환경에서 ACK Promise 흐름 확인하기

#### 3.1 전체 예제 스크립트

HTML 내 `<script>` 에 다음과 같이 배치할 수 있다.

```js
// 1) Mock Native Bridge
window.PelsAndroidBridge = {
  postMessage: function (method, payloadJson) {
    console.log("[MockNative] postMessage:", method, payloadJson);

    var payload = null;
    try {
      payload = payloadJson ? JSON.parse(payloadJson) : null;
    } catch (e) {
      console.error("[MockNative] JSON parse error", e);
    }

    console.log("[MockNative] parsed payload:", payload);

    // 500ms 뒤에 OK ACK 응답 보내기
    setTimeout(function () {
      if (window.PelsNative && typeof window.PelsNative.onBridgeAck === "function") {
        window.PelsNative.onBridgeAck(
          method,
          payload && payload.requestId ? payload.requestId : "",
          "OK",
          JSON.stringify({ mock: true, method: method })
        );
      }
    }, 500);
  }
};

// 2) PelsNative 네임스페이스 준비 (테스트용)
window.PelsNative = window.PelsNative || {};
// onBridgeAck 는 pels_android_js_bridge_all.js 가 덮어쓴다.

// 3) Web 테스트용 함수
function sendAlertWithAck() {
  PelsAndroidBridge.ui
    .showAlertWithAck("Web-only 테스트")
    .then(function (res) {
      console.log("[Web] showAlertWithAck OK", res);
    })
    .catch(function (err) {
      console.log("[Web] showAlertWithAck FAIL", err);
    });
}
```

이 상태에서 브라우저에서 HTML 을 열고,  
개발자 도구(Console)를 띄운 뒤 버튼을 누르면:

- `[MockNative] postMessage: SHOW_NATIVE_ALERT ...`
- `[MockNative] parsed payload: ...`
- `[PelsAndroidBridge] ACK from native ...`
- `[Web] showAlertWithAck OK ...`

와 같은 로그 흐름을 **Android 없이도** 그대로 확인할 수 있다.

---

### 4. 타임아웃 / 에러 케이스도 Web-only로 재현하기

Mock 코드를 조금 수정하면 **ACK_TIMEOUT, ERROR** 등도 쉽게 재현할 수 있다.

#### 4.1 ACK_TIMEOUT 재현

`setTimeout` 안에서 `onBridgeAck` 를 전혀 호출하지 않으면  
`pels_android_js_bridge_all.js` 내 타임아웃(기본 10초)이 작동한다.

```js
window.PelsAndroidBridge = {
  postMessage: function (method, payloadJson) {
    console.log("[MockNative] postMessage:", method, payloadJson);
    // onBridgeAck 를 호출하지 않음 → 일정 시간 뒤 ACK_TIMEOUT 발생
  }
};
```

Web 코드에서:

```js
PelsAndroidBridge.api
  .callWithAck("/v1/example", { code: "ACK01" }, "GET")
  .catch(function (err) {
    console.log("EXPECT TIMEOUT:", err); // err.reason === "ACK_TIMEOUT"
  });
```

#### 4.2 ERROR 상태 재현

`onBridgeAck` 호출 시 `status` 를 `"ERROR"` 등으로 넘기면 된다.

```js
setTimeout(function () {
  if (window.PelsNative && typeof window.PelsNative.onBridgeAck === "function") {
    window.PelsNative.onBridgeAck(
      method,
      payload && payload.requestId ? payload.requestId : "",
      "ERROR",
      JSON.stringify({ mock: true, reason: "SAMPLE_ERROR" })
    );
  }
}, 300);
```

Web 코드에서:

```js
.catch(function (err) {
  // err.detail.reason === "SAMPLE_ERROR" 등으로 확인 가능 (프로젝트 규약에 따라)
});
```

---

### 5. 로컬에서 HTML 띄우는 방법

#### 5.1 파일 더블클릭(간단)

1. `test_pels_android_js_bridge_all.html` 을 별도 복사 or 신규 HTML 으로 저장
2. 브라우저에서 파일을 더블클릭하여 열기 (`file:///...` 경로)

> 주의: 경로 기준이 `file://` 이기 때문에 `pels_android_js_bridge_all.js` 의 상대경로가 맞는지 확인 필요.

#### 5.2 간단한 로컬 서버 (추천)

루트 디렉터리에서 Python 내장 서버 등을 사용해 띄운다.

```bash
cd /path/to/webroot
python -m http.server 8000
```

이후 브라우저에서:

```text
http://localhost:8000/test_pels_android_js_bridge_all.html
```

으로 접근하면 된다.

---

### 6. Web-only 디버깅용 체크리스트

1. **HTML 에 `pels_android_js_bridge_all.js` 가 제대로 로드되는지**  
   - 네트워크 탭에서 200 OK 인지 확인.
2. **`window.PelsAndroidBridge.postMessage` mock 이 먼저 정의되었는지**  
   - Console 에서 `window.PelsAndroidBridge` 입력 → 객체/함수 존재 확인.
3. **버튼 클릭 시 Console 로그 흐름 확인**  
   - `[MockNative] postMessage ...`  
   - `[PelsAndroidBridge] sendWithAck ...`  
   - `[PelsAndroidBridge] ACK from native ...`  
   - `[Web] ... OK/FAIL ...`
4. **타임아웃/에러 시나리오도 mock 으로 재현**  
   - onBridgeAck 호출을 생략하거나, `status: "ERROR"` 로 강제.
5. **Android 통합 전, Web 로직만 먼저 검증**  
   - JSON payload 구조, Promise 처리, UI 반응(버튼 비활성화/로딩표시 등)을  
     단독 Web 환경에서 먼저 안정화시킨 후 Android 팀과 연동한다.

이 가이드를 따르면, Web 작업자는 **Android 단말 없이도**  
`pels_android_js_bridge_all.js` 기반 JS Bridge 호출이 올바르게 동작하는지  
충분히 확인하고 디버깅할 수 있다.

