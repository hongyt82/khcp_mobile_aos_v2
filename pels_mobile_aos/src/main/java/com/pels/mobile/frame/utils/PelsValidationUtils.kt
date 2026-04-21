package com.pels.mobile.frame.utils

import android.text.InputFilter

/**
 * 입력값 Validation 유틸.
 *
 * - 공용 필터/정규식 검증을 한 곳에서 관리한다.
 */
object PelsValidationUtils {

    private val alphaNumericRegex = Regex("^[A-Za-z0-9]+$")

    /**
     * 영문(대/소문자) + 숫자만 허용하는 InputFilter.
     *
     * - 허용되지 않는 문자는 입력 시 제거된다.
     */
    fun alphaNumericOnlyFilter(): InputFilter = InputFilter { source, start, end, _, _, _ ->
        if (source == null) return@InputFilter null
        val out = StringBuilder()
        for (i in start until end) {
            val ch = source[i]
            if (ch.isLetterOrDigit()) out.append(ch)
        }
        val filtered = out.toString()
        if (filtered.length == end - start) null else filtered
    }

    /**
     * 공란이 아니면서, 영문(대/소문자) + 숫자만으로 구성되어 있는지 검사.
     */
    fun isNonBlankAlphaNumeric(value: String): Boolean {
        val v = value.trim()
        if (v.isEmpty()) return false
        return alphaNumericRegex.matches(v)
    }
}

