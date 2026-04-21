package com.pels.mobile.frame.utils

import android.text.InputFilter

/**
 * EditText 등에 적용할 InputFilter 유틸.
 * 여러 화면에서 공통으로 사용할 수 있도록 제공한다.
 */
object InputFilterUtils {

    /** 숫자, 영문 대소문자, 한글(음절·자모·호환·확장)만 허용하는 정규식. isAllowedChar 규칙과 동일. */
    private val allowedRegex = Regex(
        "^[0-9A-Za-z" +
            "\\uAC00-\\uD7A3" +  // 한글 음절
            "\\u1100-\\u11FF" +  // 한글 자모
            "\\u3130-\\u318F" +  // 한글 호환 자모
            "\\uA960-\\uA97F" +  // 한글 자모 확장-A
            "\\uD7B0-\\uD7FF" +  // 한글 자모 확장-B
            "]*$"
    )

    /**
     * 정규식으로 검사: 숫자·영문·한글만 포함하면 true.
     * null·빈 문자열은 허용(유효한 값으로 간주).
     */
    fun isValidAlphanumericHangulByRegex(s: CharSequence?): Boolean {
        if (s == null || s.isEmpty()) return true
        return allowedRegex.matches(s)
    }

    private fun isAllowedChar(c: Char): Boolean =
        c in '0'..'9' || c in 'a'..'z' || c in 'A'..'Z' ||
            (c in '\uAC00'..'\uD7A3') ||  // 한글 음절 (가-힣)
            (c in '\u1100'..'\u11FF') ||  // 한글 자모
            (c in '\u3130'..'\u318F') ||  // 한글 호환 자모 (ㄱ-ㅎ, ㅏ-ㅣ 등)
            (c in '\uA960'..'\uA97F') ||  // 한글 자모 확장-A
            (c in '\uD7B0'..'\uD7FF')    // 한글 자모 확장-B

    /**
     * 숫자, 한글(음절·자모), 영문 대소문자만 허용. 특수문자·공백 등은 입력 불가.
     * 문서검색 등 입력란에 공통 적용용.
     */
    val allowedAlphanumericHangul: InputFilter = InputFilter { source, start, end, _, _, _ ->
        val segment = source.subSequence(start, end).toString()
        val filtered = buildString {
            segment.forEach { c -> if (isAllowedChar(c)) append(c) }
        }
        if (filtered.length == segment.length) null else filtered
    }

    /**
     * 특수문자 입력 시 [onReject] 콜백을 호출하는 필터.
     * 에러 메시지 표시 등에 사용.
     */
    fun allowedAlphanumericHangulWithCallback(onReject: () -> Unit): InputFilter =
        InputFilter { source, start, end, _, _, _ ->
            val segment = source.subSequence(start, end).toString()
            val filtered = buildString {
                segment.forEach { c -> if (isAllowedChar(c)) append(c) }
            }
            if (filtered.length == segment.length) null
            else {
                onReject()
                filtered
            }
        }

    /** 숫자, 한글, 영문만 포함 여부. 에러 메시지 숨김 판단용. */
    fun containsOnlyAlphanumericHangul(s: CharSequence?): Boolean {
        if (s == null) return true
        return s.all(::isAllowedChar)
    }
}
