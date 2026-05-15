package com.pels.mobile.fragments.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import com.pels.mobile.R
import com.pels.mobile.manager.lifecycle.PelsFragmentCleanup
import com.pels.mobile.manager.lifecycle.PelsFragmentStaticRefReleasable
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.FragmentGuideBinding
import com.pels.mobile.views.webview.PelsWebView
import com.pels.mobile.views.webview.PelsWebViewConfig
import com.pels.mobile.views.webview.PelsWebViewListener
import com.pels.mobile.views.webview.PelsWebViewNavigationController
import com.pels.mobile.views.webview.PelsWebViewBridgeHandler
import com.pels.mobile.views.webview.PelsWebViewFrame
import com.pels.mobile.views.webview.jsdialog.PelsWebViewAppAlertJsDialogHandler
import com.pels.mobile.frame.network.PelsNetworkMonitor
import com.pels.mobile.frame.network.PelsNetworkState
import com.pels.mobile.manager.PelsMainFragmentRegistry

class PelsGuideFragment : Fragment(), PelsFragmentStaticRefReleasable {

    companion object {
        @Volatile
        private var instance: PelsGuideFragment? = null
        fun getInstance(): PelsGuideFragment =
            instance ?: synchronized(this) {
                instance ?: PelsGuideFragment().also {
                    instance = it
                }
            }

    }

    private lateinit var binding: FragmentGuideBinding

    private var webNav: PelsWebViewNavigationController? = null
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_guide, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        PelsAppLog.d(PelsLogTags.WEB_VIEW, "PelsGuideFragment.onViewCreated")

        val frame = PelsWebViewFrame.fromRoot(view)

        setupNavigation(frame)
        setupJsDialogs(frame)
        setupCommonFrame(frame)
        setupWebViewLogging(frame)
        setupJsBridge(frame)
        setupInitialLoad(frame)
        observeNetworkState(frame)

        PelsMainFragmentRegistry.Event.eventRequestDownloandDocument.observe(viewLifecycleOwner) { message ->

        }
    }

    private fun guideHomeUrl(): String {
        val base = PelsWebViewConfig.BASE_URL
        val normalizedBase = if (base.endsWith("/")) base.dropLast(1) else base
        return "$normalizedBase/Exam_Input.do"
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "Guide onHiddenChanged -> reload url=${guideHomeUrl()}"
            )
            view?.findViewById<PelsWebView>(R.id.webView)?.loadUrl(guideHomeUrl())
        }
    }

    override fun releaseStaticRefOnDestroy() {
        if (instance === this) instance = null
    }

    override fun releaseStaticRefOnDetach(isRemoving: Boolean) {
        if (isRemoving) instance = null
    }

    override fun onDetach() {
        super.onDetach()
        PelsFragmentCleanup.onDetach(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        // 화면 종료 시 공용 프레임 바인딩 해제 (선택, 명시적으로 끊어 leak 가능성 최소화)
        view?.findViewById<PelsWebView>(R.id.webView)?.apply {
            setJsDialogHandler(null)
            unbindCommonFrame()
        }
        webNav?.unbind()
        webNav = null
        PelsFragmentCleanup.onDestroy(this)
    }

    private fun setupNavigation(frame: PelsWebViewFrame) {
        webNav = PelsWebViewNavigationController(
            homeUrlProvider = { guideHomeUrl() },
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

    private fun setupJsDialogs(frame: PelsWebViewFrame) {
        // JS 기본 다이얼로그(alert/confirm/prompt) 처리: 공용 핸들러 적용
        frame.webView.setJsDialogHandler(PelsWebViewAppAlertJsDialogHandler(requireContext()))
    }

    private fun setupCommonFrame(frame: PelsWebViewFrame) {
        // 공용 WebView 프레임: 로딩/에러/재시도/Back enable 처리를 WebView 내부 공용 기능으로 위임
        frame.webView.bindCommonFrame(
            progressBar = frame.progressBar,
            errorView = frame.errorView,
            tvErrorMessage = frame.tvError,
            tvErrorReason = frame.tvErrorReason,
            btnRetry = frame.btnRetry,
            retryUrlProvider = { guideHomeUrl() },
            onCanGoBackChanged = { canGoBack -> webNav?.onCanGoBackChanged(canGoBack) }
        )
    }

    private fun setupWebViewLogging(frame: PelsWebViewFrame) {
        // 화면별로 추가로 필요한 로깅/동작만 Listener로 구현
        frame.webView.setListener(object : PelsWebViewListener {
            override fun onPageStarted(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "Guide onPageStarted url=$url")
            }

            override fun onPageFinished(url: String) {
                PelsAppLog.d(PelsLogTags.WEB_VIEW, "Guide onPageFinished url=$url")
                webNav?.onPageFinished(url)
            }

            override fun onReceivedError(description: String?, failingUrl: String?) {
                PelsAppLog.e(
                    PelsLogTags.WEB_VIEW,
                    "Guide onReceivedError desc=$description url=$failingUrl"
                )
            }

            override fun onReceivedHttpError(statusCode: Int, description: String?, url: String?) {
                PelsAppLog.e(
                    PelsLogTags.WEB_VIEW,
                    "Guide onReceivedHttpError code=$statusCode desc=$description url=$url"
                )
            }
        })
    }

    private fun setupJsBridge(frame: PelsWebViewFrame) {
        frame.webView.setJavascriptBridgeListener(
            PelsWebViewBridgeHandler(
                object : PelsWebViewBridgeHandler.Listener {
                    override fun onShowNativeAlert(message: String?, rawPayload: String?) {
                        // 현재 Guide 화면에서는 별도 Alert 연동 없음. 로깅만 수행.
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "GuideBridge.onShowNativeAlert message=$message payload=${
                                rawPayload?.take(
                                    200
                                )
                            }"
                        )
                    }

                    override fun onShowNativeInput(
                        field: String?,
                        value: String?,
                        rawPayload: String?
                    ) {
                        // 향후 필요 시 Guide 화면에서 입력 요청을 처리할 수 있도록 hook만 남겨둔다.
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "GuideBridge.onShowNativeInput field=$field valuePreview=${
                                value?.take(
                                    50
                                )
                            }"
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
                            "GuideBridge.onCallNativeApi endpoint=$endpoint method=$method params=$params"
                        )
                    }

                    override fun onUnknown(method: String, rawPayload: String?) {
                        PelsAppLog.d(
                            PelsLogTags.WEB_VIEW,
                            "GuideBridge.onUnknown method=$method payload=${rawPayload?.take(200)}"
                        )
                    }
                }
            )
        )
    }

    private fun setupInitialLoad(frame: PelsWebViewFrame) {
        // 초기 진입 시점에서 이미 네트워크가 차단(BLOCKED/UNKNOWN)된 상태라면
        // 바로 네트워크 안내 레이아웃을 노출하고 WebView 로드를 시도하지 않는다.
        val initialNetworkState = PelsNetworkMonitor.state.value
        if (initialNetworkState == PelsNetworkState.BLOCKED ||
            initialNetworkState == PelsNetworkState.UNKNOWN
        ) {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "Guide initial state = $initialNetworkState -> show network blocked layout instead of loadUrl"
            )
            frame.progressBar.visibility = View.GONE
            frame.webView.visibility = View.GONE
            frame.tvError.text = getString(R.string.webview_refresh_need_network)
            frame.errorView.visibility = View.VISIBLE
            frame.btnRetry.isEnabled = false
        } else {
            PelsAppLog.d(
                PelsLogTags.WEB_VIEW,
                "Guide initial loadUrl url=${guideHomeUrl()} (network state=$initialNetworkState)"
            )
            frame.webView.loadUrl(guideHomeUrl())
        }
    }

    private fun observeNetworkState(frame: PelsWebViewFrame) {
        // 네트워크 상태에 따라 WebView / 네트워크 안내 레이아웃 / 다시시도 버튼 활성 상태를 제어
        PelsNetworkMonitor.state.observe(viewLifecycleOwner) { state ->
            if (state == PelsNetworkState.BLOCKED) {
                frame.progressBar.visibility = View.GONE
                frame.webView.visibility = View.GONE
                frame.tvError.text = getString(R.string.webview_refresh_need_network)
                frame.errorView.visibility = View.VISIBLE
                // 네트워크가 끊긴 상태에서는 다시시도 버튼 비활성화
                frame.btnRetry.isEnabled = false
            } else {
                // 네트워크가 복구되면 다시시도 버튼을 활성화하여 사용자가 수동으로 새로고침 가능
                frame.btnRetry.isEnabled = true
            }
        }
    }
}
