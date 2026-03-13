## Web 작업자용 JS Bridge A형 구현 가이드 (pels_android_js_bridge_all.js)

이 문서는 **Web 작업자**가 `pels_android_js_bridge_all.js` 를 사용할 때
- HTML / JSP 에서 어떻게 include 하고,
- 기존 함수를 어떻게 호출하며,
- **새 함수를 추가·변경할 때 무엇을 해야 하는지**

를 **최대한 직관적으로** 설명하기 위한 가이드이다.

대상:

- JS: `pels_mobile_aos/src/main/assets/pels_android_js_bridge_all.js`
- 예시 HTML: `pels_mobile_aos/src/main/assets/test_pels_android_js_bridge_all.html`

> 전제: Android 쪽에서 WebView 에 `window.PelsAndroidBridge.postMessage(method, payloadJson)` 네이티브 브리지를 미리 주입해 둔다.

---

### 1. HTML / JSP 에서 기본 세팅

#### 1.1 공통 head 영역 예시

HTML 또는 JSP 의 `<head>` 안에 다음 한 줄만 추가한다.

```html
<script src="/assets/pels_android_js_bridge_all.js"></script>
```

경로는 프로젝트 구조에 맞게 조정한다. 중요한 점은:

- **이 파일만** 넣는다. (기존 `pels_android_js_bridge.js`, `pels_android_js_bridge_ack.js` 와 섞지 않는다.)
- 이 한 줄이 들어가면 **전역 객체** `window.PelsAndroidBridge` 가 자동으로 준비된다.

#### 1.2 JSP 예시 (간단)

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" %>
<!DOCTYPE html>
<html lang="ko">
<head>
  <meta charset="UTF-8" />
  <title>Android JS Bridge A형 테스트</title>
  <script src="${pageContext.request.contextPath}/static/js/pels_android_js_bridge_all.js"></script>
</head>
<body>
  <!-- 여기서 PelsAndroidBridge.*WithAck 함수 사용 -->
</body>
</html>
```

---

### 2. 이미 준비된 함수들 (그대로 쓰기)

`pels_android_js_bridge_all.js` 가 만들어 주는 기본 함수는 다음 세 가지이다.

```js
PelsAndroidBridge.ui.showAlertWithAck(message);
PelsAndroidBridge.input.requestWithAck(field, value);
PelsAndroidBridge.api.callWithAck(endpoint, params, method);
```

모두 **Promise** 를 반환하므로 `then` / `catch` 만 기억하면 된다.

#### 2.1 Alert 예시

```js
function onClickAlert() {
  PelsAndroidBridge.ui
    .showAlertWithAck("안드로이드 Alert 테스트입니다.")
    .then(function (res) {
      console.log("[Web] Alert ACK OK", res);
    })
    .catch(function (err) {
      console.log("[Web] Alert ACK FAIL", err);
    });
}
```

#### 2.2 입력 요청 예시

```js
function onClickInput() {
  var current = document.getElementById("sampleInput").value;

  PelsAndroidBridge.input
    .requestWithAck("sampleInput", current)
    .then(function (res) {
      console.log("[Web] Input ACK OK", res);
      // Android 쪽에서 window.PelsNative.onInputResult(field, value) 를 호출하면
      // 해당 input 값은 별도로 Web 필드에 반영된다.
    })
    .catch(function (err) {
      console.log("[Web] Input ACK FAIL", err);
    });
}
```

#### 2.3 API 호출 예시

```js
function onClickApi() {
  PelsAndroidBridge.api
    .callWithAck("/v1/example", { code: "ACK01", date: "2026-03-13" }, "GET")
    .then(function (res) {
      console.log("[Web] API ACK OK", res);
    })
    .catch(function (err) {
      console.log("[Web] API ACK FAIL", err);
    });
}
```

> **포인트:**  
> - 공통 패턴: `PelsAndroidBridge.xxx.yyyWithAck(...).then(...).catch(...);`  
> - 내부에서 `requestId` 를 자동으로 달고 보내기 때문에, Web 쪽에서 ID 를 신경 쓸 필요는 없다.

---

### 3. 새로운 함수를 추가하고 싶을 때 (A형 패턴)

여기서부터가 **실제 Web 작업자가 헷갈리기 쉬운 부분**이다.  
“새 기능용 JS 함수를 어떻게 만들고, Android 와는 무엇을 먼저 맞춰야 하는가?”

#### 3.1 작업 순서 한 눈에 보기

1. **Android·Web 팀이 먼저 합의**:
   - method 이름 (예: `"OPEN_NATIVE_SCREEN"`)
   - JSON 구조 (필드 이름, 타입)
   - ACK 시 `status`·`detailJson` 에 들어갈 내용
2. **Android 쪽 구현**:
   - `PelsWebViewBridgeHandler` 에 새로운 method 분기 추가 (또는 별도 처리 코드)
   - 해당 Activity/Fragment 에 Listener 구현 추가
   - 필요 시 `window.PelsNative.onBridgeAck(...)` 호출 위치 정의 (ACK 버전일 때)
3. **Web 쪽 구현 (이 문서의 주제)**:
   - `pels_android_js_bridge_all.js` 에 새 `sendWithAck` 래퍼 함수 정의
   - HTML/JSP 에서 그 함수를 부르는 래핑 함수 작성
   - Console·chrome://inspect 로 확인

#### 3.2 예시: 새로운 method `OPEN_NATIVE_SCREEN` 추가

**(1) JSON 설계 예시**

```json
{
  "requestId": "...",
  "channel": "ui",
  "screen": "DETAIL",
  "docNo": "DOC-0001"
}
```

- method: `"OPEN_NATIVE_SCREEN"`
- 필수 필드:
  - `screen`: 어떤 화면을 열지 구분 (예: `"DETAIL"`, `"LIST"`)
  - `docNo`: 문서 번호

**(2) JS 브리지 내부(pels_android_js_bridge_all.js)에 함수 추가**

> 실제 수정은 보통 Android 팀 또는 공용 브리지 담당자가 진행하지만,  
> Web 작업자가 의도를 이해할 수 있도록 형태만 보여준다.

```js
// 예시: ui.openNativeScreenWithAck 추가
bridge.ui.openNativeScreenWithAck = function (screen, docNo) {
  return sendWithAck("OPEN_NATIVE_SCREEN", {
    channel: "ui",
    screen: String(screen != null ? screen : ""),
    docNo: String(docNo != null ? docNo : "")
  });
};
```

**(3) HTML / JSP 에서 사용하는 코드**

```js
function onClickOpenDetail() {
  PelsAndroidBridge.ui
    .openNativeScreenWithAck("DETAIL", "DOC-0001")
    .then(function (res) {
      console.log("[Web] OPEN_NATIVE_SCREEN ACK OK", res);
    })
    .catch(function (err) {
      console.log("[Web] OPEN_NATIVE_SCREEN ACK FAIL", err);
    });
}
```

**핵심은 3가지뿐이다.**

1. **method 이름**: `"OPEN_NATIVE_SCREEN"`
2. **payload 구조**: `{ channel: "ui", screen: "...", docNo: "..." }`
3. **Promise 처리**: `.then(res)` / `.catch(err)`

---

### 4. payload 를 바꾸고 싶을 때 (필드 추가/변경)

기존 함수에 JSON 필드를 하나 더 넣고 싶을 때도 패턴은 같다.

예를 들어, `callWithAck` 에 `userId` 를 추가하고 싶다면:

1. Android·Web 간에 새 필드 이름·의미·필수 여부 합의:  
   - 필드: `userId: string`
   - 의미: “요청을 보낸 사용자 ID”
2. JS 브리지 내부에서 payload 에 필드 추가:

```js
bridge.api.callWithAck = function (endpoint, params, method, userId) {
  return sendWithAck("CALL_NATIVE_API", {
    channel: "api",
    endpoint: String(endpoint != null ? endpoint : ""),
    method: String(method != null ? method : "GET"),
    params: params || {},
    userId: String(userId != null ? userId : "")
  });
};
```

3. HTML/JSP 사용 코드도 인자 하나 추가:

```js
PelsAndroidBridge.api
  .callWithAck("/v1/example", { code: "ACK01" }, "GET", "user-1234")
  .then(...)
  .catch(...);
```

4. Android 쪽 `PelsWebViewBridgeHandler.handleCallNativeApi` 또는
   해당 Activity 에서 `JSONObject` 로 `userId` 를 읽어 사용.

> **주의:** 기존 호출부에 영향이 없는지 반드시 확인해야 한다.  
> 기존 호출부가 많다면 새 필드를 optional 로 처리하는지(Android 측)도 함께 합의한다.

---

### 5. 에러 / 타임아웃을 Web 쪽에서 보는 방법

`pels_android_js_bridge_all.js` 는 에러 상황을 아래처럼 Promise reject 값에 담는다.

- 전송 실패:

```js
{ ok: false, method: "CALL_NATIVE_API", requestId: "...", reason: "SEND_FAILED" }
```

- 중복 호출 억제:

```js
{ ok: false, method: "...", requestId: "...", reason: "DUPLICATE_SUPPRESSED" }
```

- ACK 타임아웃:

```js
{ ok: false, method: "...", requestId: "...", reason: "ACK_TIMEOUT" }
```

Web 코드 예시:

```js
PelsAndroidBridge.api
  .callWithAck("/v1/example", { code: "ACK01" }, "GET")
  .then(function (res) {
    if (!res.ok) {
      console.log("ACK OK 이지만 ok=false 사례 (프로젝트 규약에 따라 처리)", res);
      return;
    }
    console.log("정상 처리", res);
  })
  .catch(function (err) {
    console.error("브리지 호출 실패 또는 타임아웃", err);
    // err.reason 값을 보고 UI 에 메시지 표시 등 처리
  });
```

---

### 6. Web 작업자용 요약 체크리스트 (A형)

1. **include**
   - `<script src=".../pels_android_js_bridge_all.js"></script>` 한 줄이면 끝.
2. **기본 함수 사용**
   - Alert: `PelsAndroidBridge.ui.showAlertWithAck(...)`
   - Input: `PelsAndroidBridge.input.requestWithAck(...)`
   - API: `PelsAndroidBridge.api.callWithAck(...)`
3. **새 기능 추가 시**
   - Android·Web 팀이 먼저 **method 이름 / JSON 구조 / ACK status/detail 규약** 확정
   - 공용 JS(`pels_android_js_bridge_all.js`) 에 `sendWithAck("NEW_METHOD", {...})` 기반 함수 추가
   - 화면(JS)에서 그 함수를 불러 `then` / `catch` 처리
4. **JSON 규약**
   - `requestId`·`channel` 은 브리지에서 자동 처리 (직접 손대지 않기)
   - 비즈니스 필드만 깨끗한 JSON(문자열/숫자/boolean/객체/배열)으로 구성
5. **디버깅**
   - Chrome/Edge `chrome://inspect/#devices` → Console 에서
     - `[PelsAndroidBridge] sendWithAck ...`
     - `[PelsAndroidBridge] ACK from native ...`
     - `[PelsAndroidBridge] ACK TIMEOUT ...`
     로그를 먼저 확인.

이 가이드를 기준으로, Web 작업자는 **“어떤 method 이름으로, 어떤 JSON 을 보내고, Promise 결과를 어떻게 처리할지”** 에만 집중하면 된다.  
나머지(브리지 내부 구조, requestId 관리, 타임아웃 등)는 `pels_android_js_bridge_all.js` 에서 자동으로 처리한다.

