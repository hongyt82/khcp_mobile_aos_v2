package com.pels.mobile.views.webview

import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags

/**
 * WebView JSBridge 이벤트 로깅 유틸.
 *
 * - FragmentRegistry 등 상위 레이어에서 로그 문자열을 길게 만들지 않도록 공용화한다.
 * - rawPayload 등은 너무 길어질 수 있으므로 일부만 프리뷰로 출력한다.
 */
object PelsWebViewBridgeLogs {

    private const val RAW_PREVIEW_MAX = 200
    private const val VALUE_PREVIEW_MAX = 50

    fun logCallNativeApi(
        screenTag: String,
        endpoint: String?,
        method: String?,
        params: Map<String, String>?,
        rawPayload: String?
    ) {
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "$screenTag onBridgeCallNativeApi endpoint=$endpoint method=$method params=$params raw=${
                rawPayload.preview(
                    RAW_PREVIEW_MAX
                )
            }"
        )
    }

    fun logShowNativeAlert(
        screenTag: String,
        method: String,
        message: String?,
        rawPayload: String?
    ) {
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "$screenTag onBridgeShowNativeAlert method=$method message=$message raw=${
                rawPayload.preview(
                    RAW_PREVIEW_MAX
                )
            }"
        )
    }

    fun logShowNativeInput(
        screenTag: String,
        method: String,
        field: String?,
        value: String?,
        rawPayload: String?
    ) {
        PelsAppLog.d(
            PelsLogTags.WEB_VIEW,
            "$screenTag onBridgeShowNativeInput method=$method field=$field valuePreview=${
                value.preview(
                    VALUE_PREVIEW_MAX
                )
            } raw=${rawPayload.preview(RAW_PREVIEW_MAX)}"
        )
    }

    private fun String?.preview(max: Int): String? = this?.take(max)
}

