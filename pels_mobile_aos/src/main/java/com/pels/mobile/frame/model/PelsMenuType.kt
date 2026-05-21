package com.pels.mobile.frame.model

/**
 * 전역적으로 사용되는 메뉴 타입 정의
 */
enum class PelsMenuType {
    // 문서검색(SAP) 소분류
    SAP_SEARCH,
    DOC_OPERATING,
    DOC_GUIDE,
    DOC_PARTNER,
    DOC_ETC_FILE_LIST, //수행자가 직접올린 pdf리스트
    DOC_DRAWING,

    DOC_MYDOCS,

    // 내 문서 소분류
    MY_PENDING,
    MY_IN_PROGRESS,
    MY_COMPLETED,

    // 오더검색 소분류
    ORDER_INPUT,
    MY_ORDER,

    // 기타양식 소분류
    CUSTOM1,
    CUSTOM2,
    CUSTOM3
}
