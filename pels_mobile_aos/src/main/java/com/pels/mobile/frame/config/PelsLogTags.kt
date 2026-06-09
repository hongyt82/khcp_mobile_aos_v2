package com.pels.mobile.frame.config

/**
 * com.pels.mobile 프로젝트에서 사용하는 Log 태그를 한 곳에서 관리.
 * AppLog.d(LogTags.XXX, "message") 형태로 사용한다. (디버그 빌드에서만 출력)
 */
object PelsLogTags {
    /** Application 생명주기 등 앱 전역 */
    const val APP = "PelsActAppx"

    /** HTTP/API 로깅 (OkHttp 인터셉터 등) */
    const val HTTP = "HTTP"

    /** DummyRepository (더미 API 검색·문서 등) */
    const val DUMMY_REPOSITORY = "DummyRepository"

    /** 운영절차서 검색 다이얼로그 */
    const val OPERATING_SEARCH_DIALOG = "OperatingSearchDialog"

    /** NetworkMonitor (registerDefaultNetworkCallback 등) */
    const val NETWORK_MONITOR = "NetworkMonitor"

    /** 로그인 플로우 (LoginActivity/ViewModel 등) */
    const val LOGIN = "PelsLogin"

    /** Intro/포털 SSO 초기화 */
    const val SSO = "PelsSSO"

    /** PelsBoundaryFitTextView (경계 맞춤 글자 크기 계산 등) */
    const val BOUNDARY_FIT_TEXT_VIEW = "BoundaryFitTextView"

    /** 공용 WebView 프레임 및 Web 기반 화면 */
    const val WEB_VIEW = "PelsWebView"

    /** Fragment/DialogFragment GC·메모리 해제 (정적 참조 해제, 생명주기 해제 실행 확인용) */
    const val GC_CLEANUP = "PelsFragmentGC"

    /** 업로드 이미지 경로 해석/로딩 */
    const val UPLOADED_IMAGE_LOADER = "UploadedImageLoader"

    /** PDF/파일 네트워크 다운로드 (Content-Length·진행률 디버그) */
    const val DOC_DOWNLOAD = "DOC_DOWNLOAD"

}
