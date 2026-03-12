package com.pels.mobile.views

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatEditText

/**
 * 실시간으로 입력 텍스트가 [searchWord]와 일치하는지 판별하는 EditText.
 *
 * - 입력이 바뀔 때마다 현재 텍스트와 [searchWord]를 비교해 일치하면 true, 아니면 false.
 * - 결과는 [isMatch]로 읽거나 [onMatchResult] 콜백으로 전달.
 * - 레이아웃 boundary 안에 배치하며, 크기/재그리기는 일반 View와 동일해 라이프사이클·다시 그리기 이슈 없음.
 * - 넓이·높이: XML에서 [android:layout_width], [android:layout_height] 로 지정 (match_parent, wrap_content, 또는 dp 값).
 *   레이아웃 boundary 안에 배치하면 그 안에 맞춰 측정·배치되며, 재측정은 일반 View와 동일해 라이프사이클로 인한 깜빡임 없음.
 */
class PelsSearchMatchEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.editTextStyle
) : AppCompatEditText(context, attrs, defStyleAttr) {

    /** 검색 대상 단어. 이 값과 입력 텍스트가 일치하면 [isMatch] == true */
    var searchWord: String = ""
        set(value) {
            if (field == value) return
            field = value
            updateMatchState()
        }

    /** 대소문자 구분 없이 비교할지 여부 */
    var matchCaseInsensitive: Boolean = false

    /** 일치 결과 콜백 (실시간, 결과가 바뀔 때만 호출) */
    var onMatchResult: ((Boolean) -> Unit)? = null

    /** 현재 입력이 [searchWord]와 일치하면 true */
    val isMatch: Boolean
        get() = computeMatch()

    private var lastNotifiedMatch: Boolean? = null

    private val textWatcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            updateMatchState()
        }
    }

    init {
        addTextChangedListener(textWatcher)
    }

    /** 검색어를 설정하고 현재 입력과 비교해 결과만 갱신 (입력 텍스트는 변경하지 않음) */
    fun setSearchWordAndUpdate(word: String) {
        searchWord = word
    }

    private fun computeMatch(): Boolean {
        if (searchWord.isEmpty()) return false
        val input = text?.toString() ?: ""
        return if (matchCaseInsensitive) {
            input.equals(searchWord, ignoreCase = true)
        } else {
            input == searchWord
        }
    }

    private fun updateMatchState() {
        val match = computeMatch()
        if (lastNotifiedMatch != match) {
            lastNotifiedMatch = match
            onMatchResult?.invoke(match)
        }
    }

}
