## WebView URL Handling & Host Filtering 전략

`PelsWebView` / `PelsWebViewClientImpl` 에 적용된 URL 로딩 제어(`shouldOverrideUrlLoading`) 로직을 정리한 문서입니다.

---

## 1. 목표

- **서비스 내부 URL** (현재 앱에서 사용하는 호스트) 은 WebView 안에서 그대로 열고,
- **외부 URL** (등록되지 않은 호스트) 은 WebView 가 직접 열지 않고 호출을 막아서,
  - 외부 브라우저 앱을 띄우거나,
  - 특정 URL 은 Native 화면/다른 Activity 로 라우팅하는 등
  상위(Activity/Fragment)에서 제어할 수 있도록 한다.

---

## 2. 구현 위치

- **WebView 뷰 클래스**: `com.pels.mobile.views.webview.PelsWebView`
- **WebViewClient 구현체**: `com.pels.mobile.views.webview.PelsWebViewClientImpl`
- **공통 설정**: `com.pels.mobile.views.webview.PelsWebViewConfig.BASE_URL`

`PelsWebView` 생성 시점에 `webViewClient = PelsWebViewClientImpl(...)` 로 설정되므로,  
모든 WebView 화면에서 동일한 URL 필터링 전략이 적용됩니다.

---

## 3. 내부/외부 URL 판별 규칙

### 3.1 기준: `BASE_URL` 의 host

```kotlin
// PelsWebViewConfig.kt
object PelsWebViewConfig {
    var BASE_URL_DEBUG: String = "http://218.157.239.4:19090"
    var BASE_URL_RELEASE: String = "http://218.157.239.4:19090"
    val BASE_URL: String
        get() = if (BuildConfig.DEBUG) BASE_URL_DEBUG else BASE_URL_RELEASE
}
```

- `BASE_URL` 의 **host** (예: `218.157.239.4`) 를 기준으로,  
  WebView 에서 로드하려는 URL 이 내부/외부인지 판별합니다.

### 3.2 `isInternalUrl` 구현

**위치**: `PelsWebViewClientImpl.kt`

```kotlin
private fun isInternalUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val targetHost = try {
        Uri.parse(url).host
    } catch (_: Exception) {
        null
    } ?: return false

    val baseHost = try {
        Uri.parse(PelsWebViewConfig.BASE_URL).host
    } catch (_: Exception) {
        null
    } ?: return false

    return targetHost.equals(baseHost, ignoreCase = true)
}
```

- `url` 과 `BASE_URL` 을 각각 `Uri.parse(...).host` 로 파싱하여 비교합니다.
- host 가 같으면 **내부 URL** → `true`
- host 가 다르거나 파싱 실패 시 **외부 URL** → `false`

---

## 4. `shouldOverrideUrlLoading` 구현

### 4.1 공통 판단 함수

```kotlin
private fun shouldOverride(url: String?): Boolean {
    val internal = isInternalUrl(url)
    PelsAppLog.d(
        PelsLogTags.WEB_VIEW,
        "shouldOverrideUrlLoading url=$url internal=$internal"
    )
    // 내부 URL: WebView 가 그대로 로드(false), 외부 URL: 호스트 쪽에서 처리(true)
    return !internal
}
```

- 내부 URL (`internal == true`) → `false` 반환 → WebView 가 직접 로드
- 외부 URL (`internal == false`) → `true` 반환 → WebView 는 로드를 막고 상위에서 처리 기회 제공

### 4.2 구체적인 override 메서드

```kotlin
@Suppress("OVERRIDE_DEPRECATION")
override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
    return shouldOverride(url)
}

override fun shouldOverrideUrlLoading(
    view: WebView?,
    request: WebResourceRequest?
): Boolean {
    return shouldOverride(request?.url?.toString())
}
```

- **구버전 시그니처**(`shouldOverrideUrlLoading(view, url: String?)`) 와
- **신규 시그니처**(`shouldOverrideUrlLoading(view, request: WebResourceRequest?)`) 모두 지원.
- 두 메서드 모두 공통 함수 `shouldOverride(urlString)` 를 사용합니다.

---

## 5. 외부 URL 처리 예시 (Activity/Fragment 측)

현재 구현에서는 **외부 URL 로딩만 막고(true 반환)**, 실제 동작은 상위에서 자유롭게 구현할 수 있습니다.  
예를 들어, `CommonFragmentWebViewContainer` 를 사용하는 Fragment 에서 아래와 같이 처리할 수 있습니다.

```kotlin
// 예시: 외부 URL 을 시스템 브라우저로 열기
private fun openExternalBrowser(url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    intent.addCategory(Intent.CATEGORY_BROWSABLE)
    startActivity(intent)
}
```

- `shouldOverrideUrlLoading` 에서 `true` 가 반환되면,
  - `WebView` 는 해당 URL 을 더 이상 로드하지 않습니다.
  - 대신 WebViewClient 나 상위 레이어에서 URL 을 감지했다면,
    - 위와 같은 방식으로 외부 브라우저 또는 별도 Activity 를 띄울 수 있습니다.

※ 현재 코드에는 외부 브라우저를 실제로 여는 부분은 넣지 않았고,  
호스트 필터링과 WebView 로딩 차단까지만 구현되어 있습니다.  
필요 시, 특정 URL 패턴에 대해 Activity 쪽에 콜백을 전달하는 구조로 확장할 수 있습니다.

---

## 6. 정리

- `PelsWebViewClientImpl` 의 `shouldOverrideUrlLoading` 은
  - **서비스 내부 호스트(`PelsWebViewConfig.BASE_URL` 기준)** → 그대로 WebView 로 로드 (`false`)
  - **그 외 호스트** → WebView 로딩 차단 (`true`)
  전략으로 구현되어 있습니다.
- 이를 통해:
  - 서비스 화면 내부 링크는 WebView 안에서 자체적으로 이동하고,
  - 외부 링크나 특정 도메인 링크는 Activity/Fragment 에서 별도로 처리할 수 있는 기반이 마련되어 있습니다.

