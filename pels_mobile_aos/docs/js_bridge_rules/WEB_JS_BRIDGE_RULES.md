## Web JS Bridge 규약 (ALL / ACK 전용)

이 문서는 **ACK / Promise 전용 브리지** 기준으로 Web 쪽에서 따라야 할 규약을 정리한다.  
대상 파일:

- `pels_mobile_aos/src/main/assets/pels_android_js_bridge_all.js`
- `pels_mobile_aos/src/main/assets/test_pels_android_js_bridge_all.html`

ALL 버전은 **기본 브리지 JS 없이**, Android 네이티브가 주입한 `window.PelsAndroidBridge.postMessage(...)` 만을 이용해 ACK / Promise 패턴을 제공한다.

---

### 1. include 구조

`test_pels_android_js_bridge_all.html` 기준:

```html
<script src="pels_android_js_bridge_all.js"></script>
```

추가로 다른 JS 브리지 파일(`pels_android_js_bridge.js`, `pels_android_js_bridge_ack.js`)을 include 하지 않는다.

전제:

- Android 쪽 WebView 에서 **네이티브 브리지 객체**를 주입해야 한다.
  - 이름: `window.PelsAndroidBridge`
  - 메서드: `postMessage(method: string, payloadJson: string | null)`

---

### 2. Web → Android 호출 API (ACK / Promise 전용)

A형 브리지는 **ACK / Promise 기반 고수준 함수만** 제공한다.

```js
PelsAndroidBridge.ui.showAlertWithAck(message);
PelsAndroidBridge.input.requestWithAck(field, value);
PelsAndroidBridge.api.callWithAck(endpoint, params, method);
```

특징:

- 세 함수 모두 `Promise` 를 반환한다.
- Android 쪽에서 `window.PelsNative.onBridgeAck(...)` 를 호출하면:
  - 성공(`status === "OK"`) → `then(res)` 호출
  - 실패/에러/취소 등 → `catch(err)` 호출

사용 예(`test_pels_android_js_bridge_all.html`):

```js
PelsAndroidBridge.api
  .callWithAck("/v1/example", { code: "ACK01", date: "2026-03-13" }, "GET")
  .then(function (res) {
    console.log("[Web] api.callWithAck OK", res);
  })
  .catch(function (err) {
    console.log("[Web] api.callWithAck FAIL", err);
  });
```

---

### 3. Web → Android JSON 규격 (공통 규칙)

`pels_android_js_bridge_all.js` 는 내부에서 `requestId` 를 생성하여 payload 에 자동 추가한다.  
Web 작업자는 **비즈니스 필드(field, endpoint, params 등)** 만 설정하면 된다.

#### 3.1 공통 필드

```json
{
  "requestId": "...",          // 브리지에서 자동 생성
  "channel": "ui|input|api",   // 선택 (UI / 입력 / API 용도 분류)
  "...": "각 method 별 필드"
}
```

#### 3.2 SHOW_NATIVE_ALERT (ui.showAlertWithAck)

```json
{
  "requestId": "...",
  "channel": "ui",
  "message": "표시할 문자열"
}
```

#### 3.3 SHOW_NATIVE_INPUT (input.requestWithAck)

```json
{
  "requestId": "...",
  "channel": "input",
  "field": "필드명 또는 ID",
  "value": "현재 값"
}
```

#### 3.4 CALL_NATIVE_API (api.callWithAck)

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

payload 객체에는 **JSON 직렬화 가능한 데이터(문자열, 숫자, boolean, 단순 객체/배열)** 만 넣어야 한다.  
함수, DOM 객체, 순환 참조 등은 금지.

---

### 4. Android → Web ACK 규약 (ALL / ACK 공통)

Android 처리가 끝나면 Web 측 Promise 를 완료하기 위해 **다음 함수를 호출**해야 한다.  
현재 ALL(A형) 기준으로는 `PelsTestAndroidJsBridgeAllActivity` 가 Alert/Input/API 처리 후 이 함수를 호출한다.

```js
window.PelsNative.onBridgeAck(method, requestId, status, detailJson);
```

각 파라미터:

- `method`:
  - `"SHOW_NATIVE_ALERT"`
  - `"SHOW_NATIVE_INPUT"`
  - `"CALL_NATIVE_API"`
- `requestId`: Web 이 보낸 payload 의 `requestId` 와 동일한 값
- `status`: `"OK"` 또는 `"ERROR"`·`"CANCELLED"` 등 프로젝트 합의 문자열
- `detailJson`: 선택적 JSON 문자열(필요 시 endpoint, method, 결과 코드 등)

`pels_android_js_bridge_all.js` 는 내부에서:

```js
var key = method + ":" + requestId;
var entry = pendingAcks[key];
// ...
if (status === "OK") {
  entry.resolve({ ok: true, method, requestId, detail });
} else {
  entry.reject({ ok: false, method, requestId, detail });
}
```

형태로 Promise 를 resolve / reject 한다.

---

### 5. chrome://inspect 로 동작 확인

`test_pels_android_js_bridge_all.html` 를 사용할 때 Console 에는 다음 로그들이 출력된다.

- 전송:
  - `[PelsAndroidBridge] sendWithAck ...`
- ACK 수신:
  - `[PelsAndroidBridge] ACK from native ...`
- 타임아웃:
  - `[PelsAndroidBridge] ACK TIMEOUT ...`

Chrome / Edge 에서:

1. `chrome://inspect/#devices` 접속
2. Android 단말 WebView 선택 → "inspect"
3. Console 탭에서 위 로그들로 **전송 → ACK → 타임아웃** 흐름을 추적

---

### 6. Web 작업자 체크리스트

1. **include 확인**
   - 반드시 `pels_android_js_bridge_all.js` 만 include (기존 JS 브리지와 혼용하지 않기).
2. **`*WithAck` 만 사용**
   - `showAlertWithAck` / `requestWithAck` / `callWithAck` 외 직접 `postMessage` 를 호출하지 않기.
3. **Promise 처리**
   - 모든 호출에 대해 `.then` / `.catch` 로 성공/실패/타임아웃(`ACK_TIMEOUT`) 처리.
4. **payload 규약 준수**
   - 위 JSON 규격을 따르고, Web·Android 팀 간에 새 필드 추가 시 사전 합의.
5. **문제 발생 시 Console 먼저 확인**
   - `sendWithAck` / `ACK from native` / `ACK TIMEOUT` 로그를 기준으로 어디에서 끊겼는지 파악.

