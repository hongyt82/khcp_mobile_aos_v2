package com.pels.mobile.frame.network

/**
 * 단말 네트워크 상태 (5G/4G 무선망 등).
 * 헤더 우측 표시 색상 및 기타 UI에서 Observing 시 사용.
 */
enum class PelsNetworkState {
    /** 네트워크 양호 (연결·검증됨) → 초록 */
    GOOD,

    /** 통신 두절·차단 (연결 없음) → 빨강 */
    BLOCKED,

    /** 신호 약함·제한적 연결 (검증 안 됨 등) → 노랑 */
    WEAK,

    /** 미확인 (감지 전 또는 알 수 없음) → 회색 */
    UNKNOWN
}
