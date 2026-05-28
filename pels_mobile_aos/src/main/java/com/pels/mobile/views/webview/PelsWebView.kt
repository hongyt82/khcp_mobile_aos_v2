package com.pels.mobile.views.webview

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import com.pels.mobile.R
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsGlobalConfig
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.views.webview.jsbridge.PelsWebViewJsBridge
import com.pels.mobile.views.webview.jsdialog.PelsWebViewJsDialogHandler

/**
 * 앱 공용 WebView 프레임.
 *
 * - 공통 설정 (JavaScript, DOMStorage, 뷰포트, 줌, 캐시 등) 적용
 * - JavaScript ↔ Android 브릿지 (postMessage 형태) 지원
 * - 페이지 로딩/에러(특히 4xx/5xx) 콜백 제공
 * - JS 기본 다이얼로그(alert/confirm/prompt) 처리(기본/커스텀)
 * - WebViewClient/WebChromeClient 구현은 별도 클래스에 분리되어 확장 가능
 *
 * 화면에서는 레이아웃에 이 뷰를 배치하고, 필요 시 아래를 조합해 사용한다.
 * - `setListener(PelsWebViewListener)` : 화면별 로깅/동작 훅
 * - `setJavascriptBridgeListener(PelsWebViewJavascriptBridgeListener)` : Web → Android 이벤트 수신
 * - `setJsDialogHandler(PelsWebViewJsDialogHandler)` : JS alert/confirm/prompt 커스텀 UX
 * - `bindCommonFrame(...)` : 로딩/에러/재시도 UI 공용 처리
 *
 * 상단 내비게이션(Back/Forward/Refresh/Home)은 WebView 밖의 UI이므로
 * [PelsWebViewNavigationController]로 결합하여 공용화한다.
 */
class PelsWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : WebView(context, attrs, defStyleAttr) {

    private var listener: PelsWebViewListener? = null
    private var uiListener: PelsWebViewListener? = null
    private var bridgeListener: PelsWebViewJavascriptBridgeListener? = null
    private var jsDialogHandler: PelsWebViewJsDialogHandler? = null
    private var isShowingErrorFrame: Boolean = false
    private val defaultJsDialogHandler: PelsWebViewJsDialogHandler =
        PelsWebViewDefaultJsDialogHandler()
    private val jsBridge = PelsWebViewJsBridge { method, payload ->
        bridgeListener?.onJavascriptMessage(method, payload)
    }

    fun setListener(listener: PelsWebViewListener?) {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "setListener: listener=$listener")
        this.listener = listener
    }

    /**
     * WebView + 로딩 + 에러(재시도) UI 를 공용 프레임으로 바인딩한다.
     *
     * 화면(Fragment/Activity)에서는 레이아웃만 include 하고, 아래 바인딩만 호출하면
     * 로딩/에러 표시를 공용으로 사용할 수 있다.
     *
     * @param retryUrlProvider 재시도 시 로드할 URL (보통 최초 URL)
     * @param onCanGoBackChanged 페이지 이벤트 후 canGoBack 상태 전달 (상단 Back 버튼 enable 처리용)
     */
    fun bindCommonFrame(
        progressBar: ProgressBar,
        errorView: ViewGroup,
        tvErrorMessage: TextView,
        tvErrorReason: TextView? = null,
        btnRetry: Button,
        retryUrlProvider: () -> String,
        onCanGoBackChanged: ((Boolean) -> Unit)? = null
    ) {
        val blankUrl = "about:blank"
        btnRetry.setOnClickListener {
            isShowingErrorFrame = false
            errorView.visibility = View.GONE
            tvErrorReason?.visibility = View.GONE
            progressBar.visibility = View.VISIBLE
            loadUrl(retryUrlProvider())
        }

        fun showReason(reason: String?) {
            val text = reason?.trim().orEmpty()
            if (tvErrorReason == null) return
            if (text.isBlank()) {
                tvErrorReason.visibility = View.GONE
            } else {
                tvErrorReason.text = text
                tvErrorReason.visibility = View.VISIBLE
            }
        }

        uiListener = object : PelsWebViewListener {
            override fun onPageStarted(url: String) {
                // 에러 UI 표시를 위해 about:blank 를 로드하는 경우,
                // onPageStarted 에서 errorView 를 다시 숨겨버리는 충돌을 방지한다.
                if (isShowingErrorFrame && url == blankUrl) {
                    progressBar.visibility = View.GONE
                    return
                }
                isShowingErrorFrame = false
                progressBar.visibility = View.VISIBLE
                errorView.visibility = View.GONE
                tvErrorReason?.visibility = View.GONE
                this@PelsWebView.visibility = View.VISIBLE
                onCanGoBackChanged?.invoke(canGoBack())
            }

            override fun onPageFinished(url: String) {
                progressBar.visibility = View.GONE
                onCanGoBackChanged?.invoke(canGoBack())
            }

            override fun onReceivedError(description: String?, failingUrl: String?) {
                progressBar.visibility = View.GONE
                // 이전 에러 페이지 내용을 제거하기 위해 빈 페이지로 초기화
                isShowingErrorFrame = true
                loadUrl(blankUrl)
                this@PelsWebView.visibility = View.GONE
                tvErrorMessage.text = context.getString(R.string.load_failed)
                showReason(description)
                errorView.visibility = View.VISIBLE
            }

            override fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {
                progressBar.visibility = View.GONE
                // 이전 에러 페이지 내용을 제거하기 위해 빈 페이지로 초기화
                isShowingErrorFrame = true
                loadUrl(blankUrl)
                this@PelsWebView.visibility = View.GONE
                tvErrorMessage.text = context.getString(R.string.server_error_format, statusCode)
                showReason(description)
                errorView.visibility = View.VISIBLE
            }
        }
    }

    /** 공용 프레임 바인딩 해제 (필요 시). */
    fun unbindCommonFrame() {
        uiListener = null
    }

    fun setJavascriptBridgeListener(listener: PelsWebViewJavascriptBridgeListener?) {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "setJavascriptBridgeListener: listener=$listener")
        this.bridgeListener = listener
    }

    /**
     * JS 기본 다이얼로그(alert/confirm/prompt) 처리 핸들러를 지정한다.
     * 지정하지 않으면 앱 공용 기본 구현(네이티브 AlertDialog)으로 처리한다.
     */
    fun setJsDialogHandler(handler: PelsWebViewJsDialogHandler?) {
        this.jsDialogHandler = handler
    }

    init {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "init: PelsWebView created")
        initSettings()
        initClients()
        addJavascriptInterface(jsBridge, PelsWebViewConfig.JS_BRIDGE_NAME)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun initSettings() {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "initSettings")

        // chrome://inspect 를 통한 WebView 디버깅은 Debug 빌드에서만 허용
        val debugEnabled = PelsGlobalConfig.isDebugBuild()
        WebView.setWebContentsDebuggingEnabled(debugEnabled)
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "setWebContentsDebuggingEnabled(debug=$debugEnabled)"
        )

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            // 화면 폭에 맞게 컨텐츠가 보이도록 뷰포트/오버뷰 설정
            useWideViewPort = true
            loadWithOverviewMode = true
            // 텍스트만 확대되는 것을 방지 (100% 고정)
            textZoom = 100
            cacheMode = WebSettings.LOAD_DEFAULT
            allowFileAccess = false
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = true
            setupFocus(this@PelsWebView)
        }
        isHorizontalScrollBarEnabled = false
        isVerticalScrollBarEnabled = true

        // 세션/쿠키 기반 인증 및 WebView 간 세션 공유를 위해 쿠키 사용을 명시적으로 허용한다.
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            // SSO/리다이렉트/iframe 인증 등에서 3rd-party cookie가 필요한 케이스를 위해 명시적으로 허용한다.
            // (일부 기기/OS에서 예외가 발생할 수 있어 안전하게 처리)
            runCatching {
                setAcceptThirdPartyCookies(this@PelsWebView, true)
            }
        }
    }

    private fun initClients() {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "initClients")
        webChromeClient = PelsWebViewChromeClient(
            jsDialogHandlerProvider = { jsDialogHandler },
            defaultJsDialogHandler = defaultJsDialogHandler
        )

        webViewClient = PelsWebViewClientImpl(
            getUiListener = { uiListener },
            getListener = { listener }
        )
    }

    private fun setupFocus(view: View) {
        view.isFocusable = true
        view.isFocusableInTouchMode = true
        view.requestFocus()
        view.requestFocusFromTouch()
    }

    override fun loadUrl(url: String) {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "loadUrl url=$url")
        super.loadUrl(url)
    }

    override fun loadUrl(url: String, additionalHttpHeaders: MutableMap<String, String>) {
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "loadUrl url=$url headers=$additionalHttpHeaders")
        super.loadUrl(url, additionalHttpHeaders)
    }

}

