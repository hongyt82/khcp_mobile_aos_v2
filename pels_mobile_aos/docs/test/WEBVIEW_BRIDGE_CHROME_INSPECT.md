## PelsTestWebViewBridgeActivity WebView 디버깅 (chrome://inspect)

이 문서는 `PelsTestWebViewBridgeActivity` 에서 사용하는 `PelsWebView` 를  
데스크톱 Chrome 의 DevTools(`chrome://inspect`) 로 **실시간 디버깅**하는 절차를 정리한 것이다.

대상 코드:

- Activity: `pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestWebViewBridgeActivity.kt`
- WebView: `pels_mobile_aos/src/main/java/com/pels/mobile/views/webview/PelsWebView.kt`
- 테스트 HTML: `assets/test_webview_bridge.html`
- Android → Web 콜백 예시: `window.PelsTestBridge.onNativeValue(...)`
- Web → Android 브리지: `PelsWebViewJsBridge` / `PelsWebViewBridgeHandler`

---

## 1. 개요: 왜 chrome://inspect 를 쓰는가

`PelsTestWebViewBridgeActivity` 는 JS Bridge 연동을 테스트하는 전용 화면이다.

- HTML/JS 와 Android 네이티브가 교환하는 **payload, JS 에러, DOM 상태** 등을 눈으로 보고 싶을 때,
- 실제 단말에서 돌아가는 WebView 를 데스크톱 Chrome 으로 열어:
  - Console 로그 / Network / Elements / Sources 탭 등을 확인할 수 있다.
  - JS 코드를 직접 수정해 주입(evaluate)해 보며 **JS ↔ Android Bridge 규약**을 검증할 수 있다.

---

## 2. 사전 준비

### 2.1 Android 앱 쪽: WebView 디버깅 허용

이 프로젝트의 공용 WebView 는 `PelsWebView` 이다.

```120:191:pels_mobile_aos/src/main/java/com/pels/mobile/views/webview/PelsWebView.kt
class PelsWebView @JvmOverloads constructor(...) : WebView(context, attrs, defStyleAttr) {
    init {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "init: PelsWebView created")
        initSettings()
        initClients()
        addJavascriptInterface(jsBridge, PelsWebViewConfig.JS_BRIDGE_NAME)
    }
    ...
}
```

Chrome DevTools 로 디버깅하려면 **앱 프로세스에서 `WebView.setWebContentsDebuggingEnabled(true)` 가 호출**되어 있어야 한다.

> 권장 위치 (디버그 빌드 한정):
>
> - `PelsAppX.onCreate()` 또는 별도 `DebugInitializer` 에서  
>   `if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)` 호출

이 설정이 포함된 디버그 빌드가 단말에 설치되어 있어야 chrome://inspect 에 WebView 가 노출된다.

### 2.2 단말 / PC 설정

- 단말(실기기):
  - 개발자 옵션 활성화
  - USB 디버깅 켜기
- PC:
  - Chrome 설치 (최신 버전 권장)
  - Android SDK / `adb` 사용 가능 상태

연결 확인:

```bash
adb devices
```

- 실행 결과에 개발 단말이 `device` 상태로 표시되어야 한다.

---

## 3. PelsTestWebViewBridgeActivity 띄우기

1. 앱을 디버그 빌드로 설치/실행.
2. **Test Mode 진입**:
   - 이 프로젝트는 `PelsTestEntryTrigger` 를 통해 테스트 전용 Activity 로 진입한다.
   - 일반적인 패턴:
     - 로그인 화면 하단 로고 롱프레스 → 비밀번호 입력 → `PelsTestActivity` 로 이동
3. `PelsTestActivity` 화면에서:
   - `WebView JS Bridge 예시` 섹션의 버튼을 눌러  
     **`PelsTestWebViewBridgeActivity`** 로 진입한다.
4. 진입 시점에 내부적으로:

```1:105:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestWebViewBridgeActivity.kt
val webView: PelsWebView = binding.webView
webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE
...
webView.loadUrl("file:///android_asset/test_webview_bridge.html")
```

- 로컬 assets HTML 이 WebView 에 로드된다.
- 이 시점에 chrome://inspect 에도 해당 WebView 가 뜨게 된다.

---

## 4. chrome://inspect 로 접속하기

1. PC Chrome 에서 주소창에 입력:

   ```text
   chrome://inspect/#devices
   ```

2. 상단에 `Discover USB devices` 가 체크되어 있는지 확인.
3. `adb devices` 로 인식된 안드로이드 단말이 있다면,  
   `Remote Target` 영역에 **앱 이름 + WebView 인스턴스 목록**이 보인다.
   - 예: `com.pels.mobile` 아래에
     - `file:///android_asset/test_webview_bridge.html`
4. 해당 항목 오른쪽의 **"inspect" 버튼**을 클릭하면 DevTools 창이 열린다.

---

## 5. DevTools 에서 볼 수 있는 것들

### 5.1 Elements / Styles

- 테스트 HTML DOM 구조를 확인할 수 있다.
- 클래스/스타일 수정 → 레이아웃이 어떻게 변하는지 실시간으로 볼 수 있다.
- WebView 가 로컬 assets 파일(`file:///android_asset/...`)을 로드하므로,
  - 리소스 경로, 이미지, 버튼 DOM 위치 등을 확인하기에 좋다.

### 5.2 Console

- `console.log` 출력 / JS 에러 / 경고 등을 모두 볼 수 있다.
- JS Bridge 호출 테스트:
  - HTML/JS 코드에서 `window.PelsTestBridge` 같은 객체를 통해 Android로 요청을 보내는 경우,
  - 콘솔에서 직접 함수를 호출하여 **Web → Android 메시지**를 시험해 볼 수 있다.
- 예시 (실제 HTML 내용에 따라 달라짐, 개념 예시):

```js
// Web → Android JS Bridge 호출 (예상 형태)
window.PelsTestBridge.postMessage("SHOW_NATIVE_ALERT", JSON.stringify({ message: "테스트" }));
```

→ Android 쪽 `PelsWebViewJsBridge` → `PelsWebViewBridgeHandler` →  
`PelsTestWebViewBridgeActivity` 의 리스너 `onShowNativeAlert` 를 거쳐,  
`PelsAppAlertDialog.showJsAlert(...)` 가 호출되는 흐름을 검증할 수 있다.

### 5.3 Network

- WebView 가 외부 URL 을 호출할 경우, Network 탭에서 요청/응답을 관찰할 수 있다.
- 이 테스트 화면은 기본적으로 `file:///android_asset/...` 만 로드하지만,
  - JS 에서 XHR/fetch 를 호출하는 경우에도 여기서 확인 가능.

### 5.4 Sources

- `test_webview_bridge.html` 과 그 안에 포함된 JS 소스를 확인할 수 있다.
- 브레이크포인트를 걸어 JS 실행 흐름을 step-by-step 으로 따라갈 수 있다.
- 단, DevTools 에서 수정한 JS 는 **일시적인 override** 이며,  
  실제 assets 파일은 변경되지 않는다(테스트 용도).

---

## 6. PelsTestWebViewBridgeActivity 와 연계된 로그 확인

`PelsTestWebViewBridgeActivity` 는 JS Bridge 이벤트를 수신할 때마다 **로그를 남긴다**.

```66:99:pels_mobile_aos/src/main/java/com/pels/mobile/test/actdetail/PelsTestWebViewBridgeActivity.kt
override fun onShowNativeAlert(message: String?, rawPayload: String?) {
    PelsAppLog.d(
        PelsLogTags.WEB_VIEW,
        "TestBridge onShowNativeAlert message=$message payload=${rawPayload?.take(200)}"
    )
    ...
}
```

- 따라서, chrome://inspect 로 JS 를 조작하면서,
  - Android Studio 의 Logcat 에서 `PelsLogTags.WEB_VIEW` 필터로 로그를 함께 보는 것이 좋다.
- Web → Android 메시지 흐름을 디버깅할 때:
  1. DevTools Console 에서 Bridge 호출
  2. Android Logcat 에서 브리지 핸들러 로그 확인
  3. 필요 시 네이티브 처리 코드(`handleShowNativeAlert`, `handleShowNativeInput`, `handleCallNativeApi`)를 같이 살펴본다.

---

## 7. 전체 흐름 정리 (작업자용 체크리스트)

1. **디버그 빌드에서 WebView 디버깅 허용**
   - `if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)` 적용 여부 확인
2. **단말 준비**
   - 개발자 옵션 + USB 디버깅 활성화
   - `adb devices` 로 연결 확인
3. **앱에서 Test Mode → PelsTestWebViewBridgeActivity 진입**
   - 로그인 로고 롱프레스 → 비번 입력 → `PelsTestActivity` → WebView Bridge 테스트 버튼
4. **PC Chrome 에서 `chrome://inspect` 열기**
   - `Remote Target` 아래 `file:///android_asset/test_webview_bridge.html` 등 WebView 선택
   - "inspect" 클릭으로 DevTools 열기
5. **DevTools 로 WebView 디버깅**
   - Elements/Console/Network/Sources 탭 활용
   - JS Bridge 호출을 Console 에서 직접 실행해 Android 쪽 반응 확인
6. **Android Studio Logcat 병행 확인**
   - 태그: `WEB_VIEW` (=`PelsLogTags.WEB_VIEW`)
   - Bridge 이벤트, 에러, Alert/입력 요청 흐름 추적

이 과정을 통해 `PelsTestWebViewBridgeActivity` 와 WebView/JS Bridge 관련 이슈를  
실제 단말 환경에서 **웹 개발자와 유사한 경험(DevTools)** 으로 디버깅할 수 있다.

