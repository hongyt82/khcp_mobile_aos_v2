## PelsWebView 사용 가이드 (다른 Fragment/Activity 적용용)

이 문서는 `PelsGuideFragment` 에서 정리한 WebView 프레임을 기준으로,  
다른 Fragment/Activity 에서 `PelsWebView` 를 **일관된 방식으로 재사용**하는 방법을 정리한 가이드입니다.

핵심 요소:

- 공용 WebView 뷰: `com.pels.mobile.views.webview.PelsWebView`
- 공용 설정: `PelsWebViewConfig`
- 공용 프레임 구조체: `PelsWebViewFrame`
- 네비게이션 컨트롤러: `PelsWebViewNavigationController`
- JS 다이얼로그 핸들러: `PelsWebViewAppAlertJsDialogHandler`
- JS Bridge 헬퍼: `PelsWebViewBridgeHandler` (+ `PelsWebViewJavascriptBridgeListener`)

---

## 1. 레이아웃 구성 규약

### 1-1. WebView 본문 + 로딩/에러 레이아웃

`PelsGuideFragment` 처럼 공용 include 레이아웃을 사용하는 것을 권장합니다.

규약된 ID:

- WebView: `@id/webView` (`PelsWebView`)
- ProgressBar: `@id/progressBar`
- 에러 레이아웃: `@id/errorView`
- 에러 메시지: `@id/tvErrorMessage`
- 재시도 버튼: `@id/btnRetry`

예시:

```xml
<include
    android:id="@+id/include_webview_content"
    layout="@layout/include_webview_with_loading_error" />
```

### 1-2. 상단 내비게이션 버튼 (옵션)

규약된 ID:

- Back 버튼: `@id/btnWebBack`
- Forward 버튼: `@id/btnWebPrevious`
- Refresh 버튼: `@id/btnWebRefresh`
- Home 버튼: `@id/btnWebHome`

예시:

```xml
<include
    android:id="@+id/include_webview_nav"
    layout="@layout/include_webview_nav_row" />
```

위 두 include 를 같은 계층(root view 아래)에 두면,  
`PelsWebViewFrame.fromRoot(rootView)` 한 줄로 모든 뷰를 가져올 수 있습니다.

---

## 2. Fragment/Activity 기본 코드 패턴

예시는 Fragment 기준입니다 (Activity 도 동일 패턴으로 사용 가능).

```kotlin
class SampleWebFragment : Fragment() {

    private var webNav: PelsWebViewNavigationController? = null
    private var backCallback: OnBackPressedCallback? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_sample_web, container, false)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val frame = PelsWebViewFrame.fromRoot(view)

        setupNavigation(frame)
        setupJsDialogs(frame)
        setupCommonFrame(frame)
        setupWebViewLogging(frame)
        setupJsBridge(frame)
        setupInitialLoad(frame, initialUrl = PelsWebViewConfig.GUIDE_URL)
        setupBackPressed()
        observeNetworkState(frame)
    }

    // onDestroy 에서 정리
    override fun onDestroy() {
        super.onDestroy()
        view?.findViewById<PelsWebView>(R.id.webView)?.apply {
            setJsDialogHandler(null)
            unbindCommonFrame()
        }
        webNav?.unbind()
        webNav = null
        backCallback = null
    }
}
```

아래에서 각 `setupXXX` 함수의 공통 패턴을 설명합니다.

---

## 3. PelsWebViewFrame 사용

```kotlin
val frame = PelsWebViewFrame.fromRoot(view)
// frame.webView, frame.progressBar, frame.errorView, frame.tvError, frame.btnRetry
// frame.btnWebBack, frame.btnWebPrevious, frame.btnWebRefresh, frame.btnWebHome
```

레이아웃이 규약된 ID 를 사용하고 있다면, Fragment/Activity 별로 별도 `findViewById` 를 할 필요가 없습니다.

---

## 4. 네비게이션 컨트롤러 설정 (`PelsWebViewNavigationController`)

```kotlin
private fun setupNavigation(frame: PelsWebViewFrame) {
    webNav = PelsWebViewNavigationController(
        homeUrlProvider = { PelsWebViewConfig.GUIDE_URL }, // 각 화면별 홈 URL
        clearHistoryAfterHome = true,
        onNoBack = {
            Toast.makeText(requireContext(), getString(R.string.detail_none), Toast.LENGTH_SHORT).show()
        },
        onNoForward = null,
        onRefreshBlocked = {
            Toast.makeText(requireContext(), getString(R.string.webview_refresh_need_network), Toast.LENGTH_SHORT).show()
        }
    ).also {
        it.bind(
            frame.webView,
            frame.btnWebBack,
            frame.btnWebPrevious,
            frame.btnWebRefresh,
            frame.btnWebHome,
            viewLifecycleOwner
        )
    }
}
```

> `clearHistoryAfterHome = true` 로 설정하면 Home 이동 후 뒤로 가기 히스토리를 지워  
> 홈 화면에서 Back 을 누르면 앱/상위 화면으로 빠지게 할 수 있습니다.

---

## 5. JS 다이얼로그 공용 핸들러 (`PelsWebViewAppAlertJsDialogHandler`)

```kotlin
private fun setupJsDialogs(frame: PelsWebViewFrame) {
    frame.webView.setJsDialogHandler(PelsWebViewAppAlertJsDialogHandler(requireContext()))
}
```

- `alert / confirm / prompt` 를 모두 `PelsAppAlertDialog` 기반 네이티브 다이얼로그로 표시합니다.
- 화면별로 다른 UX 가 필요하면, 별도 `PelsWebViewJsDialogHandler` 구현체를 만들어 교체할 수 있습니다.

---

## 6. 로딩/에러/재시도 프레임 (`bindCommonFrame`)

```kotlin
private fun setupCommonFrame(frame: PelsWebViewFrame) {
    frame.webView.bindCommonFrame(
        progressBar = frame.progressBar,
        errorView = frame.errorView,
        tvErrorMessage = frame.tvError,
        btnRetry = frame.btnRetry,
        retryUrlProvider = { PelsWebViewConfig.GUIDE_URL },
        onCanGoBackChanged = { canGoBack -> webNav?.onCanGoBackChanged(canGoBack) }
    )
}
```

- 페이지 로딩 시작/종료/에러에 따라 ProgressBar/에러 레이아웃/Back 버튼 활성 여부를 자동 제어합니다.
- 각 화면에서 별도로 처리할 필요 없이, 이 한 번의 호출로 공통 동작을 사용합니다.

---

## 7. WebView 이벤트 로깅 (`PelsWebViewListener`)

```kotlin
private fun setupWebViewLogging(frame: PelsWebViewFrame) {
    frame.webView.setListener(object : PelsWebViewListener {
        override fun onPageStarted(url: String) {
            PelsAppLog.d(PelsLogTags.WEB_VIEW, "Sample onPageStarted url=$url")
        }

        override fun onPageFinished(url: String) {
            PelsAppLog.d(PelsLogTags.WEB_VIEW, "Sample onPageFinished url=$url")
            webNav?.onPageFinished(url)
        }

        override fun onReceivedError(description: String?, failingUrl: String?) { ... }
        override fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) { ... }
    })
}
```

- 화면별 특화 로직(로그, 특정 URL 도달 시 동작 등)은 이 Listener 안에서만 구현하면 됩니다.

---

## 8. JS Bridge 처리 (`PelsWebViewBridgeHandler` 사용)

Web → Android 의 `method/payload(JSON)` 처리는 공용 핸들러가 담당하고,  
