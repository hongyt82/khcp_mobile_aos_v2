package com.pels.mobile.api.syncapi.websocket

import org.json.JSONObject

/**
 * Room 동기화 시 PDF 뷰에 적용할 대상(페이지 이동·폼 값 설정)을 추상화.
 * pdf_frame 의존 없이 websocket 패키지에서 사용하기 위한 인터페이스.
 */
interface DOBroadcastSyncTarget {
    fun syncJumpToPage(pageNum1Based: Int)
    /**
     * @param ctrlType 서버/클라이언트 프로토콜 상 value.type (예: drawing, checkbox, text ...)
     * @param raw 서버가 보낸 raw payload (roomState 확장 시 포함). 없을 수 있음.
     */
    fun syncSetControlValue(
        formId: String,
        pageNum: Int,
        value: String,
        ctrlType: String? = null,
        raw: JSONObject? = null,
    )
}