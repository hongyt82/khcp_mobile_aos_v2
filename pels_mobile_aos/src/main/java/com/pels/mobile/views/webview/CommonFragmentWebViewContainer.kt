package com.pels.mobile.views.webview

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.compose.animation.core.animateFloatAsState
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import com.pels.mobile.R
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.FragmentCommonWebviewContainerBinding
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.frame.network.PelsNetworkMonitor
import com.pels.mobile.frame.network.PelsNetworkState
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.PDF_INFO
import com.pels.mobile.dialogs.PelsAlertDialog
import com.pels.mobile.manager.DOFileManager
import com.pels.mobile.manager.PelsMainFragmentRegistry
import com.pels.mobile.viewmodel.PelsPdfDownloadViewModel
import kotlinx.coroutines.launch
import kotlin.getValue

/**
 * 공용 WebView 컨테이너 Fragment.
 *
 * - 단일 WebView 인스턴스 + 상단 내비게이션 버튼(Back/Forward/Refresh/Home) + 로딩/에러 레이아웃을 포함한다.
 * - 같은 호스트 내 여러 subpath(URL)를 로드하는 구조를 기본 전제로 한다.
 * - 호출 측에서는 이 Fragment를 생성한 뒤 [baseUrlProvider]와 [loadSubPath] 등을 설정하여 사용한다.
 */
class CommonFragmentWebViewContainer : Fragment(), PelsFragmentStaticRefReleasable {

    companion object {
        var listenerDownloadedDocument: ((DownloadedDocumentInfo) -> Unit)? = null
    }

    private val TAG = "CommonWebViewContainer"

    private val preloadHandler = Handler(Looper.getMainLooper())
    private var preloadTimeoutRunnable: Runnable? = null
    private val preloadTimeoutMs: Long = 8_000L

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

    private val viewModel: PelsPdfDownloadViewModel by viewModels()
    private var downloadDialog: AlertDialog? = null
    private var ddProgressBar: ProgressBar? = null
    private var ddTvPercent: TextView? = null
    private var ddTvCompletedCount: TextView? = null
    private var hideDownloadDialogRunnable: Runnable? = null
    private val listDoDownloadItem: MutableList<PDF_INFO> = mutableListOf()
    private var countDownloadItem = 0
    /** [beginDownloadSession] 이후 정상/실패 종료가 있었을 때만 완료 UI(Toast 등)를 허용 */
    private var downloadSessionActive = false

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

        runCatching {
            // fragment 전체 루트에서 WebView + 내비게이션 버튼을 모두 찾도록 설정
            // (nav row 는 별도 include 이므로, include_webview_content 만 넘기면 nav 버튼 ID 를 찾지 못해 NPE 발생)
            frame = PelsWebViewFrame.fromRoot(binding.root)
        }.getOrElse { e ->
            captureWebViewLoadIssue(
                phase = "init.frame_from_root_failed",
                url = null,
                detail = "PelsWebViewFrame.fromRoot failed",
                tr = e
            )
            throw e
        }

        // 최초 기동 시(=savedInstanceState가 null)에는 loadUrl 이전에 공백 시간이 길어질 수 있다.
        // 기존 onPageStarted 기반 로딩바 동작은 유지하되, 초기화 공백 구간만 프리로딩 표시로 커버한다.
        if (savedInstanceState == null) {
            frame.progressBar.visibility = View.VISIBLE
            frame.errorView.visibility = View.GONE
            frame.tvErrorReason?.visibility = View.GONE
            // WebView 초기화/브릿지 세팅이 길어져도 “흰 화면”이 아니라 로딩 상태가 먼저 보이게 한다.
            frame.webView.visibility = View.INVISIBLE
        }

        runCatching {
            setupNavigation()
        }.getOrElse { e ->
            captureWebViewLoadIssue(
                phase = "init.setup_navigation_failed",
                url = frame.webView.url,
                detail = "setupNavigation failed",
                tr = e
            )
            throw e
        }

        runCatching {
            setupCommonFrame()
        }.getOrElse { e ->
            captureWebViewLoadIssue(
                phase = "init.setup_common_frame_failed",
                url = frame.webView.url,
                detail = "setupCommonFrame failed",
                tr = e
            )
            throw e
        }

        runCatching {
            setupWebViewLogging()
        }.getOrElse { e ->
            captureWebViewLoadIssue(
                phase = "init.setup_webview_logging_failed",
                url = frame.webView.url,
                detail = "setupWebViewLogging failed",
                tr = e
            )
            throw e
        }

        runCatching {
            setupJsBridge()
        }.getOrElse { e ->
            captureWebViewLoadIssue(
                phase = "init.setup_js_bridge_failed",
                url = frame.webView.url,
                detail = "setupJsBridge failed",
                tr = e
            )
            throw e
        }

        runCatching {
            observeNetworkState()
        }.getOrElse { e ->
            captureWebViewLoadIssue(
                phase = "init.observe_network_failed",
                url = frame.webView.url,
                detail = "observeNetworkState failed",
                tr = e
            )
            // 네트워크 상태 관찰 실패는 치명적이지 않을 수 있어 계속 진행
        }

        // 회전 등으로 Fragment 가 재생성된 경우, WebView 상태를 우선 복원한다.
        // - URL, 히스토리, 스크롤 위치 등은 saveState/restoreState 로 유지된다.
        // - 이 경우에는 별도의 초기 로드(setupInitialLoad)나 pendingRequest 처리를 하지 않는다.
        if (savedInstanceState != null) {
            val restored = runCatching { frame.webView.restoreState(savedInstanceState) }
                .getOrElse { e ->
                    captureWebViewLoadIssue(
                        phase = "restore.restore_state_failed",
                        url = frame.webView.url,
                        detail = "restoreState failed",
                        tr = e
                    )
                    null
                }
            homeUrl = savedInstanceState.getString("homeUrl")
            explicitHomeUrl = savedInstanceState.getString("explicitHomeUrl")
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "CommonWebViewContainer.onViewCreated restoreState restored=$restored url=${frame.webView.url}"
            )
            return
        }

        // 최초 진입에서 loadUrl 자체가 늦어지는 경우를 대비해, 일정 시간 이상 진행이 없으면 에러 프레임으로 전환한다.
        // (정상적으로 onPageStarted/onPageFinished가 오면 즉시 취소됨)
        startPreloadTimeout()

        // onViewCreated 이전에 요청된 loadSubPath 가 있으면 여기서 처리
        val cached = pendingRequest
        if (cached != null) {
            loadSubPathInternal(cached.subPath, cached.query)
            pendingRequest = null
        } else {
            // 최초 진입 시 기본 baseUrl 로드
            setupInitialLoad()
        }

        viewModel.application = requireActivity().application
        observeDownload()
    }

    override fun onDestroyView() {
        cancelPreloadTimeout()
        cancelPendingHideDownloadDialog()
        super.onDestroyView()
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
        cancelPreloadTimeout()
        pendingRequest = null
        frame.webView.apply {
            setJsDialogHandler(null)
            unbindCommonFrame()
        }
        webNav?.unbind()
        webNav = null
        PelsFragmentCleanup.onDestroy(this)
    }

    private fun startPreloadTimeout() {
        cancelPreloadTimeout()
        preloadTimeoutRunnable = Runnable {
            // onPageStarted가 한 번이라도 왔다면 WebView는 VISIBLE로 올라갈 것이므로 이 타임아웃은 의미가 없다.
            // 반대로, 아직도 WebView가 INVISIBLE/GONE + progressBar가 보이는 상태라면 “초기화/첫 로드 지연”으로 간주한다.
            val isStillPreloading =
                this::frame.isInitialized &&
                        (frame.webView.visibility != View.VISIBLE) &&
                        frame.progressBar.isVisible &&
                        frame.errorView.visibility != View.VISIBLE

            if (!isStillPreloading) return@Runnable

            captureWebViewLoadIssue(
                phase = "preload.timeout",
                url = frame.webView.url ?: homeUrl ?: explicitHomeUrl,
                detail = "preload timeout after ${preloadTimeoutMs}ms (loadUrl not started or stalled)",
                tr = null
            )

            frame.progressBar.visibility = View.GONE
            frame.webView.visibility = View.GONE
            frame.errorView.visibility = View.VISIBLE
            frame.tvError.text = getString(R.string.webview_loading_timeout_title)
            frame.tvErrorReason?.text = getString(R.string.webview_loading_timeout_reason)
            frame.tvErrorReason?.visibility = View.VISIBLE
        }.also {
            preloadHandler.postDelayed(it, preloadTimeoutMs)
        }
    }

    private fun cancelPreloadTimeout() {
        preloadTimeoutRunnable?.let { preloadHandler.removeCallbacks(it) }
        preloadTimeoutRunnable = null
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
        val base = runCatching { baseUrlProvider() }.getOrElse { e ->
            captureWebViewLoadIssue(
                phase = "load.build_base_url_failed",
                url = null,
                detail = "baseUrlProvider failed subPath=$subPath queryKeys=${query.keys}",
                tr = e
            )
            throw e
        }
        val normalizedBase = if (base.endsWith("/")) base.dropLast(1) else base
        val normalizedPath = when {
            subPath.isBlank() -> ""
            subPath.startsWith("/") -> subPath
            else -> "/$subPath"
        }
        val queryString = query.entries
            .filter { it.key.isNotBlank() && it.value != null }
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
        runCatching {
            frame.webView.loadUrl(url)
        }.getOrElse { e ->
            captureWebViewLoadIssue(
                phase = "load.load_url_failed",
                url = url,
                detail = "frame.webView.loadUrl failed",
                tr = e
            )
            throw e
        }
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
                cancelPreloadTimeout()
                onPageStarted?.invoke(url)
            }

            override fun onPageFinished(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "CommonWebView.onPageFinished url=$url")
                webNav?.onPageFinished(url)
                cancelPreloadTimeout()
                onPageFinished?.invoke(url)
            }

            override fun onReceivedError(description: String?, failingUrl: String?) {
                PelsAppLog.e(
                    PelsLogTags.WEB_VIEW,
                    "CommonWebView.onReceivedError desc=$description url=$failingUrl"
                )
                captureWebViewLoadIssue(
                    phase = "page.received_error",
                    url = failingUrl,
                    detail = "desc=${description.orEmpty()}",
                    tr = null
                )
            }

            override fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {
                PelsAppLog.e(
                    PelsLogTags.WEB_VIEW,
                    "CommonWebView.onReceivedHttpError code=$statusCode desc=$description url=$url"
                )
                captureWebViewLoadIssue(
                    phase = "page.received_http_error",
                    url = url,
                    detail = "statusCode=$statusCode desc=${description.orEmpty()}",
                    tr = null
                )
            }
        })
    }

    fun canGoBack(): Boolean {
        return frame.webView.canGoBack()
    }

    fun goBack() = frame.webView.goBack()

    /**
     * 물리 Back 키를 상단 WebView 네비 뒤로가기와 동일한 정책으로 처리한다.
     * @return true 이면 WebView가 백을 소비(goBack·홈 이동·네트워크 안내)했으므로 Activity 백을 진행하지 않는다.
     */
    fun handlePhysicalBack(): Boolean = webNav?.handlePhysicalBack() ?: false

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
            captureWebViewLoadIssue(
                phase = "initial.network_blocked",
                url = null,
                detail = "initialNetworkState=$initialNetworkState",
                tr = null
            )
            frame.progressBar.visibility = View.GONE
            frame.webView.visibility = View.GONE
            frame.tvError.text = getString(R.string.webview_refresh_need_network)
            frame.errorView.visibility = View.VISIBLE
            frame.btnRetry.isEnabled = false
        } else {
            val url = runCatching { baseUrlProvider() }.getOrElse { e ->
                captureWebViewLoadIssue(
                    phase = "initial.base_url_provider_failed",
                    url = null,
                    detail = "baseUrlProvider failed (initial load)",
                    tr = e
                )
                throw e
            }
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "CommonWebView initial loadUrl url=$url (network state=$initialNetworkState)"
            )
            runCatching { frame.webView.loadUrl(url) }.getOrElse { e ->
                captureWebViewLoadIssue(
                    phase = "initial.load_url_failed",
                    url = url,
                    detail = "frame.webView.loadUrl failed (initial load)",
                    tr = e
                )
                throw e
            }
        }
    }

    private fun observeNetworkState() {
        PelsNetworkMonitor.state.observe(viewLifecycleOwner) { state ->
            if (state == PelsNetworkState.BLOCKED) {
                captureWebViewLoadIssue(
                    phase = "network.blocked",
                    url = frame.webView.url ?: homeUrl ?: explicitHomeUrl,
                    detail = "network blocked while showing webview",
                    tr = null
                )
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

    private fun captureWebViewLoadIssue(
        phase: String,
        url: String?,
        detail: String,
        tr: Throwable?
    ) {
        val msg = buildString {
            append("웹뷰로드를 하다 문제가 발생 이슈. ")
            append("phase="); append(phase)
            append(" url="); append(url ?: "null")
            append(" homeUrl="); append(homeUrl ?: "null")
            append(" explicitHomeUrl="); append(explicitHomeUrl ?: "null")
            append(" currentWebViewUrl="); append(if (this@CommonFragmentWebViewContainer::frame.isInitialized) frame.webView.url else "frame_not_initialized")
            append(" detail="); append(detail)
        }
        PelsAppLog.captureError(PelsLogTags.WEB_VIEW, msg, tr)
    }

    private fun observeDownload() {
        PelsMainFragmentRegistry.Event.eventRequestDownloandDocument.observe(viewLifecycleOwner) { message ->
            if (message == null) return@observe
            listDoDownloadItem.clear()
            try {
                val type = object : TypeToken<List<PDF_INFO>>() {}.type
                val result: List<PDF_INFO> = Gson().fromJson(message, type)
                listDoDownloadItem.addAll(result)
                countDownloadItem = listDoDownloadItem.size

                if (listDoDownloadItem.isNotEmpty()) {
                    beginDownloadSession()
                    viewModel.downloadCompletedText.postValue("${countDownloadItem - listDoDownloadItem.size}/$countDownloadItem")
                    val pdfInfo = listDoDownloadItem[0]
                    listDoDownloadItem.remove(pdfInfo)
                    viewModel.getItemInfo(pdfInfo.CHCK_SNO, pdfInfo.PWPL_ID)
                    PelsMainFragmentRegistry.Event.eventRequestDownloandDocument.postValue(null)
                } else {
                    PelsAlertDialog(
                        requireContext(),
                        "다운로드 할 문서가 없습니다.",
                        "다운로드 할 문서를 선택해 주세요."
                    ) {}.show()
                }

            } catch (e: Exception) {
                Log.e("JSON", "parse error", e)

                PelsAlertDialog(
                    requireContext(),
                    "다운로드 문서 정보를 파서할 수 없습니다.",
                    "${message}"
                ) {}.show()
            }
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                //Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
//                android.app.AlertDialog.Builder(requireContext())
//                    .setTitle("에러")
//                    .setMessage(it)
//                    .setPositiveButton("확인", null)
//                    .show()

                PelsAlertDialog(
                    requireContext(),
                    "에러가 발생했습니다.",
                    it
                ) {

                }.show()
            }
        }

        viewModel.downloadedPdfFile.observe(viewLifecycleOwner) { downloadInfo ->
            if (downloadInfo == null) return@observe
            viewLifecycleOwner.lifecycleScope.launch {
                DOFileManager.getInstance().insertDocument(downloadInfo)
                listenerDownloadedDocument?.invoke(downloadInfo)

                viewModel.downloadProgress.postValue(100)
                viewModel.downloadCompletedText.postValue("${countDownloadItem - listDoDownloadItem.size}/$countDownloadItem")

                if (listDoDownloadItem.isNotEmpty()) {
                    viewModel.downloadProgress.postValue(0)
                    applyDownloadDialogState(
                        progress = 0,
                        completedText = viewModel.downloadCompletedText.value
                    )
                    val pdfInfo = listDoDownloadItem[0]
                    listDoDownloadItem.remove(pdfInfo)
                    viewModel.getItemInfo(pdfInfo.CHCK_SNO, pdfInfo.PWPL_ID)
                } else {
                    viewModel.resetDownloadedPdfFile()
                    viewModel.isDownloading.postValue(false)
                }
            }
        }


        viewModel.downloadProgress.observe(viewLifecycleOwner) { progress ->
            if (progress == null) return@observe
            applyDownloadDialogState(
                progress = progress,
                completedText = viewModel.downloadCompletedText.value
            )
        }

        viewModel.downloadCompletedText.observe(viewLifecycleOwner) { text ->
            applyDownloadDialogState(
                progress = viewModel.downloadProgress.value ?: 0,
                completedText = text
            )
        }

        viewModel.isDownloading.observe(viewLifecycleOwner) { downloading ->
            if (downloading) {
                showDownloadDialog()
            } else if (viewModel.consumeDownloadAborted()) {
                // 배치 중간 실패: 남은 대기 목록 폐기 후 즉시 다이얼로그 종료
                downloadSessionActive = false
                listDoDownloadItem.clear()
                countDownloadItem = 0
                dismissDownloadDialogImmediately()
            } else if (downloadSessionActive) {
                // 초기 isDownloading=false 구독 시점에는 호출하지 않음 (WebView 로드 시 Toast 오발 방지)
                downloadSessionActive = false
                hideDownloadDialog()
            }
        }
    }

    /** 새 다운로드 세션 시작: 이전 hide 예약 취소 + progress 0 + 다이얼로그 표시 */
    private fun beginDownloadSession() {
        cancelPendingHideDownloadDialog()
        downloadSessionActive = true
        viewModel.prepareDownloadSession()
        viewModel.downloadProgress.postValue(0)
        viewModel.isDownloading.postValue(true)
    }

    private fun cancelPendingHideDownloadDialog() {
        hideDownloadDialogRunnable?.let { runnable ->
            view?.removeCallbacks(runnable)
        }
        hideDownloadDialogRunnable = null
    }

    private fun applyDownloadDialogState(progress: Int, completedText: String?) {
        ddProgressBar?.progress = progress
        ddTvPercent?.text = "$progress%"
        if (completedText != null) {
            ddTvCompletedCount?.visibility = View.VISIBLE
            ddTvCompletedCount?.text = completedText
        }
    }

    private fun showDownloadDialog() {
        cancelPendingHideDownloadDialog()

        if (downloadDialog?.isShowing == true) {
            applyDownloadDialogState(
                progress = viewModel.downloadProgress.value ?: 0,
                completedText = viewModel.downloadCompletedText.value
            )
            return
        }

        val dialogView = layoutInflater.inflate(R.layout.dialog_download, null)
        ddProgressBar = dialogView.findViewById(R.id.progressBar)
        ddTvPercent = dialogView.findViewById(R.id.tvPercent)
        ddTvCompletedCount = dialogView.findViewById(R.id.tvCompletedCount)

        downloadDialog?.dismiss()
        downloadDialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .create()

        applyDownloadDialogState(
            progress = viewModel.downloadProgress.value ?: 0,
            completedText = viewModel.downloadCompletedText.value
        )

        downloadDialog?.show()
    }

    private fun dismissDownloadDialogImmediately() {
        cancelPendingHideDownloadDialog()
        downloadDialog?.dismiss()
        downloadDialog = null
        ddProgressBar = null
        ddTvPercent = null
        ddTvCompletedCount = null
    }

    /** 전체 배치 정상 완료 시: 100% 표시 후 1초 뒤 Toast + dismiss 동시 처리 */
    private fun hideDownloadDialog() {
        if (countDownloadItem <= 0) {
            dismissDownloadDialogImmediately()
            return
        }

        cancelPendingHideDownloadDialog()

        val completedText = "$countDownloadItem/$countDownloadItem"
        viewModel.downloadCompletedText.value = completedText
        viewModel.downloadProgress.value = 100
        applyDownloadDialogState(progress = 100, completedText = completedText)

        hideDownloadDialogRunnable = Runnable {
            if (isAdded) {
                Toast.makeText(
                    requireContext(),
                    "작업문서에 다운로드 완료되었습니다.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            downloadDialog?.dismiss()
            downloadDialog = null
            ddProgressBar = null
            ddTvPercent = null
            ddTvCompletedCount = null
            hideDownloadDialogRunnable = null
            countDownloadItem = 0
        }.also { runnable ->
            view?.postDelayed(runnable, 1000)
        }
    }
}

