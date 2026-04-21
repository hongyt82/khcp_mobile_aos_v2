package com.pels.mobile.frame.utils

/**
 * 특정 문자열 마스킹
 * 문자열 전체 중 몇자리는 * 로 마스킹 처리 할때 사용.
 */
object MaskingUtils {

    /**
     * 문자열 뒤에서 [maskCount] 자리만 `*` 로 마스킹한다.
     *
     * 예:
     * - ("01012345678", 4) -> "0101234****"
     * - ("ABCD", 10) -> "****"
     *
     * @param input 원본 문자열 (null 이면 null 반환)
     * @param maskCount 뒤에서 마스킹할 글자 수 (0 이하이면 원본 그대로 반환)
     * @param maskChar 마스킹 문자 (기본 '*')
     */
    fun maskTail(
        input: String?, maskCount: Int, maskChar: Char = '*'
    ): String? {
        if (input == null) return null
        if (maskCount <= 0) return input
        if (input.isEmpty()) return input

        val len = input.length
        val count = maskCount.coerceAtMost(len)
        val visibleLen = (len - count).coerceAtLeast(0)

        return buildString(len) {
            append(input.take(visibleLen))
            repeat(count) { append(maskChar) }
        }
    }

    /**
     * 문자열에서 [startIndex] ~ [endIndexExclusive) 구간을 `*` 로 마스킹한다.
     *
     * - 인덱스는 0 기반.
     * - 범위를 벗어나면 자동으로 문자열 길이 내로 보정한다.
     *
     * 예:
     * - ("abcdef", 2, 5) -> "ab***f"
     */
    fun maskRange(
        input: String?, startIndex: Int, endIndexExclusive: Int, maskChar: Char = '*'
    ): String? {
        if (input == null) return null
        if (input.isEmpty()) return input

        val len = input.length
        val start = startIndex.coerceIn(0, len)
        val end = endIndexExclusive.coerceIn(0, len)
        if (end <= start) return input

        return buildString(len) {
            append(input.take(start))
            repeat(end - start) { append(maskChar) }
            append(input.substring(end, len))
        }
    }
}