package com.pels.mobile.frame.config

import com.pels.mobile.BuildConfig

/**
 * 전역 설정 필요한 사항 모두 이곳에
 */
object PelsGlobalConfig {
    /** 로컬 ip 테스트용 */
    val isLocalTest = false
    var isProductionMode = false//!isDebugBuild()

    /** Debug 빌드 시 사용할 API Base URL (끝에 / 포함 권장) */
    private var PELS_API_URL_DEBUG: String = if(isLocalTest) "http://218.157.239.4:19090/pels/" else "http://10.53.0.21:7200/pels/"

    /** Release 빌드 시 사용할 API Base URL (끝에 / 포함 권장) */
    private var PELS_API_URL_RELEASE: String = if(isLocalTest) "http://218.157.239.4:19090/pels/" else "http://10.53.0.21:8200/pels/"

    /**
     * 현재 빌드 모드(debug/release)에 따라 적용되는 API Base URL.
     * Debug 빌드 → [PELS_API_URL_DEBUG], Release 빌드 → [PELS_API_URL_RELEASE]
     */
    fun getPelsAipUrl(): String {
        return if (!isProductionMode) PELS_API_URL_DEBUG else PELS_API_URL_RELEASE
    }

    /**
     * 타임스탬프용 url 주소  //"http://192.168.0.234:8484/"
     */
    private val PELS_TIME_STAMP_API_URL_DEBUG: String = if(isLocalTest) "http://192.168.0.7:8484/pels/" else "http://10.53.0.21:7200/pels/"
    private val PELS_TIME_STAMP_API_URL_RELEASE: String = if(isLocalTest) "http://192.168.0.7:8484/pels/" else "http://10.53.0.21:8200/pels/"

    fun getTimeStampApiUrl(): String {
        return if (!isProductionMode) PELS_TIME_STAMP_API_URL_DEBUG else PELS_TIME_STAMP_API_URL_RELEASE
    }


    /**
     * 웹뷰용 기본 url 주소
     */
    private var BASE_WEBVIEW_URL_DEBUG: String = if(isLocalTest) "http://218.157.239.4:19090/pels/" else "http://10.53.0.21:7200/pels/"
    private var BASE_WEBVIEW_URL_RELEASE: String = if(isLocalTest) "http://218.157.239.4:19090/pels/" else "http://10.53.0.21:8200/pels/"

    fun getBaseWebViewUrl(): String {
        return if(!isProductionMode) BASE_WEBVIEW_URL_DEBUG else BASE_WEBVIEW_URL_RELEASE
    }


    /** 현재 모드용 URL 설정 (API 레이어에서 baseUrl set 시 내부 사용) */
    internal fun setPelsApiUrlForCurrentMode(value: String) {
        if (isProductionMode) PELS_API_URL_DEBUG = value else PELS_API_URL_RELEASE = value
    }

    /** 현재 빌드가 Debug 모드인지 여부 (외부에서 빌드 모드 분기 시 사용) */
    fun isDebugBuild(): Boolean = BuildConfig.DEBUG

    /** 디버그 빌드에서 테스트 화면 진입용 비밀번호 (로그인 화면 하단 로고 롱프레스 후 입력) */
    const val TEST_ENTRY_PASSWORD: String = "daon123!"

    /** prod에서도 진입 가능한 Urgent BugReport 비밀번호 */
    const val URGENT_ENTRY_PASSWORD: String = "urgent2928!"
}

