package com.pels.mobile.manager

import android.util.Log
import androidx.fragment.app.Fragment
import androidx.lifecycle.MutableLiveData
import com.pels.mobile.fragments.detail.PelsOperatingDocDetailFragment
import com.pels.mobile.fragments.menu.PelsDocumentFragment
import com.pels.mobile.fragments.menu.PelsPdfListFragment
import com.pels.mobile.fragments.menu.PelsMyDocListFragment
import com.pels.mobile.fragments.menu.PelsWorkInfoFragment
import com.pels.mobile.frame.model.PelsMenuType
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.views.webview.CommonFragmentWebViewContainer
import com.pels.mobile.views.webview.PelsWebViewBridgeDefaultHandlers
import com.pels.mobile.views.webview.PelsWebViewBridgeLogs
import com.pels.mobile.views.webview.PelsWebViewConfig

/**
 * MainActivity 및 하위 Fragment 에서 사용하는 모든 태그·인자 키·BackStack 이름을
 * 한 곳에서 관리하는 전용 클래스.
 *
 * 새 Fragment/메뉴/다이얼로그를 추가할 때 이 클래스에만 태그·인자·매핑을 추가하면 된다.
 */
object PelsMainFragmentRegistry {

    private fun currentUserId(): String =
        PelsLoginSessionStore.getLoginResponse()?.userId?.takeIf { it.isNotBlank() }.orEmpty()

    var currentWebViewContainer: CommonFragmentWebViewContainer? = null

    /** Fragment·Dialog 캐시·표시·findFragmentByTag 식별용 태그 (유형별 관리) */
    object Tags {
        /** 메뉴 유형: 사이드바·메인 영역 메뉴 Fragment 태그 */
        object Menu {
            /** 현재 작업 정보 (WorkInfoFragment) */
            const val WORK_INFO = "WORK_INFO"

            /**
             * 사이드바 메뉴별 단일 인스턴스 Fragment 태그.
             * [MenuType.name] 과 동일 (예: DOC_OPERATING, MY_PENDING).
             */
            fun forMenu(menuType: PelsMenuType): String = menuType.name
        }

        /** 상세메뉴 유형: 리스트 → 상세 화면 Fragment 태그 */
        object Detail {
            /** 운영절차서 상세·첨부 PDF 목록 (OperatingDocDetailFragment) */
            const val OPERATING_DOC_DETAIL = "OPERATING_DOC_DETAIL"
        }

        /** 다이얼로그 유형: DialogFragment 태그 */
        object Dialog {
            /** 운영절차서 검색 다이얼로그 (OperatingSearchDialogFragment) */
            const val OPERATING_SEARCH = "OperatingSearchDialog"
        }
    }

    /** Fragment arguments Bundle 키 */
    object Args {
        /** 운영절차서 상세: [OperatingDocItem] (OperatingDocDetailFragment) */
        const val ARG_DOC = "doc"

        /** 메뉴 타입 (DocumentFragment) */
        const val ARG_TYPE = "type"

        /** 내 문서 목록 모드 (PdfListFragment: PENDING / PROGRESS / COMPLETE) */
        const val ARG_LIST_MODE = "tag"
    }

    /** PdfListFragment 목록 모드 값 (내 문서: 대기/진행/완료) */
    object PdfListMode {
        const val PENDING = "PENDING"
        const val PROGRESS = "PROGRESS"
        const val COMPLETE = "COMPLETE"
    }

    /** addToBackStack(name) 에 넣는 BackStack 이름 */
    object BackStack {
        /** 운영절차서 리스트 → 상세 화면 진입 시 */
        const val OPERATING_DETAIL = "operating_detail"
    }

    object Event {
        val eventRequestDownloandDocument = MutableLiveData<String>()
    }

    /**
     * 메뉴 타입에 해당하는 전용 Fragment 인스턴스를 생성한다.
     * 새 메뉴/Fragment 추가 시 여기 when 분기만 추가하면 된다.
     */
    @JvmStatic
    fun createFragmentForMenu(menuType: PelsMenuType): Fragment = when (menuType) {
        PelsMenuType.SAP_SEARCH ->
            CommonFragmentWebViewContainer().apply {
                currentWebViewContainer = this
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                loadSubPath(
                    "Exam_Input_M.do",
                    mapOf("USER_ID" to currentUserId())
                )
                onBridgeCallNativeApi = { endpoint, method, params, raw ->
                    // 여기서 Retrofit/OkHttp 를 사용해 실제 서버 API 호출 수행
                    // endpoint/method/params/rawPayload 를 조합해 Native 측 API 로직 구현
                    PelsWebViewBridgeLogs.logCallNativeApi(
                        screenTag = "SAP_SEARCH",
                        endpoint = endpoint,
                        method = method,
                        params = params,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleCallNativeApi(
                        fragment = this,
                        endpoint = endpoint,
                        method = method,
                        params = params,
                        rawPayload = raw
                    )
                }
                onBridgeShowNativeAlert = { method, message, raw ->

                    Log.d("PelsWebview", "${message}")
                    Event.eventRequestDownloandDocument.postValue(message)
                    //message 로 전달받은 정보를 바탕으로 문서파일을 다운받는다...

//                    PelsWebViewBridgeLogs.logShowNativeAlert(
//                        screenTag = "DOC_OPERATING",
//                        method = method,
//                        message = message,
//                        rawPayload = raw
//                    )
                    // 웹쪽으로 Ack 검증 웹 => 안드로이드 (필수)
                    PelsWebViewBridgeDefaultHandlers.handleShowNativeAlert(
                        fragment = this,
                        method = method,
                        message = message,
                        rawPayload = raw,
                        false
                    )
                }
                onBridgeShowNativeInput = { method, field, value, raw ->
                    PelsWebViewBridgeLogs.logShowNativeInput(
                        screenTag = "SAP_SEARCH",
                        method = method,
                        field = field,
                        value = value,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleShowNativeInput(
                        fragment = this,
                        method = method,
                        field = field,
                        value = value,
                        rawPayload = raw
                    )
                }
            }
        // 운영절차서 / 지침서 / 협력사절차서 / 도면 메뉴는 모두 CommonFragmentWebViewContainer 기반 WebView 화면 사용
        // 현재의 사항은 수행기록 단말기 API 7 번을 참조한다.
        // USER_ID 쪽은 최초 로그인시 응답값으로 받은 사원번호를 저장하여 놓고 저장된 값을 가져와서 넣어서 사용한다.
        // 운영절차서
        PelsMenuType.DOC_OPERATING ->
            CommonFragmentWebViewContainer().apply {
                currentWebViewContainer = this
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                loadSubPath(
                    "Exam_Input_M.do",
                    mapOf("USER_ID" to currentUserId(), "CFY" to "O")
                )
                onBridgeCallNativeApi = { endpoint, method, params, raw ->
                    // 여기서 Retrofit/OkHttp 를 사용해 실제 서버 API 호출 수행
                    // endpoint/method/params/rawPayload 를 조합해 Native 측 API 로직 구현
                    PelsWebViewBridgeLogs.logCallNativeApi(
                        screenTag = "DOC_OPERATING",
                        endpoint = endpoint,
                        method = method,
                        params = params,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleCallNativeApi(
                        fragment = this,
                        endpoint = endpoint,
                        method = method,
                        params = params,
                        rawPayload = raw
                    )
                }
                onBridgeShowNativeAlert = { method, message, raw ->
                    Log.d("PelsWebview", "${message}")
                    Event.eventRequestDownloandDocument.postValue(message)
                    //message 로 전달받은 정보를 바탕으로 문서파일을 다운받는다...

//                    PelsWebViewBridgeLogs.logShowNativeAlert(
//                        screenTag = "DOC_OPERATING",
//                        method = method,
//                        message = message,
//                        rawPayload = raw
//                    )
                    // 웹쪽으로 Ack 검증 웹 <= 안드로이드 (request id) 필수
                    PelsWebViewBridgeDefaultHandlers.handleShowNativeAlert(
                        fragment = this,
                        method = method,
                        message = message,
                        rawPayload = raw,
                        false
                    )
                }
                onBridgeShowNativeInput = { method, field, value, raw ->
                    PelsWebViewBridgeLogs.logShowNativeInput(
                        screenTag = "DOC_OPERATING",
                        method = method,
                        field = field,
                        value = value,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleShowNativeInput(
                        fragment = this,
                        method = method,
                        field = field,
                        value = value,
                        rawPayload = raw
                    )
                }
            }
        // 지침서
        PelsMenuType.DOC_GUIDE ->
            CommonFragmentWebViewContainer().apply {
                currentWebViewContainer = this
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                loadSubPath(
                    "Exam_Input_M.do",
                    mapOf("USER_ID" to currentUserId(), "CFY" to "G")
                )
                onBridgeCallNativeApi = { endpoint, method, params, raw ->
                    // 여기서 Retrofit/OkHttp 를 사용해 실제 서버 API 호출 수행
                    // endpoint/method/params/rawPayload 를 조합해 Native 측 API 로직 구현
                    PelsWebViewBridgeLogs.logCallNativeApi(
                        screenTag = "DOC_GUIDE",
                        endpoint = endpoint,
                        method = method,
                        params = params,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleCallNativeApi(
                        fragment = this,
                        endpoint = endpoint,
                        method = method,
                        params = params,
                        rawPayload = raw
                    )
                }
                onBridgeShowNativeAlert = { method, message, raw ->
                    PelsWebViewBridgeLogs.logShowNativeAlert(
                        screenTag = "DOC_GUIDE",
                        method = method,
                        message = message,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleShowNativeAlert(
                        fragment = this,
                        method = method,
                        message = message,
                        rawPayload = raw,
                        false
                    )
                }
                onBridgeShowNativeInput = { method, field, value, raw ->
                    PelsWebViewBridgeLogs.logShowNativeInput(
                        screenTag = "DOC_GUIDE",
                        method = method,
                        field = field,
                        value = value,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleShowNativeInput(
                        fragment = this,
                        method = method,
                        field = field,
                        value = value,
                        rawPayload = raw
                    )
                }
            }
        // 협력사절차서
        PelsMenuType.DOC_PARTNER ->
            CommonFragmentWebViewContainer().apply {
                currentWebViewContainer = this
                baseUrlProvider = { PelsWebViewConfig.BASE_URL }
                loadSubPath(
                    "Exam_Input_M.do",
                    mapOf("USER_ID" to currentUserId(), "CFY" to "C")
                )
                onBridgeCallNativeApi = { endpoint, method, params, raw ->
                    // 여기서 Retrofit/OkHttp 를 사용해 실제 서버 API 호출 수행
                    // endpoint/method/params/rawPayload 를 조합해 Native 측 API 로직 구현
                    PelsWebViewBridgeLogs.logCallNativeApi(
                        screenTag = "DOC_PARTNER",
                        endpoint = endpoint,
                        method = method,
                        params = params,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleCallNativeApi(
                        fragment = this,
                        endpoint = endpoint,
                        method = method,
                        params = params,
                        rawPayload = raw
                    )
                }
                onBridgeShowNativeAlert = { method, message, raw ->
                    PelsWebViewBridgeLogs.logShowNativeAlert(
                        screenTag = "DOC_PARTNER",
                        method = method,
                        message = message,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleShowNativeAlert(
                        fragment = this,
                        method = method,
                        message = message,
                        rawPayload = raw,
                        false
                    )
                }
                onBridgeShowNativeInput = { method, field, value, raw ->
                    PelsWebViewBridgeLogs.logShowNativeInput(
                        screenTag = "DOC_PARTNER",
                        method = method,
                        field = field,
                        value = value,
                        rawPayload = raw
                    )
                    PelsWebViewBridgeDefaultHandlers.handleShowNativeInput(
                        fragment = this,
                        method = method,
                        field = field,
                        value = value,
                        rawPayload = raw
                    )
                }
            }

        PelsMenuType.DOC_ETC_FILE_LIST -> CommonFragmentWebViewContainer().apply {
            currentWebViewContainer = this
            baseUrlProvider = { PelsWebViewConfig.BASE_URL }
            loadSubPath(
                "Exam_EtcFileList_M.do",
                mapOf("USER_ID" to currentUserId())
            )
            onBridgeCallNativeApi = { endpoint, method, params, raw ->
                // 여기서 Retrofit/OkHttp 를 사용해 실제 서버 API 호출 수행
                // endpoint/method/params/rawPayload 를 조합해 Native 측 API 로직 구현
                PelsWebViewBridgeLogs.logCallNativeApi(
                    screenTag = "DOC_ETC_FILE_LIST",
                    endpoint = endpoint,
                    method = method,
                    params = params,
                    rawPayload = raw
                )
                PelsWebViewBridgeDefaultHandlers.handleCallNativeApi(
                    fragment = this,
                    endpoint = endpoint,
                    method = method,
                    params = params,
                    rawPayload = raw
                )
            }
            onBridgeShowNativeAlert = { method, message, raw ->
                Log.d("PelsWebview", "${message}")
                Event.eventRequestDownloandDocument.postValue(message)
//                PelsWebViewBridgeLogs.logShowNativeAlert(
//                    screenTag = "DOC_ETC_FILE_LIST",
//                    method = method,
//                    message = message,
//                    rawPayload = raw
//                )
                // 필수 Ack 전송 웹쪽으로 필수 선언 웹쪽으로 Ack 검증 웹 <= 안드로이드 (request id)
                PelsWebViewBridgeDefaultHandlers.handleShowNativeAlert(
                    fragment = this,
                    method = method,
                    message = message,
                    rawPayload = raw,
                    false
                )
            }
            onBridgeShowNativeInput = { method, field, value, raw ->
                PelsWebViewBridgeLogs.logShowNativeInput(
                    screenTag = "DOC_ETC_FILE_LIST",
                    method = method,
                    field = field,
                    value = value,
                    rawPayload = raw
                )
                PelsWebViewBridgeDefaultHandlers.handleShowNativeInput(
                    fragment = this,
                    method = method,
                    field = field,
                    value = value,
                    rawPayload = raw
                )
            }
        }
        // 도면
        PelsMenuType.DOC_DRAWING -> CommonFragmentWebViewContainer().apply {
            currentWebViewContainer = this
            baseUrlProvider = { PelsWebViewConfig.BASE_URL }
            loadSubPath(
                "Exam_Input_M.do",
                mapOf("USER_ID" to currentUserId(), "CFY" to "F")
            )
            onBridgeCallNativeApi = { endpoint, method, params, raw ->
                // 여기서 Retrofit/OkHttp 를 사용해 실제 서버 API 호출 수행
                // endpoint/method/params/rawPayload 를 조합해 Native 측 API 로직 구현
                PelsWebViewBridgeLogs.logCallNativeApi(
                    screenTag = "DOC_DRAWING",
                    endpoint = endpoint,
                    method = method,
                    params = params,
                    rawPayload = raw
                )
                PelsWebViewBridgeDefaultHandlers.handleCallNativeApi(
                    fragment = this,
                    endpoint = endpoint,
                    method = method,
                    params = params,
                    rawPayload = raw
                )
            }
            onBridgeShowNativeAlert = { method, message, raw ->
                PelsWebViewBridgeLogs.logShowNativeAlert(
                    screenTag = "DOC_DRAWING",
                    method = method,
                    message = message,
                    rawPayload = raw
                )
                PelsWebViewBridgeDefaultHandlers.handleShowNativeAlert(
                    fragment = this,
                    method = method,
                    message = message,
                    rawPayload = raw,
                    false
                )
            }
            onBridgeShowNativeInput = { method, field, value, raw ->
                PelsWebViewBridgeLogs.logShowNativeInput(
                    screenTag = "DOC_DRAWING",
                    method = method,
                    field = field,
                    value = value,
                    rawPayload = raw
                )
                PelsWebViewBridgeDefaultHandlers.handleShowNativeInput(
                    fragment = this,
                    method = method,
                    field = field,
                    value = value,
                    rawPayload = raw
                )
            }
        }

        PelsMenuType.DOC_MYDOCS -> PelsMyDocListFragment.getInstance()

        PelsMenuType.MY_PENDING -> PelsPdfListFragment.getInstance(PdfListMode.PENDING)
        PelsMenuType.MY_IN_PROGRESS -> PelsPdfListFragment.getInstance(PdfListMode.PROGRESS)
        PelsMenuType.MY_COMPLETED -> PelsPdfListFragment.getInstance(PdfListMode.COMPLETE)
        else -> PelsDocumentFragment.getInstance(menuType)
    }

    /** WorkInfoFragment 단일 인스턴스 생성 (캐시용 팩토리) */
    @JvmStatic
    fun createWorkInfoFragment(): Fragment = PelsWorkInfoFragment.getInstance()

    /** OperatingDocDetailFragment 단일 인스턴스 생성 (상세 진입 시 사용) */
    @JvmStatic
    fun createOperatingDocDetailFragment(): Fragment = PelsOperatingDocDetailFragment.getInstance()

}
