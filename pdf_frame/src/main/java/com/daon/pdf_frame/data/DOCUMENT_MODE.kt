package com.daon.pdf_frame.data

enum class DOCUMENT_MODE {
    /**
     * 읽기 모드
     * 모든 컴포넌트 읽기만 가능
     */
    READ_ONLY,

    /**
     * 확인자 모드
     * 확인자 컴포넌트만 조작 가능
     */
    CHECKER_MODE,

    /**
     * 입회자 모드
     * 입회자 컴포넌트만 조작 가능
     */
    WITNESS_MODE,

    /**
     * 수행자 모드
     * 확인자 / 수행자 제외 모든 컴포넌트 조작 가능
     */
    PERFORMER_MODE;
}
