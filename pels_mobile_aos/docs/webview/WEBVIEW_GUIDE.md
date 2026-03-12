# WebView 기반 지침서 화면 (PelsWebView · PelsGuideFragment)

지침서 메뉴는 기존 RecyclerView 목록 대신 **WebView 기반 메인 화면**으로 구성되어 있으며,
앱 공용 WebView 프레임(`PelsWebView`) + `PelsGuideFragment` 조합으로 동작한다.

---

## 1. 구성 개요

| 구분 | 경로 | 설명 |
|------|------|------|
| **공용 WebView** | `com.pels.mobile.views.webview.PelsWebView` | 공통 설정·에러 처리·JavaScript 브리지 포함 WebView 서브클래스 |
| **지침서 Fragment** | `com.pels.mobile.fragments.menu.PelsGuideFragment` | 지침서 메뉴 전용 Fragment. 상단 Web 내비게이션 + WebView 컨테이너 |
| **공용 본문 레이아웃** | `res/layout/include_webview_with_loading_error.xml` | WebView + 로딩 + 에러 레이아웃 공용 프레임 (다른 웹뷰 화면에서 include 로 재사용) |
| **지침서 레이아웃** | `res/layout/fragment_guide.xml` | 상단 버튼 행 + `<include>` 로 공용 본문 사용 |
| **네트워크 설정** | `res/xml/network_security_config.xml` | `218.157.239.4` HTTP 클리어텍스트 예외 허용 |
| **매니페스트** | `AndroidManifest.xml` | `<application android:networkSecurityConfig="@xml/network_security_config" …>` |

웹에서 로딩하는 URL:

- `GUIDE_URL = "http://218.157.239.4:19090/Exam_Input.do"`

---

## 2. PelsWebView (공용 WebView 프레임)

**파일**: `com.pels.mobile.views.webview.PelsWebView`

### 2.1 기본 설정

- `javaScriptEnabled = true`, `domStorageEnabled = true`, `databaseEnabled = true`
- 줌:
  - `setSupportZoom(true)`
  - `builtInZoomControls = true`, `displayZoomControls = false`
- 화면 맞춤:
  - `useWideViewPort = true`
  - `loadWithOverviewMode = true`
  - `textZoom = 100` (텍스트만 과도하게 확대되는 것 방지)
- 보안·기타:
  - `allowFileAccess = false`
  - `allowContentAccess = true`
  - `mediaPlaybackRequiresUserGesture = true`
  - 가로 스크롤바 숨김, 세로 스크롤바 표시

### 2.2 Listener (페이지 이벤트·에러 콜백)

```kotlin
interface Listener {
    fun onPageStarted(url: String) {}
    fun onPageFinished(url: String) {}
    fun onReceivedError(description: String?, failingUrl: String?) {}
    fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {}
}
```

Fragment/Activity 에서 `setListener` 로 주입하면 다음 이벤트를 받을 수 있다.

- `onPageStarted` / `onPageFinished` – 로딩 인디케이터, 버튼 활성화 상태 등에 사용
- `onReceivedError` – 네트워크 단절, DNS 실패, 접속 거절 등 WebView 일반 에러
- `onReceivedHttpError` – **메인 프레임 4xx/5xx** 응답 (예: 404, 500 등)

### 2.3 JavaScript 브리지

```kotlin
interface JavascriptBridgeListener {
    fun onJavascriptMessage(method: String, payload: String?)
}
```

- 내부 브리지 구현:

```kotlin
private inner class JsBridge {
    @JavascriptInterface
    fun postMessage(method: String, payload: String?) {
        // 로그 + 리스너 전달
        bridgeListener?.onJavascriptMessage(method, payload)
    }
}
```

- JavaScript 에서 호출 예:

```javascript
// Android → JS 브리지명: AndroidBridge
window.AndroidBridge && window.AndroidBridge.postMessage(
  "onSelect",
  JSON.stringify({ fileName: "정기-0000(개정01)_본문.pdf" })
);
```

- Fragment 에서 수신 예:

```kotlin
webView.setJavascriptBridgeListener(object : PelsWebView.JavascriptBridgeListener {
    override fun onJavascriptMessage(method: String, payload: String?) {
        when (method) {
            "onSelect" -> { /* 선택 버튼 눌림 처리 */ }
            "onClose" -> { /* 닫기 버튼 눌림 처리 */ }
        }
    }
})
```

### 2.4 로깅

- 태그: `PelsLogTags.WEB_VIEW` (`"PelsWebView"`)
- 주요 로그:
  - 초기화: `init: PelsWebView created`, `initSettings`, `initClients`
  - 로딩: `loadUrl url=...`, `loadUrl url=... headers=...`
  - 페이지: `onPageStarted url=...`, `onPageFinished url=...`
  - 에러: `onReceivedError code=... desc=... url=...`
  - HTTP 에러: `onReceivedHttpError code=4xx/5xx reason=... url=...`
  - 브리지: `JsBridge.postMessage method=... payload=...`

---

## 3. PelsGuideFragment (지침서 WebView 화면)

**파일**: `com.pels.mobile.fragments.menu.PelsGuideFragment`

### 3.1 공용 WebView 본문 프레임 (`include_webview_with_loading_error.xml`)

웹뷰를 쓰는 **어떤 화면에서나** 동일한 본문 구조를 쓰기 위해 다음 레이아웃을 공용으로 두었다.

- **경로**: `res/layout/include_webview_with_loading_error.xml`
- **구성**: `FrameLayout` 안에
  - `webView` (`PelsWebView`) – 실제 컨텐츠
  - `progressBar` – 중앙 로딩 인디케이터
  - `errorView` – 네트워크/서버 에러 시 표시 레이아웃
    - `tvErrorMessage` – 에러 문구
    - `btnRetry` – 재시도 버튼

**다른 화면에 추가할 때** (직관적 적용):

```xml
<include
    android:id="@+id/include_webview_content"
    layout="@layout/include_webview_with_loading_error"
    android:layout_width="match_parent"
    android:layout_height="0dp"
    android:layout_weight="1" />
```

**Kotlin에서 뷰 참조** (include 루트에서 findViewById):

```kotlin
val content = binding.includeWebviewContent
val webView = content.findViewById<PelsWebView>(R.id.webView)
val progressBar = content.findViewById<ProgressBar>(R.id.progressBar)
val errorView = content.findViewById<ViewGroup>(R.id.errorView)
val tvErrorMessage = content.findViewById<TextView>(R.id.tvErrorMessage)
val btnRetry = content.findViewById<Button>(R.id.btnRetry)
```

### 3.2 지침서 레이아웃 구조 (`fragment_guide.xml`)

- 상단 행 (40dp 높이, 버튼 영역)
  - `btnWebBack` – WebView **이전 화면** 버튼
  - `btnWebHome` – WebView **홈으로** 버튼 (항상 `GUIDE_URL` 로 이동)
- 본문 영역: **공용 include** `include_webview_with_loading_error` (위 §3.1)
  - include 루트 id: `include_webview_content`
  - 내부 id: `webView`, `progressBar`, `errorView`, `tvErrorMessage`, `btnRetry`

### 3.3 URL 및 홈 동작

- 상수:

```kotlin
private const val GUIDE_URL =
    "http://218.157.239.4:19090/Exam_Input.do"
```

- 초기 진입 및 Fragment 재표시 시:
  - `onViewCreated` / `onHiddenChanged(false)` 에서 `webView.loadUrl(GUIDE_URL)`

### 3.4 페이지 상태·에러 처리

- `onPageStarted(url)`:
  - `progressBar.visibility = VISIBLE`
  - `errorView.visibility = GONE`
  - `webView.visibility = VISIBLE`
  - `btnWebBack.isEnabled = webView.canGoBack()`

- `onPageFinished(url)`:
  - `progressBar.visibility = GONE`
  - 필요 시 `webView.clearHistory()` (홈 이동 후 한 번만, 아래 참조)
  - `btnWebBack.isEnabled = webView.canGoBack()`

- `onReceivedError` (예: `ERR_CONNECTION_REFUSED` 등):
  - `progressBar.visibility = GONE`
  - `webView.loadUrl("about:blank")` 로 WebView 내부 에러 페이지 제거
  - `webView.visibility = GONE`
  - `tvErrorMessage.text = getString(R.string.load_failed)`
  - `errorView.visibility = VISIBLE`

- `onReceivedHttpError(statusCode, …)` (4xx/5xx):
  - 처리 플로우는 동일하되, 메시지만
    `tvErrorMessage.text = getString(R.string.server_error_format, statusCode)`

### 3.5 다시 시도 / 뒤로 / 홈 버튼

- **다시 시도 (`btnRetry`)**

```kotlin
btnRetry.setOnClickListener {
    errorView.visibility = GONE
    progressBar.visibility = VISIBLE
    webView.loadUrl(GUIDE_URL)
}
```

- **이전 화면 (`btnWebBack`)**

```kotlin
btnWebBack.setOnClickListener {
    if (webView.canGoBack()) {
        webView.goBack()
    } else {
        Toast.makeText(requireContext(), getString(R.string.detail_none), Toast.LENGTH_SHORT).show()
    }
    btnWebBack.isEnabled = webView.canGoBack()
}
```

- **홈으로 (`btnWebHome`) + 히스토리 초기화**

```kotlin
// Fragment 필드
private var clearHistoryOnNextFinish: Boolean = false

btnWebHome.setOnClickListener {
    errorView.visibility = GONE
    progressBar.visibility = VISIBLE
    clearHistoryOnNextFinish = true
    webView.loadUrl(GUIDE_URL)
}

override fun onPageFinished(url: String) {
    progressBar.visibility = GONE
    if (clearHistoryOnNextFinish) {
        webView.clearHistory()
        clearHistoryOnNextFinish = false
    }
    btnWebBack.isEnabled = webView.canGoBack()
}
```

- 결과:
  - 홈 버튼을 누른 뒤에는 WebView 히스토리가 정리되어,
    상단의 “이전 화면” 버튼을 눌러도 다시 홈 화면이 유지된다.

---

## 4. Network Security 설정 (HTTP 예외 허용)

서버가 HTTPS 가 아닌 **HTTP(클리어텍스트)** 를 사용하므로,
Android 9+ 의 기본 정책에서 차단되는 `ERR_CLEARTEXT_NOT_PERMITTED` 를 해결하기 위해
특정 도메인(IP)에 대해서만 예외를 설정했다.

### 4.1 `res/xml/network_security_config.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <!-- 지침서 WebView 에서 사용하는 HTTP 서버만 예외로 허용 -->
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">218.157.239.4</domain>
    </domain-config>
</network-security-config>
```

### 4.2 `AndroidManifest.xml` 적용

```xml
<application
    android:name=".PelsAppX"
    ...
    android:networkSecurityConfig="@xml/network_security_config">
    ...
</application>
```

---

## 5. Web → Android 이벤트 연동 예시 (선택/닫기)

### 5.1 JavaScript 측 (예시 코드)

```javascript
document.getElementById('selectBtn').addEventListener('click', function () {
    if (window.AndroidBridge && window.AndroidBridge.postMessage) {
        var payload = JSON.stringify({
            type: 'select',
            fileName: currentSelectedFileName
        });
        window.AndroidBridge.postMessage('onSelect', payload);
    }
});

document.getElementById('closeBtn').addEventListener('click', function () {
    if (window.AndroidBridge && window.AndroidBridge.postMessage) {
        window.AndroidBridge.postMessage('onClose', null);
    }
});
```

### 5.2 Android 측 수신

```kotlin
webView.setJavascriptBridgeListener(object : PelsWebView.JavascriptBridgeListener {
    override fun onJavascriptMessage(method: String, payload: String?) {
        when (method) {
            "onSelect" -> {
                // payload JSON 파싱 후 파일 선택 처리
            }
            "onClose" -> {
                // 닫기 버튼 처리 (필요 시)
            }
        }
    }
})
```

Logcat 에서 태그 `PelsWebView` 로 필터하면 브릿지 호출·payload 를 모두 확인할 수 있다.

