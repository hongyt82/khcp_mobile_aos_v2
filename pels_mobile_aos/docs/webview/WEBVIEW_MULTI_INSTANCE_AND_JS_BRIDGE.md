## WebView 다중 인스턴스 & JS Bridge 프레임

여러 개의 WebView 인스턴스를 메뉴별로 사용하면서, 공통 호스트/세션/JS Bridge 를 기반으로 안정적으로 연동하기 위한 현재 프레임 구성을 정리한 문서입니다.

---

## 1. 개요

- **공용 WebView 뷰 클래스**: `com.pels.mobile.views.webview.PelsWebView`
- **공용 WebView 컨테이너 Fragment**: `com.pels.mobile.views.webview.CommonFragmentWebViewContainer`
- **WebView 공통 설정/엔드포인트**: `com.pels.mobile.views.webview.PelsWebViewConfig`
- **WebView 내비게이션 컨트롤러**: `com.pels.mobile.views.webview.PelsWebViewNavigationController`
- **Web ↔ Android JS Bridge 핸들러**: `com.pels.mobile.views.webview.PelsWebViewBridgeHandler`

### 목표

- Navigation Drawer 등에서 **여러 메뉴가 각각 다른 WebView 인스턴스**를 사용하면서,
  - 동일한 호스트/세션을 공유하고
  - 각 메뉴의 WebView 히스토리(Back/Forward)는 독립 유지
- JS Bridge 를 통해 Web 화면에서 보내는 명령(JSON)을 **안드로이드 Native API 호출로 연결**할 수 있는 기본 훅 제공
- 홈 버튼/재시도 버튼이 항상 **초기 진입 시의 URL(서브패스 + 쿼리 포함)** 을 기준으로 동작
- Debug / Release 및 환경(개발/운영)에 따라 **호스트를 한 곳에서만 교체**할 수 있는 구조 유지

---

## 2. 공통 Web 설정: `PelsWebViewConfig`

**위치**: `src/main/java/com/pels/mobile/views/webview/PelsWebViewConfig.kt`

### 2.1 필드 개요

```kotlin
object PelsWebViewConfig {
    /** WebView JSBridge 이름 (window.<name>.postMessage) */
    const val JS_BRIDGE_NAME: String = "PelsAndroidBridge"

    /**
     * 공통 Root URL (호스트 기준).
     *
     * - Debug / Release 에 따라 다른 호스트로 전환 가능
     * - 각 메뉴별 엔드포인트는 이 BASE_URL 을 기준으로 subPath 를 조합해 사용
     */
    var BASE_URL_DEBUG: String = "http://218.157.239.4:19090"
    var BASE_URL_RELEASE: String = "http://218.157.239.4:19090"
    val BASE_URL: String
        get() = if (BuildConfig.DEBUG) BASE_URL_DEBUG else BASE_URL_RELEASE

    /**
     * WebView 사용 모드 플래그.
     *
     * - true  : 메뉴별 개별 Fragment/WebView 사용 (각 메뉴 전용 CommonFragmentWebViewContainer 인스턴스 등)
     * - false : CommonFragmentWebViewContainer 단일 인스턴스 공유
     */
    var USE_PER_MENU_WEBVIEW: Boolean = true
}
```

### 2.2 사용 원칙

- **호스트/포트/스킴**은 항상 `BASE_URL` 로만 관리하고,
- 메뉴별로 필요한 경로/쿼리는 **모든 곳에서 `BASE_URL + subPath + query` 형태로 조합**해서 사용한다.
- 환경 변경 시에는 `BASE_URL_DEBUG` / `BASE_URL_RELEASE` 만 수정하면 된다.

---

## 3. 공통 WebView 뷰: `PelsWebView`

**위치**: `src/main/java/com/pels/mobile/views/webview/PelsWebView.kt`

### 3.1 특징

- `WebView` 를 상속한 앱 공용 WebView
- 공통 설정:
  - JavaScript 활성화
  - DOMStorage / DB 활성화
  - 뷰포트/오버뷰 설정
  - 줌/텍스트 확대 제어
  - 캐시 모드/파일 접근 정책
- JS Bridge:
  - 생성자에서 `addJavascriptInterface(PelsWebViewJsBridge, PelsWebViewConfig.JS_BRIDGE_NAME)` 등록
  - JS 쪽에서는 `window.PelsAndroidBridge.postMessage(method, payload)` 형태로 호출
- 세션/쿠키:
  - `CookieManager.getInstance().setAcceptCookie(true)` 를 통해 쿠키 허용
  - 여러 WebView 인스턴스 간에도 **동일 호스트의 세션 쿠키를 공유**할 수 있는 전제 제공

### 3.2 주요 API

- `setListener(PelsWebViewListener)`  
  화면별 로깅/추가 동작을 위한 콜백.

- `setJavascriptBridgeListener(PelsWebViewJavascriptBridgeListener)`  
  JSBridge 메시지를 전달받을 리스너 지정.

- `setJsDialogHandler(PelsWebViewJsDialogHandler)`  
  `alert/confirm/prompt` 등을 네이티브 다이얼로그로 처리.

- `bindCommonFrame(...)`  
  로딩 인디케이터, 에러 레이아웃, 재시도 버튼 등을 WebView 내부 로직과 묶어 공통 처리.

---

## 4. 공용 WebView 컨테이너: `CommonFragmentWebViewContainer`

**위치**: `src/main/java/com/pels/mobile/views/webview/CommonFragmentWebViewContainer.kt`

### 4.1 역할

- 단일 WebView + 상단 내비게이션 버튼(Back/Forward/Refresh/Home) + 로딩/에러 레이아웃을 하나의 Fragment 로 묶은 공용 컨테이너.
- 메뉴별로:
  - `CommonFragmentWebViewContainer()` 새 인스턴스를 사용하거나
  - `CommonFragmentWebViewContainer.getInstance()` 싱글톤을 공유하는 구조로 선택 가능.
- **같은 호스트(BASE_URL)** 를 기준으로 여러 subpath 를 로드하는 것을 전제로 함.

### 4.2 주요 프로퍼티

```kotlin
// 1) 공통 base URL (host)
var baseUrlProvider: () -> String = { PelsWebViewConfig.BASE_URL }

// 2) WebView 페이지 이벤트 훅
var onPageStarted: ((String) -> Unit)? = null
var onPageFinished: ((String) -> Unit)? = null

// 3) Web → Android JS Bridge 이벤트 훅
var onBridgeShowNativeAlert: ((message: String?, rawPayload: String?) -> Unit)? = null
var onBridgeShowNativeInput: ((field: String?, value: String?, rawPayload: String?) -> Unit)? = null
var onBridgeCallNativeApi: ((
    endpoint: String?,
    method: String?,
    params: Map<String, String>?,
    rawPayload: String?
) -> Unit)? = null

// 4) Home URL 관리
private var homeUrl: String? = null             // 최초 loadSubPath 로 설정되는 URL
var explicitHomeUrl: String? = null             // 외부에서 명시적으로 지정하는 Home URL
```

### 4.3 URL 로딩: `loadSubPath`

```kotlin
fun loadSubPath(subPath: String, query: Map<String, String?> = emptyMap()) {
    if (!this::frame.isInitialized || view == null) {
        pendingRequest = PendingRequest(subPath, query)
        return
    }
    loadSubPathInternal(subPath, query)
}

private fun loadSubPathInternal(subPath: String, query: Map<String, String?>) {
    val base = baseUrlProvider()
    val normalizedBase = if (base.endsWith("/")) base.dropLast(1) else base
    val normalizedPath = when {
        subPath.isBlank()      -> ""
        subPath.startsWith("/") -> subPath
        else                   -> "/$subPath"
    }
    val queryString = query.entries
        .filter { !it.key.isNullOrBlank() && it.value != null }
        .joinToString("&") { "${it.key}=${it.value}" }

    val url = buildString {
        append(normalizedBase)
        append(normalizedPath)
        if (queryString.isNotBlank()) {
            append("?")
            append(queryString)
        }
    }

    // 이 컨테이너에서의 Home URL 을 항상 “가장 최근에 로드한 URL”로 갱신
    homeUrl = url
    frame.webView.loadUrl(url)
}
```

### 4.4 Home / Retry 버튼 동작

내비게이션 컨트롤러와 공용 프레임의 홈/재시도 URL 은 아래 순서로 결정됩니다.

1. `explicitHomeUrl` 가 설정되어 있으면 그것을 사용
2. 아니면 `homeUrl` (최초 `loadSubPath` 로 계산된 URL)
3. 둘 다 없으면 `baseUrlProvider()` (예: `BASE_URL`)

```kotlin
private fun setupNavigation() {
    webNav = PelsWebViewNavigationController(
        homeUrlProvider = { explicitHomeUrl ?: homeUrl ?: baseUrlProvider() },
        clearHistoryAfterHome = true,
        ...
    ).also { ... }
}

private fun setupCommonFrame() {
    frame.webView.bindCommonFrame(
        progressBar = frame.progressBar,
        errorView = frame.errorView,
        tvErrorMessage = frame.tvError,
        btnRetry = frame.btnRetry,
        retryUrlProvider = { explicitHomeUrl ?: homeUrl ?: baseUrlProvider() },
        onCanGoBackChanged = { canGoBack -> webNav?.onCanGoBackChanged(canGoBack) }
    )
}
```

#### 요약

- **명시적 Home URL 없음** → 최초 진입 URL(`BASE_URL + subPath + query`)이 곧 홈.
- **명시적 Home URL 있음** → Home/Retry 는 항상 그 URL 로 이동.

---

## 5. JS Bridge 프레임: `PelsWebViewBridgeHandler`

**위치**: `src/main/java/com/pels/mobile/views/webview/PelsWebViewBridgeHandler.kt`

### 5.1 지원 메서드

- `"SHOW_NATIVE_ALERT"`: 단순 Alert 요청
- `"SHOW_NATIVE_INPUT"`: 입력 요청 (필드명 + 현재 값)
- `"CALL_NATIVE_API"`: JSON 기반 API 호출
- 이외의 method 는 `onUnknown` 으로 콜백

### 5.2 CommonFragmentWebViewContainer 에서의 브릿지 연결

```kotlin
private fun setupJsBridge() {
    frame.webView.setJavascriptBridgeListener(
        PelsWebViewBridgeHandler(
            object : PelsWebViewBridgeHandler.Listener {
                override fun onShowNativeAlert(message: String?, rawPayload: String?) {
                    PelsAppLog.d(...); onBridgeShowNativeAlert?.invoke(message, rawPayload)
                }

                override fun onShowNativeInput(field: String?, value: String?, rawPayload: String?) {
                    PelsAppLog.d(...); onBridgeShowNativeInput?.invoke(field, value, rawPayload)
                }

                override fun onCallNativeApi(
                    endpoint: String?,
                    method: String?,
                    params: Map<String, String>?,
                    rawPayload: String?
                ) {
                    PelsAppLog.d(...); onBridgeCallNativeApi?.invoke(endpoint, method, params, rawPayload)
                }

                override fun onUnknown(method: String, rawPayload: String?) {
                    PelsAppLog.d(... /* 로깅만 */)
                }
            }
        )
    )
}
```

### 5.3 메뉴별 API 연계 예시

메뉴별로 서로 다른 API 호출 로직이 필요하다면, 인스턴스를 생성할 때 `onBridgeCallNativeApi` 등에 람다를 주입한다.

```kotlin
CommonFragmentWebViewContainer().apply {
    baseUrlProvider = { PelsWebViewConfig.BASE_URL }
    explicitHomeUrl = PelsWebViewConfig.BASE_URL.trimEnd('/') + "/Exam_Input.do"

    onBridgeCallNativeApi = { endpoint, method, params, raw ->
        // 여기서 Retrofit/OkHttp 를 사용해 실제 서버 API 호출 수행
        // endpoint/method/params/rawPayload 를 조합해 Native 측 API 로직 구현
    }
}
```

---

## 6. 다중 WebView 인스턴스 구성 패턴

### 6.1 메뉴별 개별 WebView 인스턴스 사용 (권장)

- 각 메뉴(`DOC_OPERATING`, `DOC_GUIDE`, `DOC_PARTNER` 등)가 **자신만의 `CommonFragmentWebViewContainer` 인스턴스**를 사용.
- 장점:
  - WebView 히스토리가 메뉴별로 완전히 분리
  - 상단 컨트롤(Back/Forward/Home/Refresh) 도 메뉴별로 독립 동작
- 세션/로그인은 `CookieManager`를 통해 앱 전체에 공유되므로,  
  여러 WebView 인스턴스를 사용해도 동일 서비스 내 로그인 상태가 유지된다.

### 6.2 단일 WebView 인스턴스 공유

- `PelsMainFragmentRegistry.createCommonWebViewFragment()` 를 통해 싱글톤 Fragment 를 사용하고,  
  메뉴 전환 시 `baseUrlProvider` 와 `loadSubPath` 만 변경하는 방식.
- 장점:
  - 메모리 사용량이 더 적음
  - 한 WebView 히스토리에서 여러 경로를 오가며 사용하는 시나리오에 적합
- 단점:
  - 모든 메뉴가 **같은 히스토리 스택**을 공유
  - 홈/뒤로가기 UX 설계를 더 세밀하게 해야 함

---

## 7. 요약

- **호스트/환경 관리**는 `PelsWebViewConfig.BASE_URL` 한 곳에서 담당한다.
- **메뉴별 WebView 화면**은 `CommonFragmentWebViewContainer` 또는 전용 Fragment(`PelsGuideFragment` 등)를 사용하되,
  - `baseUrlProvider` + `loadSubPath(subPath, query)` 로 URL 을 조합하고,
  - `explicitHomeUrl` 또는 최초 `loadSubPath` 로 결정된 URL 을 홈/재시도 기준으로 사용한다.
- **JS Bridge** 는 `PelsWebViewBridgeHandler` + `onBridge*` 훅으로 Web → Android 이벤트를 전달하고,
  - 각 메뉴에서 필요한 Native API 호출 로직을 자유롭게 구현할 수 있다.
- 여러 WebView 인스턴스를 사용해도 `CookieManager` 를 통해 세션을 공유할 수 있어,  
  하나의 웹 서비스 안에서 여러 탭(메뉴)을 띄운 것과 유사한 UX 를 구현할 수 있다.

---

## 8. `CommonFragmentWebViewContainer().apply { ... }` 사용 예시

이 섹션에서는 `PelsMainFragmentRegistry.createFragmentForMenu(...)` 와 같이  
`CommonFragmentWebViewContainer().apply { ... }` 블록 안에서 사용할 수 있는 주요 구현 예시를 정리합니다.

### 8.1 운영절차서 / 지침서 / 협력사 메뉴 예시

예를 들어, `PelsMenuType.DOC_OPERATING`, `DOC_GUIDE`, `DOC_PARTNER` 에 대해  
각각 전용 WebView 인스턴스를 생성하는 코드는 다음과 같이 구성할 수 있습니다.

```kotlin
fun createFragmentForMenu(menuType: PelsMenuType): Fragment = when (menuType) {
    PelsMenuType.DOC_OPERATING ->
        if (PelsWebViewConfig.USE_PER_MENU_WEBVIEW) {
            CommonFragmentWebViewContainer().apply {
                // 1) 공통 호스트 (Root URL)
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }

                // 2) 이 컨테이너의 Home URL (선택)
                //    - 설정하지 않으면 아래 loadSubPath 로 최초 로드한 URL 이 곧 Home 이 된다.
                explicitHomeUrl = PelsWebViewConfig.BASE_URL.trimEnd('/') + "/Exam_Input.do"

                // 3) 최초 로드: 운영절차서 전용 subPath
                //    - 이 시점에 계산된 전체 URL 이 homeUrl 로 저장된다.
                loadSubPath(subPath = "/Exam_Input.do")

                // 4) 페이지 로딩 이벤트 훅 (선택)
                onPageStarted = { url ->
                    // 로딩 시작 시 로깅/추가 동작
                    PelsAppLog.d(PelsLogTags.WEB_VIEW, "OPR onPageStarted url=$url")
                }
                onPageFinished = { url ->
                    // 로딩 완료 시 로깅/추가 동작
                    PelsAppLog.d(PelsLogTags.WEB_VIEW, "OPR onPageFinished url=$url")
                }

                // 5) JS Bridge 이벤트 훅 (선택)
                onBridgeShowNativeAlert = { message, raw ->
                    // Web 측에서 SHOW_NATIVE_ALERT 를 보낸 경우 처리 예시
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "OPR Bridge Alert message=$message payloadPreview=${raw?.take(200)}"
                    )
                    // 필요 시 Activity/Fragment 컨텍스트를 사용해 AlertDialog 표시 가능
                }

                onBridgeShowNativeInput = { field, value, raw ->
                    // 예: 특정 입력필드를 Native Dialog 로 열고 결과를 다시 JS 로 넘기는 패턴 구현 가능
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "OPR Bridge Input field=$field valuePreview=${value?.take(50)}"
                    )
                }

                onBridgeCallNativeApi = { endpoint, method, params, raw ->
                    // Web → Native API 호출 연계의 중심 위치.
                    // 예) Retrofit/OkHttp 를 사용해 백엔드 API 호출 후
                    //     JS 쪽에 결과를 다시 전달하는 패턴을 구현할 수 있다.
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "OPR Bridge CallApi endpoint=$endpoint method=$method params=$params"
                    )
                }
            }
        } else {
            // 기존 운영절차서 리스트 화면 (Native UI) 사용
            PelsOperatingFragment.getInstance()
        }

    PelsMenuType.DOC_GUIDE ->
        if (PelsWebViewConfig.USE_PER_MENU_WEBVIEW) {
            CommonFragmentWebViewContainer().apply {
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                explicitHomeUrl = PelsWebViewConfig.BASE_URL.trimEnd('/') + "/Exam_Input.do"
                loadSubPath(subPath = "/Exam_Input.do")

                onPageStarted = { url ->
                    PelsAppLog.d(PelsLogTags.WEB_VIEW, "GUIDE onPageStarted url=$url")
                }
                onPageFinished = { url ->
                    PelsAppLog.d(PelsLogTags.WEB_VIEW, "GUIDE onPageFinished url=$url")
                }

                onBridgeCallNativeApi = { endpoint, method, params, raw ->
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "GUIDE Bridge CallApi endpoint=$endpoint method=$method params=$params"
                    )
                }
            }
        } else {
            PelsGuideFragment.getInstance()
        }

    PelsMenuType.DOC_PARTNER ->
        if (PelsWebViewConfig.USE_PER_MENU_WEBVIEW) {
            CommonFragmentWebViewContainer().apply {
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                explicitHomeUrl = PelsWebViewConfig.BASE_URL.trimEnd('/') + "/Exam_Input.do"
                loadSubPath(subPath = "/Exam_Input.do")

                onPageStarted = { url ->
                    PelsAppLog.d(PelsLogTags.WEB_VIEW, "PARTNER onPageStarted url=$url")
                }
                onPageFinished = { url ->
                    PelsAppLog.d(PelsLogTags.WEB_VIEW, "PARTNER onPageFinished url=$url")
                }

                onBridgeCallNativeApi = { endpoint, method, params, raw ->
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "PARTNER Bridge CallApi endpoint=$endpoint method=$method params=$params"
                    )
                }
            }
        } else {
            PelsPartnerFragment.getInstance()
        }

    else -> { /* 생략 */ }
}
```

### 8.2 구현 시 고려사항

- **`loadSubPath` 호출 시점**
  - `CommonFragmentWebViewContainer().apply { ... }` 안에서 `loadSubPath` 를 호출하면,
    - `onViewCreated` 이전에는 `pendingRequest` 로 저장되었다가,
    - `onViewCreated` 이후에 실제 URL 이 로드되며 `homeUrl` 로도 함께 저장된다.
  - 따라서, 위 예시처럼 `apply` 블록 안에서 바로 `loadSubPath` 를 호출해도 안전하다.

- **홈 버튼 동작**
  - `explicitHomeUrl` 이 설정되어 있으면 Home/Retry 는 항상 그 URL 로 이동한다.
  - 설정하지 않으면 최초 `loadSubPath` 로 계산된 URL 이 홈이 된다.

- **JS Bridge 연계**
  - `onBridgeCallNativeApi` 등 훅 안에서는
    - 현재 메뉴/화면에 맞는 ViewModel 또는 Repository 를 호출하여
    - 서버 API 요청 → 결과를 다시 WebView 에 JS 로 전달하는 흐름을 구성하면 된다.
  - JS 쪽에서 어떤 JSON 형식으로 메시지를 보내는지(예: `endpoint`, `method`, `params` 구조)는  
    프런트엔드/백엔드와 합의된 스펙에 맞추어 `PelsWebViewBridgeHandler` 에서 중앙 관리한다.


