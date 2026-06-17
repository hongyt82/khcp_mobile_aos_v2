package com.pels.mobile.api.retrofit.config

import com.pels.mobile.frame.config.PelsGlobalConfig

/**
 * API 레이어 전역 설정.
 * Base URL, 타임아웃, 재시도, 디버그 로깅, Dummy 모드를 담당한다.
 * Base URL은 [PelsGlobalConfig.PELS_API_URL] 에 따라 적용된다.
 */
object PelsApiConfig {

    /** 서버 Base URL (끝에 / 포함 권장). Debug/Release 모드에 따라 [PelsGlobalConfig.PELS_API_URL] 사용. */
    var baseUrl: String
        get() = PelsGlobalConfig.getPelsAipUrl()
        set(value) { PelsGlobalConfig.setPelsApiUrlForCurrentMode(value) }

    /** 연결 타임아웃 (ms) */
    var connectTimeoutMs: Long = 20_000L

    /** 읽기 타임아웃 (ms) */
    var readTimeoutMs: Long = 300_000L

    /** 쓰기 타임아웃 (ms) */
    var writeTimeoutMs: Long = 300_000L

    var apiCallTimeOut: Long = 40_000L

    /** 요청/응답 디버그 로깅 (로그캣에서 API 스펙 확인용) */
    var debugLogging: Boolean = true

    /** Dummy 모드: true 이면 [PelsDummyResponseRegistry] 등록 응답으로 ByPass */
    var dummyMode: Boolean = false

    /** 재시도 최대 횟수 (첫 요청 제외, 0 = 재시도 없음) */
    var retryMaxCount: Int = 2

    /** 재시도 대기 시간 (ms) */
    var retryDelayMs: Long = 1_000L
}
