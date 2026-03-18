package com.pels.mobile.api.data.dto.request

/**
 * PRSTS_CFY 상태값.
 *
 * - R: 준비
 * - F: 수행
 * - C: 완료
 */
enum class PelsPrstsCfy(val code: String) {
    Ready("R"),
    Performing("F"),
    Completed("C")
}

