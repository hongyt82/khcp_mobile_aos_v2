package com.pels.mobile.views.webview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import com.pels.mobile.R
import com.pels.mobile.utils.config.PelsAppLog
import com.pels.mobile.utils.config.PelsLogTags
import com.pels.mobile.databinding.FragmentCommonWebviewContainerBinding
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.utils.network.PelsNetworkMonitor
import com.pels.mobile.utils.network.PelsNetworkState

/**
 * 공용 WebView 컨테이너 Fragment.
 *
 * - 단일 WebView 인스턴스 + 상단 내비게이션 버튼(Back/Forward/Refresh/Home) + 로딩/에러 레이아웃을 포함한다.
 * - 같은 호스트 내 여러 subpath(URL)를 로드하는 구조를 기본 전제로 한다.
 * - 호출 측에서는 이 Fragment를 생성한 뒤 [baseUrlProvider]와 [loadSubPath] 등을 설정하여 사용한다.
 */
class CommonFragmentWebViewContainer : Fragment(), PelsFragmentStaticRefReleasable {

    private lateinit var binding: FragmentCommonWebviewContainerBinding
    private var webNav: PelsWebViewNavigationController? = null
    private lateinit var frame: PelsWebViewFrame

    /** onViewCreated 이전에 들어온 loadSubPath 요청을 보관하기 위한 구조 */
    private data class PendingRequest(
        val subPath: String,
        val query: Map<String, String?>
    )

    private var pendingRequest: PendingRequest? = null

    /** 홈 버튼·재시도 버튼에서 사용할 \"초기 로드 URL\" (subPath·query 포함) */
    private var homeUrl: String? = null

    /**
     * 외부에서 명시적으로 지정한 Home URL.
     *
     * - null 이면 [homeUrl] (최초 loadSubPath 로 계산된 URL)을 사용한다.
     * - 화면/메뉴별로 고정 Home 경로가 있다면 이 값을 설정해 사용한다.
     */
    var explicitHomeUrl: String? = null

    /** 공통 base URL (host 포함). 기본값은 Root BASE_URL. */
    var baseUrlProvider: () -> String = { PelsWebViewConfig.BASE_URL }

    /** 페이지 시작·완료 시 추가 동작을 위한 훅. */
    var onPageStarted: ((String) -> Unit)? = null
    var onPageFinished: ((String) -> Unit)? = null

    /**
     * JS Bridge 를 통해 Web → Android 이벤트를 전달받았을 때 호출되는 훅.
     *
     * - Fragment/Activity 에서 필요 시 주입하여 API 연계 로직을 구현한다.
     * - 설정되지 않은 경우에는 단순 로깅만 수행한다.
     */
    var onBridgeShowNativeAlert: ((method: String, message: String?, rawPayload: String?) -> Unit)? =
        null
    var onBridgeShowNativeInput: ((
        method: String,
        field: String?,
        value: String?,
        rawPayload: String?
    ) -> Unit)? = null
    var onBridgeCallNativeApi: ((
        endpoint: String?,
        method: String?,
        params: Map<String, String>?,
        rawPayload: String?
    ) -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.fragment_common_webview_container,
            container,
            false
        )
        binding.lifecycleOwner = viewLifecycleOwner
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        PelsAppLog.d(PelsLogTags.WEB_VIEW, "CommonFragmentWebViewContainer.onViewCreated")

        // fragment 전체 루트에서 WebView + 내비게이션 버튼을 모두 찾도록 설정
        // (nav row 는 별도 include 이므로, include_webview_content 만 넘기면 nav 버튼 ID 를 찾지 못해 NPE 발생)
        frame = PelsWebViewFrame.fromRoot(
            binding.root
        )

        setupNavigation()
        setupCommonFrame()
        setupWebViewLogging()
        setupJsBridge()
        observeNetworkState()

        // 회전 등으로 Fragment 가 재생성된 경우, WebView 상태를 우선 복원한다.
        // - URL, 히스토리, 스크롤 위치 등은 saveState/restoreState 로 유지된다.
        // - 이 경우에는 별도의 초기 로드(setupInitialLoad)나 pendingRequest 처리를 하지 않는다.
        if (savedInstanceState != null) {
            val restored = frame.webView.restoreState(savedInstanceState)
            homeUrl = savedInstanceState.getString("homeUrl")
            explicitHomeUrl = savedInstanceState.getString("explicitHomeUrl")
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "CommonWebViewContainer.onViewCreated restoreState restored=$restored url=${frame.webView.url}"
            )
            return
        }

        // onViewCreated 이전에 요청된 loadSubPath 가 있으면 여기서 처리
        val cached = pendingRequest
        if (cached != null) {
            loadSubPathInternal(cached.subPath, cached.query)
            pendingRequest = null
        } else {
            // 최초 진입 시 기본 baseUrl 로드
            setupInitialLoad()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // WebView 가 초기화된 경우에만 상태를 저장한다.
        if (this::frame.isInitialized) {
            val saved = frame.webView.saveState(outState)
            outState.putString("homeUrl", homeUrl)
            outState.putString("explicitHomeUrl", explicitHomeUrl)
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "CommonWebViewContainer.onSaveInstanceState saved=$saved url=${frame.webView.url}"
            )
        }
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            // 다시 보일 때 현재 baseUrl 을 기준으로 홈을 새로 로드할지 여부는 상황에 따라 조정 가능.
            // 기본 구현은 기존 페이지를 유지한다.
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "CommonWebViewContainer.onHiddenChanged hidden=$hidden url=${frame.webView.url}"
            )
        }
    }

    override fun releaseStaticRefOnDestroy() = Unit

    override fun releaseStaticRefOnDetach(isRemoving: Boolean) = Unit

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        pendingRequest = null
        frame.webView.apply {
            setJsDialogHandler(null)
            unbindCommonFrame()
        }
        webNav?.unbind()
        webNav = null
        PelsFragmentCleanup.onDestroy(this)
    }

    /**
     * 같은 호스트 내의 subpath + 쿼리 형태 URL을 빌드해 로드한다.
     *
     * @param subPath 예: "/menu1/list" 또는 "menu1/list"
     * @param query 쿼리 파라미터 (예: "id" to "사원번호")
     */
    fun loadSubPath(subPath: String, query: Map<String, String?> = emptyMap()) {
        // 아직 view/frame 이 준비되지 않은 경우, onViewCreated 이후에 처리하도록 보관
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
            subPath.isBlank() -> ""
            subPath.startsWith("/") -> subPath
            else -> "/$subPath"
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
        PelsAppLog.d(PelsLogTags.WEB_VIEW, "CommonWebViewContainer.loadSubPath url=$url")
        // 처음 설정되었거나, 명시적으로 홈 URL을 갱신하고 싶은 경우를 위해 항상 최신 URL을 저장
        homeUrl = url
        frame.webView.loadUrl(url)
    }

    private fun setupNavigation() {
        webNav = PelsWebViewNavigationController(
            // 홈 버튼은 우선 외부에서 지정한 URL, 없으면 \"초기 로드 URL\"(subPath·query 포함)을 기준으로 동작한다.
            homeUrlProvider = { explicitHomeUrl ?: homeUrl ?: baseUrlProvider() },
            clearHistoryAfterHome = true,
            onNoBack = {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.detail_none),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onNoForward = null,
            onRefreshBlocked = {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.webview_refresh_need_network),
                    Toast.LENGTH_SHORT
                ).show()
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

    private fun setupCommonFrame() {
        frame.webView.bindCommonFrame(
            progressBar = frame.progressBar,
            errorView = frame.errorView,
            tvErrorMessage = frame.tvError,
            tvErrorReason = frame.tvErrorReason,
            btnRetry = frame.btnRetry,
            retryUrlProvider = { explicitHomeUrl ?: homeUrl ?: baseUrlProvider() },
            onCanGoBackChanged = { canGoBack -> webNav?.onCanGoBackChanged(canGoBack) }
        )
    }

    private fun setupWebViewLogging() {
        frame.webView.setListener(object : PelsWebViewListener {
            override fun onPageStarted(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "CommonWebView.onPageStarted url=$url")
                onPageStarted?.invoke(url)
            }

            override fun onPageFinished(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "CommonWebView.onPageFinished url=$url")
                webNav?.onPageFinished(url)
                onPageFinished?.invoke(url)
            }

            override fun onReceivedError(description: String?, failingUrl: String?) {
                PelsAppLog.e(
                    PelsLogTags.WEB_VIEW,
                    "CommonWebView.onReceivedError desc=$description url=$failingUrl"
                )
            }

            override fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {
                PelsAppLog.e(
                    PelsLogTags.WEB_VIEW,
                    "CommonWebView.onReceivedHttpError code=$statusCode desc=$description url=$url"
                )
            }
        })
    }

    private fun setupJsBridge() {
        frame.webView.setJavascriptBridgeListener(
            PelsWebViewBridgeHandler(
                object : PelsWebViewBridgeHandler.Listener {
                    override fun onShowNativeAlert(message: String?, rawPayload: String?) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "CommonWebViewBridge.onShowNativeAlert message=$message payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                        onBridgeShowNativeAlert?.invoke(
                            PelsWebViewConfig.METHOD_SHOW_NATIVE_ALERT,
                            message,
                            rawPayload
                        )
                    }

                    override fun onShowNativeInput(
                        field: String?,
                        value: String?,
                        rawPayload: String?
                    ) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "CommonWebViewBridge.onShowNativeInput field=$field valuePreview=${
                                value?.take(
                                    50
                                )
                            }"
                        )
                        onBridgeShowNativeInput?.invoke(
                            PelsWebViewConfig.METHOD_SHOW_NATIVE_INPUT,
                            field,
                            value,
                            rawPayload
                        )
                    }

                    override fun onCallNativeApi(
                        endpoint: String?,
                        method: String?,
                        params: Map<String, String>?,
                        rawPayload: String?
                    ) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "CommonWebViewBridge.onCallNativeApi endpoint=$endpoint method=$method params=$params"
                        )
                        onBridgeCallNativeApi?.invoke(endpoint, method, params, rawPayload)
                    }

                    override fun onUnknown(method: String, rawPayload: String?) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "CommonWebViewBridge.onUnknown method=$method payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                    }
                }
            )
        )
    }

    /** 최초 진입 시 baseUrl 로드 (네트워크 차단 시에는 안내 레이아웃 표시). */
    private fun setupInitialLoad() {
        // 특정 메뉴에서 이미 subPath 기반 로드를 예약한 경우, 여기서는 별도 초기 로드를 하지 않는다.
        if (pendingRequest != null) {
            return
        }

        val initialNetworkState = PelsNetworkMonitor.state.value
        if (initialNetworkState == PelsNetworkState.BLOCKED ||
            initialNetworkState == PelsNetworkState.UNKNOWN
        ) {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "CommonWebView initial state = $initialNetworkState -> show blocked layout"
            )
            frame.progressBar.visibility = View.GONE
            frame.webView.visibility = View.GONE
            frame.tvError.text = getString(R.string.webview_refresh_need_network)
            frame.errorView.visibility = View.VISIBLE
            frame.btnRetry.isEnabled = false
        } else {
            val url = baseUrlProvider()
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "CommonWebView initial loadUrl url=$url (network state=$initialNetworkState)"
            )
            frame.webView.loadUrl(url)
        }
    }

    private fun observeNetworkState() {
        PelsNetworkMonitor.state.observe(viewLifecycleOwner) { state ->
            if (state == PelsNetworkState.BLOCKED) {
                frame.progressBar.visibility = View.GONE
                frame.webView.visibility = View.GONE
                frame.tvError.text = getString(R.string.webview_refresh_need_network)
                frame.errorView.visibility = View.VISIBLE
                frame.btnRetry.isEnabled = false
            } else {
                frame.btnRetry.isEnabled = true
            }
        }
    }
}

