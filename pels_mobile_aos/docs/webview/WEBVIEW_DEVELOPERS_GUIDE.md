## WebView 개발자 가이드 (PelsWebView 기준)

이 문서는 **PelsWebView 기반으로 새로운 WebView 화면을 만들거나, 기존 화면을 이해하려는 개발자**를 위한 실전 가이드입니다.  
처음부터 끝까지 순서대로 따라가면, 현재 프로젝트의 WebView 구조를 직관적으로 이해하고 그대로 확장할 수 있습니다.

---

## 1. 큰 그림 한 눈에 보기

### 1.1 구성 요소

- **WebView 뷰 클래스**: `PelsWebView`
- **공통 컨테이너 Fragment (상단 컨트롤 + 로딩/에러)**: `CommonFragmentWebViewContainer`
- **Web 설정/엔드포인트**: `PelsWebViewConfig`
- **WebView 내비게이션(Back/Forward/Home/Refresh)**: `PelsWebViewNavigationController`
- **Web ↔ Android JS Bridge**:
  - Web 쪽: `window.PelsAndroidBridge.postMessage(method, payloadJson)`
  - Android 쪽: `PelsWebViewJsBridge` + `PelsWebViewBridgeHandler`
- **URL 필터링 (내부/외부 host 구분)**: `PelsWebViewClientImpl.shouldOverrideUrlLoading`

### 1.2 최소 기억해야 할 규칙

1. **호스트/포트/환경**은 반드시 `PelsWebViewConfig.BASE_URL` 에서만 관리한다.
2. 실제 페이지는 `BASE_URL + subPath + query` 로 조합해서 `loadSubPath()` 로 로드한다.
3. JSBridge 는 항상 `postMessage(method, payloadJsonString)` 형태이며, `payload` 는 JSON 문자열이다.
4. WebView 에서 로드되는 호스트는 `BASE_URL` 과 같으면 내부, 그 외는 외부로 간주한다.

---

## 2. BASE_URL 설정

**파일**: `src/main/java/com/pels/mobile/views/webview/PelsWebViewConfig.kt`

```kotlin
object PelsWebViewConfig {
    const val JS_BRIDGE_NAME: String = "PelsAndroidBridge"

    var BASE_URL_DEBUG: String = "http://218.157.239.4:19090"
    var BASE_URL_RELEASE: String = "http://218.157.239.4:19090"
    val BASE_URL: String
        get() = if (BuildConfig.DEBUG) BASE_URL_DEBUG else BASE_URL_RELEASE
}
```

- **Debug/Release 환경 전환**은 여기서만 관리합니다.
- 이후 모든 WebView 화면은 `BASE_URL` 을 기준으로만 URL 을 구성해야 합니다.

---

## 3. 새 WebView 화면 만드는 두 가지 방법

### 3.1 가장 권장: `CommonFragmentWebViewContainer` 재사용

**장점**:
- 상단 WebView 컨트롤러(Back/Forward/Home/Refresh) + 로딩/에러/재시도 UI + JSBridge 바인딩까지 모두 포함
- URL 로딩/홈 버튼/Retry/JSBridge/네트워크 상태 감지까지 공통 처리

**내부 구조 요약 (`CommonFragmentWebViewContainer`)**:

- `PelsWebViewFrame` 으로 레이아웃에 포함된 `PelsWebView`, 상단 버튼, 로딩/에러 뷰를 한 번에 바인딩
- `PelsWebViewNavigationController` 와 연결하여:
  - Back / Forward / Refresh / Home 버튼 동작 처리
- `bindCommonFrame(...)` 으로:
  - 로딩 인디케이터 / 에러 레이아웃 / Retry 버튼 처리
- `PelsWebViewBridgeHandler` 를 통해:
  - `"SHOW_NATIVE_ALERT"`, `"SHOW_NATIVE_INPUT"`, `"CALL_NATIVE_API"` 등 Web → Android 이벤트를
    - `onBridgeShowNativeAlert`
    - `onBridgeShowNativeInput`
    - `onBridgeCallNativeApi`
    훅으로 전달
- URL 관리:
  - `baseUrlProvider` : 기본 호스트 (보통 `BASE_URL`)
  - `loadSubPath(subPath, query)` : 실제로 로드할 전체 URL 구성
  - `explicitHomeUrl` / `homeUrl` : Home/Retry 버튼이 사용할 기준 URL 관리

**사용 패턴 (예: 메뉴 타입별)**:

```kotlin
// PelsMainFragmentRegistry.createFragmentForMenu(...)
PelsMenuType.DOC_OPERATING ->
    CommonFragmentWebViewContainer().apply {
        // 1) 공통 호스트
        baseUrlProvider = { PelsWebViewConfig.BASE_URL }

        // 2) (선택) Home 버튼/Retry 버튼이 항상 돌아올 URL
        explicitHomeUrl = PelsWebViewConfig.BASE_URL.trimEnd('/') + "/Exam_Input.do"

        // 3) 최초 로드: subPath + query
        loadSubPath(subPath = "/Exam_Input.do")

        // 4) (선택) 페이지 이벤트 훅
        onPageStarted = { url -> /* 로깅/추가 동작 */ }
        onPageFinished = { url -> /* 로깅/추가 동작 */ }

        // 5) (선택) JSBridge 이벤트 훅
        onBridgeCallNativeApi = { endpoint, method, params, rawJson ->
            // 여기서 ViewModel/Repository 에 위임 → Native API 호출/상태 업데이트
        }
    }
```

**이 방법을 기본값으로 생각하고**, 특별한 이유가 없다면 새 WebView 화면도 이 컨테이너를 사용해서 구현하는 것을 권장합니다.

### 3.2 직접 Fragment + `PelsWebView` 조합 (고급/특수 케이스)

이미 구현된 예: `PelsGuideFragment`

1. 레이아웃에 `PelsWebView` + 상단 내비게이션/로딩/에러 영역 포함 (`include_webview_with_loading_error`, `include_webview_nav_row`)
2. Fragment 에서:
   - `PelsWebViewFrame.fromRoot(view)` 로 WebView + UI 바인딩
   - `setupNavigation`, `bindCommonFrame`, `setListener`, `setJavascriptBridgeListener` 등을 직접 호출

> 대부분의 경우는 `CommonFragmentWebViewContainer` 가 이미 이 패턴을 공통화해 두었으므로,  
> 새 화면에는 이 방법이 필요 없을 가능성이 높습니다.

---

## 4. URL 구성과 Home/Retry 동작

### 4.1 URL 구성 원칙

**절대 직접 `http://...` 문자열을 곳곳에 쓰지 말고**, 항상:

```kotlin
val base = PelsWebViewConfig.BASE_URL // e.g. "http://218.157.239.4:19090"
val normalizedBase = base.trimEnd('/')
val url = "$normalizedBase/Exam_Input.do?foo=bar"
```

또는 `CommonFragmentWebViewContainer.loadSubPath` 를 이용합니다.

```kotlin
loadSubPath(
    subPath = "/Exam_Input.do",
    query = mapOf("foo" to "bar", "id" to "1234")
)
```

### 4.2 Home/Retry 버튼 동작 (`CommonFragmentWebViewContainer`)

우선순위:

1. `explicitHomeUrl` 이 설정되어 있으면 무조건 이 URL 사용
2. 없으면 최초 `loadSubPath` 로 계산된 `homeUrl`
3. 둘 다 없으면 `baseUrlProvider()` 결과(`BASE_URL`)

따라서:

- “항상 `/Exam_Input.do` 로 돌아와야 한다”면 `explicitHomeUrl` 을 반드시 설정합니다.
- “최초 진입한 URL 로만 돌아오면 된다면” `explicitHomeUrl` 없이 `loadSubPath` 만 호출하면 됩니다.

---

## 5. JS Bridge 사용법 (JSON 기반)

### 5.1 Web → Android 호출 규약

Web 쪽에서는 다음 형태로 호출해야 합니다.

```javascript
window.PelsAndroidBridge.postMessage(
  "CALL_NATIVE_API",
  JSON.stringify({
    endpoint: "/api/v1/example",
    method: "POST",
    params: { foo: "bar", id: "1234" }
  })
);
```

- `method`: 문자열 (예: `"SHOW_NATIVE_ALERT"`, `"SHOW_NATIVE_INPUT"`, `"CALL_NATIVE_API"`)
- `payload`: **반드시 JSON 문자열** (`JSON.stringify` 결과)

### 5.2 Android 쪽 처리 흐름

1. `PelsWebViewJsBridge.postMessage(method, payloadJson)`
2. `PelsWebView` 내부의 `jsBridge` 콜백 → `bridgeListener?.onJavascriptMessage(method, payloadJson)`
3. `PelsWebViewBridgeHandler` 가 method 별로 JSON 파싱:

```kotlin
// 예: CALL_NATIVE_API
private fun handleCallNativeApi(payload: String?) {
    val json = payload?.let { JSONObject(it) } ?: run {
        listener.onCallNativeApi(null, null, null, payload)
        return
    }

    val endpoint = json.optString("endpoint", null)
    val method = json.optString("method", null)
    val paramsObj = json.optJSONObject("params")
    val paramsMap = ...

    listener.onCallNativeApi(endpoint, method, paramsMap, payload)
}
```

4. `CommonFragmentWebViewContainer` 나 Activity 에서 등록한 Listener 가 최종 콜백을 받습니다.

```kotlin
frame.webView.setJavascriptBridgeListener(
    PelsWebViewBridgeHandler(
        object : PelsWebViewBridgeHandler.Listener {
            override fun onCallNativeApi(
                endpoint: String?,
                method: String?,
                params: Map<String, String>?,
                rawPayload: String?
            ) {
                // 여기서 ViewModel/Repository 에 위임
            }
        }
    )
)
```

---

## 6. URL 필터링 (내부/외부 호스트)

### 6.1 목적

- 서비스 내부(host = `BASE_URL` 과 동일) URL 은 WebView 내부에서 이동
- 외부 URL 은 WebView 가 직접 열지 않고, Activity/Fragment 가 외부 브라우저를 띄우거나 다른 화면으로 라우팅

### 6.2 구현 요약 (`PelsWebViewClientImpl`)

```kotlin
private fun isInternalUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val targetHost = Uri.parse(url).host ?: return false
    val baseHost = Uri.parse(PelsWebViewConfig.BASE_URL).host ?: return false
    return targetHost.equals(baseHost, ignoreCase = true)
}

private fun shouldOverride(url: String?): Boolean {
    val internal = isInternalUrl(url)
    return !internal // 내부면 false, 외부면 true
}

@Suppress("OVERRIDE_DEPRECATION")
override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean =
    shouldOverride(url)

override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
    shouldOverride(request?.url?.toString())
```

> 외부 URL 에 대해 실제로 외부 브라우저를 여는 코드는 Activity/Fragment 에서 구현할 수 있습니다.  
> (예: `startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))`)

---

## 7. 새 WebView 화면을 만들 때 체크리스트

1. **호스트/환경**
   - `PelsWebViewConfig.BASE_URL_DEBUG/RELEASE` 가 올바른지 확인
2. **Fragment 생성 방식**
   - 가능하면 `CommonFragmentWebViewContainer` 를 사용
3. **URL 로딩**
   - `baseUrlProvider = { BASE_URL }`
   - `loadSubPath("/path", query = mapOf(...))` 로 최초 로딩
4. **Home/Retry 요구사항**
   - 항상 특정 URL 로 돌아가야 하면 `explicitHomeUrl` 설정
5. **JSBridge 필요 여부**
   - 필요하면 `onBridge*` 훅에서 ViewModel/Repository 에 이벤트 위임
   - Web 쪽에서 `postMessage(method, JSON.stringify(payload))` 형식 준수
6. **외부 URL 처리**
   - Web 화면에서 다른 도메인을 여는 경우, Activity/Fragment 에서 외부 브라우저/다른 화면으로 라우팅 처리 계획 세우기

이 체크리스트와 함께 기존 예제(`PelsTestWebViewBridgeActivity`, `PelsTestAndroidJsBridgeActivity`, `CommonFragmentWebViewContainer`)를 참고하면,  
