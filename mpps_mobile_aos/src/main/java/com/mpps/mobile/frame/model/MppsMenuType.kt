package com.mpps.mobile.frame.model

/**
 * 전역적으로 사용되는 메뉴 타입 정의
 */
enum class MppsMenuType {
    // 대시보드
    DASH_BOARD, //대시보드
    NOTICE, //공지사항
    Improvement, //개선사항

    Archive, //자료실

    // 정주기시험
    PeriodicInspect,
    PeriodicResult,

    // 점검지A
    InspectionA,

    // 점검지B
    InspectionB
}
