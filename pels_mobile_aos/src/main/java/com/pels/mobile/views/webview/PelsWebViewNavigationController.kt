package com.pels.mobile.views.webview

import android.widget.ImageButton
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.frame.network.PelsNetworkMonitor
import com.pels.mobile.frame.network.PelsNetworkState

/**
 * WebView **외곽(UI 상단 include 등)** 에 위치한 내비게이션 버튼들을 공용 기능으로 묶는 컨트롤러.
 *
 * 레이아웃 상 버튼은 WebView 밖에 있지만, 동작은 WebView 상태(`canGoBack`, `canGoForward`, `reload`,
 * `loadUrl`, `clearHistory`)에 결합되어야 하므로 `views.webview` 패키지 내 기능으로 분리해 제공한다.
 *
 * **포함 기능**
 * - Back: `goBack`
 * - Previous(Forward): `goForward`
 * - Refresh: 현재 URL `reload` (네트워크 차단 시 안내 + 복구 시 자동 재시도 옵션)
 * - Home: 홈 URL 로드 + (옵션) 홈 진입 후 히스토리 삭제(Back/Forward 눌러도 홈 유지)
 *
 * **사용 예 (Fragment/Activity 어디서나)**
 *
 * ```kotlin
 * val nav = PelsWebViewNavigationController(
 *   homeUrlProvider = { HOME_URL },
 *   clearHistoryAfterHome = true,
 *   onNoBack = { /* toast 등 */ },
 *   onNoForward = null,
 *   onRefreshBlocked = { /* 네트워크 복구 후 새로고침 안내 */ }
 * )
 *
 * nav.bind(
 *   webView = webView,
 *   btnBack = btnWebBack,
 *   btnForward = btnWebPrevious,
 *   btnRefresh = btnWebRefresh,
 *   btnHome = btnWebHome,
 *   lifecycleOwner = viewLifecycleOwner // 네트워크 자동 재시도 필요 시
 * )
 *
 * webView.bindCommonFrame(..., onCanGoBackChanged = nav::onCanGoBackChanged)
 * webView.setListener(object : PelsWebViewListener {
 *   override fun onPageFinished(url: String) { nav.onPageFinished() }
 * })
 *
 * override fun onDestroy() { nav.unbind() }
 * ```
 */
class PelsWebViewNavigationController(
    private val homeUrlProvider: () -> String,
    private val clearHistoryAfterHome: Boolean = false,
    private val onNoBack: (() -> Unit)? = null,
    private val onNoForward: (() -> Unit)? = null,
    /** 네트워크가 BLOCKED 일 때 어떤 버튼이든 눌렀을 때 공통으로 호출되는 콜백 (예: \"네트워크 연결\" 토스트) */
    private val onRefreshBlocked: (() -> Unit)? = null
) {
    private var webView: PelsWebView? = null
    private var btnBack: ImageButton? = null
    private var btnForward: ImageButton? = null
    private var btnRefresh: ImageButton? = null
    private var btnHome: ImageButton? = null

    private var clearHistoryOnNextFinish: Boolean = false
    private var lastNetworkState: PelsNetworkState = PelsNetworkState.UNKNOWN
    private var pendingReloadWhenNetworkOk: Boolean = false
    private var networkOwner: LifecycleOwner? = null
    private var networkObserver: Observer<PelsNetworkState>? = null

    fun bind(
        webView: PelsWebView,
        btnBack: ImageButton,
        btnForward: ImageButton,
        btnRefresh: ImageButton,
        btnHome: ImageButton,
        lifecycleOwner: LifecycleOwner? = null
    ) {
        this.webView = webView
        this.btnBack = btnBack
        this.btnForward = btnForward
        this.btnRefresh = btnRefresh
        this.btnHome = btnHome
        // 초기 네트워크 상태를 반영 (attachNetwork 콜백을 기다리기 전에도 동작하도록)
        lastNetworkState = PelsNetworkMonitor.state.value ?: PelsNetworkState.UNKNOWN
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "Nav.bind: initialNetworkState=$lastNetworkState url=${webView.url}"
        )

        btnBack.setOnClickListener {
            val wv = this.webView ?: return@setOnClickListener
            if (lastNetworkState == PelsNetworkState.BLOCKED) {
                onRefreshBlocked?.invoke()
                return@setOnClickListener
            }
            if (wv.canGoBack()) {
                // 일반적인 히스토리 이동: 한 단계 뒤로
                wv.goBack()
                updateNavButtonsEnabled(wv)
            } else {
                // 히스토리가 없는데 현재 URL이 홈이 아니라면, 홈으로 이동 후
                // onPageFinished 에서 히스토리를 정리하도록 위임한다.
                val currentUrl = wv.url
                val isHome = currentUrl?.let { isHomeUrl(it) } ?: false
                PelsAppLog.d(
                    PelsLogTags.WEB_VIEW,
                    "Nav.btnBack: canGoBack=false, currentUrl=$currentUrl, isHome=$isHome"
                )
                if (!isHome) {
                    val home = homeUrlProvider()
                    PelsAppLog.d(
                        PelsLogTags.WEB_VIEW,
                        "Nav.btnBack: no history but not home -> loadUrl(home=$home)"
                    )
                    wv.loadUrl(home)
                    updateNavButtonsEnabled(wv)
                } else {
                    onNoBack?.invoke()
                }
            }
        }

        btnForward.setOnClickListener {
            val wv = this.webView ?: return@setOnClickListener
            if (lastNetworkState == PelsNetworkState.BLOCKED) {
                onRefreshBlocked?.invoke()
                return@setOnClickListener
            }
            if (wv.canGoForward()) wv.goForward() else onNoForward?.invoke()
            updateNavButtonsEnabled(wv)
        }

        btnRefresh.setOnClickListener {
            val wv = this.webView ?: return@setOnClickListener
            // 네트워크가 차단(BLOCKED)인 경우: 사용자가 \"복구 후 새로고침\"을 누르도록 안내 + (옵션) 복구 시 자동 재시도
            if (lastNetworkState == PelsNetworkState.BLOCKED) {
                pendingReloadWhenNetworkOk = true
                onRefreshBlocked?.invoke()
                return@setOnClickListener
            }
            wv.reload()
        }

        btnHome.setOnClickListener {
            val wv = this.webView ?: return@setOnClickListener
            if (lastNetworkState == PelsNetworkState.BLOCKED) {
                onRefreshBlocked?.invoke()
                return@setOnClickListener
            }
            if (clearHistoryAfterHome) {
                // Home 이동 후 이전 히스토리를 모두 삭제하여, Back을 눌러도 Home이 유지되도록 한다.
                clearHistoryOnNextFinish = true
                btnBack.isEnabled = false
                btnForward.isEnabled = false
            }
            wv.loadUrl(homeUrlProvider())
        }

        // 초기 상태 반영
        updateNavButtonsEnabled(webView)

        // 네트워크 상태 구독(선택): 어디서든 주입 가능하도록 lifecycleOwner를 받는다.
        if (lifecycleOwner != null) attachNetwork(lifecycleOwner)
    }

    /**
     * 안드로이드 물리 Back 키를 WebView 히스토리 Back과 연결하기 위한 핸들러.
     *
     * - 네트워크가 BLOCKED 인 경우 => 기존 네트워크 상태 안내 콜백 호출
     * - WebView 히스토리가 있으면 goBack 수행 후 true 반환
     * - WebView 히스토리가 없고 현재 URL이 홈이 아니면 홈 URL로 이동 loadUrl 진행 후 true 반환
     * - WebView 히스토리가 없고 현재 URL이 이미 홈이면 false 반환 (Activity back 처리)
     */
    fun handlePhysicalBack(): Boolean {
        val wv = webView ?: run {
            PelsAppLog.d(PelsLogTags.WEB_VIEW, "Nav.handlePhysicalBack: webView=null -> false")
            return false
        }
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "Nav.handlePhysicalBack: state=$lastNetworkState canGoBack=${wv.canGoBack()} url=${wv.url}"
        )
        if (lastNetworkState == PelsNetworkState.BLOCKED) {
            onRefreshBlocked?.invoke()
            PelsAppLog.d(PelsLogTags.WEB_VIEW, "Nav.handlePhysicalBack: BLOCKED -> consume=true")
            return true
        }
        if (wv.canGoBack()) {
            wv.goBack()
            updateNavButtonsEnabled(wv)
            PelsAppLog.d(PelsLogTags.WEB_VIEW, "Nav.handlePhysicalBack: goBack() executed -> true")
            return true
        }

        // WebView 기준 히스토리는 없지만, 현재 URL이 홈이 아니라면
        // \"안내 홈 화면\"으로 한 단계 Back 한 것처럼 동작하도록 홈 URL로 이동시킨다.
        val currentUrl = wv.url
        val isHome = currentUrl?.let { isHomeUrl(it) } ?: false
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "Nav.handlePhysicalBack: canGoBack=false, currentUrl=$currentUrl, isHome=$isHome"
        )
        if (!isHome) {
            val home = homeUrlProvider()
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "Nav.handlePhysicalBack: no history but not home -> loadUrl(home=$home)"
            )
            wv.loadUrl(home)
            updateNavButtonsEnabled(wv)
            return true
        }

        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "Nav.handlePhysicalBack: at home with no history -> false"
        )
        return false
    }

    /** 공용 프레임 bindCommonFrame의 onCanGoBackChanged에 연결하기 위한 콜백. */
    fun onCanGoBackChanged(canGoBack: Boolean) {
        val wv = webView
        btnBack?.isEnabled = canGoBack
        if (wv != null) btnForward?.isEnabled = wv.canGoForward()
    }

    /**
     * 네트워크 상태를 구독하여, BLOCKED → GOOD/WEAK 전환 시 pending reload를 자동 수행한다.
     * Activity/Fragment 어디서든 lifecycleOwner만 넘기면 동작한다.
     */
    fun attachNetwork(lifecycleOwner: LifecycleOwner) {
        detachNetwork()
        networkOwner = lifecycleOwner
        val obs = Observer<PelsNetworkState> { state ->
            lastNetworkState = state
            if (pendingReloadWhenNetworkOk && state != PelsNetworkState.BLOCKED) {
                pendingReloadWhenNetworkOk = false
                webView?.reload()
            }
        }
        networkObserver = obs
        PelsNetworkMonitor.state.observe(lifecycleOwner, obs)
    }

    fun detachNetwork() {
        val owner = networkOwner ?: return
        val obs = networkObserver ?: return
        PelsNetworkMonitor.state.removeObserver(obs)
        networkOwner = null
        networkObserver = null
    }

    /**
     * 화면별 Listener에서 onPageFinished 시점에 호출한다.
     *
     * 요구사항: \"홈 화면에 도달하면 기존 히스토리는 삭제\".
     * - Home 버튼으로 이동했을 때 뿐 아니라, 사용자 히스토리 Back으로 홈에 도달하는 경우에도 동일하게 적용한다.
     */
    fun onPageFinished(currentUrl: String? = null) {
        if (!clearHistoryAfterHome) {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "Nav.onPageFinished: clearHistoryAfterHome=false url=$currentUrl"
            )
            return
        }
        val url = currentUrl ?: run {
            PelsAppLog.d(PelsLogTags.WEB_VIEW, "Nav.onPageFinished: url=null -> skip")
            return
        }
        val isHome = isHomeUrl(url)
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "Nav.onPageFinished: url=$url isHome=$isHome"
        )
        if (!isHome) return
        val wv = webView ?: run {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "Nav.onPageFinished: webView=null -> skip clearHistory"
            )
            return
        }
        wv.clearHistory()
        clearHistoryOnNextFinish = false
        // 히스토리 삭제 후 Back/Forward는 비활성화(홈 유지)
        updateNavButtonsEnabled(wv)
    }

    fun unbind() {
        detachNetwork()
        btnBack?.setOnClickListener(null)
        btnForward?.setOnClickListener(null)
        btnRefresh?.setOnClickListener(null)
        btnHome?.setOnClickListener(null)
        webView = null
        btnBack = null
        btnForward = null
        btnRefresh = null
        btnHome = null
        clearHistoryOnNextFinish = false
        pendingReloadWhenNetworkOk = false
    }

    private fun updateNavButtonsEnabled(webView: PelsWebView) {
        btnBack?.isEnabled = webView.canGoBack()
        btnForward?.isEnabled = webView.canGoForward()
    }

    private fun isHomeUrl(url: String): Boolean {
        return normalizeUrl(url) == normalizeUrl(homeUrlProvider())
    }

    private fun normalizeUrl(url: String): String {
        // query/hash 차이는 무시하고, trailing slash를 통일해 홈 매칭 안정화
        val base = url.substringBefore('#').substringBefore('?')
        return if (base.endsWith("/")) base.dropLast(1) else base
    }
}

