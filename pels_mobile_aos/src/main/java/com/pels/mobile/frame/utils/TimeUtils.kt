package com.pels.mobile.frame.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 단말에서 시간을 발췌할때 사용하는 Util
 */
object TimeUtils {

    /**
     * 앱 전반에서 사용할 기본 날짜/시간 표기 포맷.
     *
     * 예: 2026-02-12 16:37
     */
    const val DEFAULT_DATE_TIME_PATTERN: String = "yyyy-MM-dd HH:mm"

    private val defaultFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern(DEFAULT_DATE_TIME_PATTERN)

    /** 단말 현재 시각 epoch millis */
    fun nowEpochMillis(): Long = System.currentTimeMillis()

    /** 단말 현재 시각을 [DEFAULT_DATE_TIME_PATTERN] 으로 포맷 */
    fun nowFormatted(
        zoneId: ZoneId = ZoneId.systemDefault(),
        formatter: DateTimeFormatter = defaultFormatter
    ): String = formatEpochMillis(nowEpochMillis(), zoneId, formatter)

    /** epoch millis 를 [DEFAULT_DATE_TIME_PATTERN] 으로 포맷 */
    fun formatEpochMillis(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        formatter: DateTimeFormatter = defaultFormatter
    ): String {
        if (epochMillis <= 0L) return ""
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        return formatter.format(zdt)
    }
}