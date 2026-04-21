package com.pels.mobile.frame.bugreport

import android.app.Application
import android.content.Context
import com.pels.mobile.frame.config.PelsGlobalConfig
import com.pels.mobile.frame.utils.PelsDebugUtils

/**
 * [PSApiService] (타임스탬프·스트로크 동기화 Retrofit) 호출 실패를 **전담**하여 BugReport 로컬 저장소에 남기는 진입점.
 *
 * **동작**
 * - [PelsBugReportFeature]가 OFF이면 모든 API가 no-op — 동기화·재시도 로직에는 영향 없음.
 * - ON이면 HTTP 비성공 응답 또는 예외 내용을 텍스트 리포트로 저장한다.
 *
 * **저장 위치·구분**
 * - [PelsBugReportStore]의 `etc` 타입 디렉터리, 파일명 prefix는 [REPORT_PREFIX] (`etc_psapi_*`).
 * - 다운로드 트레이스(`etc_download_*`), 크래시(`crash_*`), ANR(`anr_*`) 등과 파일명·본문 `type=` 헤더로 구분한다.
 */
object PelsPSApiBugReporter {

    /**
     * [PelsBugReportStore.writeTextReport]에 넘기는 파일명 prefix.
     * `etc`로 매핑되어 `filesDir/bugReport/etc/날짜/` 하위에 `etc_psapi_타임스탬프.txt` 형태로 쌓인다.
     */
    private const val REPORT_PREFIX = "etc_psapi"

    /**
     * HTTP 에러 응답 본문([errorBody])을 파일에 쓸 때 최대 문자 수.
     * 서버 HTML/긴 JSON으로 리포트 파일이 비대해지는 것을 막기 위한 상한이다.
     */
    private const val MAX_ERROR_BODY_CHARS = 8192

    /**
     * PS API 호출 구분용 **operation 문자열** 상수 모음.
     *
     * 값은 [com.pels.mobile.api.PSApiService]의 Retrofit 메서드 이름과 동일하게 두어,
     * Logcat·저장 txt·코드 검색 시 API 엔드포인트와 1:1로 대응하기 쉽다.
     * ([StrokeSendQueueManager] 등에서 [reportHttpFailure] / [reportException]의 `operation` 인자로 사용)
     */
    object PsApiOperation {
        /** `POST /pels/api/strokes/insert` — 단건 스트로크 업로드(multipart). */
        const val UPLOAD_STROKE = "uploadStroke"

        /** `POST /pels/api/strokes/delete` — 단건 스트로크 삭제(JSON body). */
        const val DELETE_STROKE = "deleteStroke"

        /** `POST /pels/api/strokes/bulk` — 스트로크 벌크 업로드/삭제 혼합(multipart). */
        const val UPDATE_STROKE_LIST = "updateStrokeList"

        /** `POST /pels/api/pages/insert` — 단건 페이지 추가. */
        const val UPDATE_PAGE = "updatePage"

        /** `POST /pels/api/pages/delete` — 단건 페이지 삭제. */
        const val DELETE_PAGE = "deletePage"

        /** `POST /pels/api/pages/bulk` — 페이지 이벤트 벌크(JSON 배열). */
        const val UPDATE_PAGE_LIST = "updatePageList"

        /** `POST /pels/api/images/insert` — 단건 이미지 추가·이동·URL 변경 등(JSON). */
        const val UPDATE_PICTURE = "updatePicture"

        /** `POST /pels/api/images/delete` — 단건 이미지 삭제. */
        const val DELETE_PICTURE = "deletePicture"

        /** `POST /pels/api/images/bulk` — 이미지 이벤트 벌크(JSON 배열). */
        const val UPDATE_PICTURE_LIST = "updatePictureList"

        /**
         * [PSApiService] 직접 호출이 아니라 [com.pels.mobile.manager.StrokeSendQueueManager.processQueue] 처리 중
         * 발생한 예외를 구분할 때 사용한다(단일 항목 전송·배치 전송 등은 `extra`로 구체화).
         */
        const val PROCESS_QUEUE = "processQueue"
    }

    /**
     * Retrofit [retrofit2.Response]가 비성공(4xx/5xx 등)일 때 호출한다.
     *
     * 저장 본문에는 `type=PS_API_HTTP`, HTTP 코드, 선택적 `extra`, 잘린 `errorBody`가 포함된다.
     *
     * @param context [Application] 컨텍스트가 오면 BugReport 활성 여부 판단에 사용된다.
     * @param operation 어떤 API에서 실패했는지 — 보통 [PsApiOperation] 상수 값.
     * @param httpCode [retrofit2.Response.code].
     * @param errorBody [retrofit2.Response.errorBody]에서 읽은 문자열(이미 소비된 뒤 넘겨도 됨). null/빈 값 허용.
     * @param extra 큐 id, publishId 등 호출 맥락을 한 줄로 붙일 때 사용(선택).
     */
    fun reportHttpFailure(
        context: Context,
        operation: String,
        httpCode: Int,
        errorBody: String?,
        extra: String? = null,
    ) {
        if (!isBugReportEnabled(context)) return
        val body = buildString {
            appendLine("type=PS_API_HTTP")
            appendLine("operation=${operation.trim()}")
            appendLine("httpCode=$httpCode")
            appendLine("baseUrl=${PelsGlobalConfig.PELS_TIME_STAMP_API_URL}")
            appendLine("debuggable=${PelsDebugUtils.isDebuggable(context.applicationContext)}")
            if (!extra.isNullOrBlank()) {
                appendLine("extra=${extra.trim()}")
            }
            appendLine()
            appendLine("errorBody=")
            append(trimBody(errorBody).orEmpty())
            if (!endsWith("\n")) appendLine()
        }
        flush(context, title = "psApi.http.$operation", body = body)
    }

    /**
     * `Call.execute()` 또는 직렬화·multipart 조립 등 API 호출 **도중** 던져진 예외를 기록한다.
     *
     * 저장 본문에는 `type=PS_API_EXCEPTION`, 예외 클래스명·메시지·스택트레이스가 포함된다.
     *
     * @param context [reportHttpFailure]와 동일.
     * @param operation 실패한 작업 구분 — 보통 [PsApiOperation] 상수 값.
     * @param throwable 네트워크/파싱/IO 등 발생한 예외.
     * @param extra 동일.
     */
    fun reportException(
        context: Context,
        operation: String,
        throwable: Throwable,
        extra: String? = null,
    ) {
        if (!isBugReportEnabled(context)) return
        val body = buildString {
            appendLine("type=PS_API_EXCEPTION")
            appendLine("operation=${operation.trim()}")
            appendLine("baseUrl=${PelsGlobalConfig.PELS_TIME_STAMP_API_URL}")
            appendLine("debuggable=${PelsDebugUtils.isDebuggable(context.applicationContext)}")
            if (!extra.isNullOrBlank()) {
                appendLine("extra=${extra.trim()}")
            }
            appendLine()
            appendLine("exception=${throwable::class.java.name}")
            appendLine("message=${throwable.message.orEmpty()}")
            appendLine()
            append(throwable.stackTraceToString())
            if (!endsWith("\n")) appendLine()
        }
        flush(context, title = "psApi.exception.$operation", body = body)
    }

    /** 사용자 설정상 BugReport 기능이 켜져 있고 [Application] 컨텍스트를 얻을 수 있을 때만 true. */
    private fun isBugReportEnabled(context: Context): Boolean {
        val app = context.applicationContext as? Application ?: return false
        return PelsBugReportFeature.isEnabled(app)
    }

    /**
     * [MAX_ERROR_BODY_CHARS]를 넘는 응답 본문은 앞부분만 남기고 잘린다는 표시를 덧붙인다.
     * @return null/blank 입력은 그대로 null 반환.
     */
    private fun trimBody(raw: String?): String? {
        if (raw.isNullOrBlank()) return raw
        if (raw.length <= MAX_ERROR_BODY_CHARS) return raw
        return raw.take(MAX_ERROR_BODY_CHARS) + "\n... (truncated, totalChars=${raw.length})"
    }

    /**
     * 실제 파일 쓰기. 저장 중 예외는 삼켜서(2차 실패로 호출부 흐름을 바꾸지 않음) 동기화 큐는 계속 진행 가능하게 한다.
     */
    private fun flush(context: Context, title: String, body: String) {
        runCatching {
            PelsBugReportStore.writeTextReport(
                context = context.applicationContext,
                prefix = REPORT_PREFIX,
                title = title,
                body = body,
            )
        }
    }
}
