package com.pels.mobile.utils

import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.text.Spannable
import android.text.SpannableString
import android.text.style.AbsoluteSizeSpan

/**
 * 필터 입력·정렬 스피너를 "데이터 로드 전에는 비활성 + 안내 표시"로 공통 제어하는 헬퍼.
 *
 * - 데이터 없음: 필터·정렬 비활성화, 안내 문구 표시, 필터 힌트를 "비활성 안내"로 변경.
 * - 데이터 있음: 필터·정렬 활성화, 안내 숨김, 필터 힌트 복원.
 * - 비활성 상태에서 필터란 터치 시 토스트로 안내 메시지 표시(선택).
 *
 * 사용: [attach]로 뷰와 문구를 설정한 뒤, 데이터 유무가 바뀔 때마다 [updateState] 호출.
 */
class FilterSortNoticeHelper(
    private val filterEditText: EditText,
    private val sortSpinner: Spinner,
    private val noticeTextView: TextView
) {
    private var noticeText: CharSequence = ""
    private var filterHintDisabled: CharSequence = ""
    private var filterHintEnabled: CharSequence = ""
    private var toastOnDisabledTap: CharSequence? = null
    /** 힌트 글자 크기(sp). 설정 시 힌트만 작게 표시되어 잘리지 않게 함. null이면 기본 크기. */
    private var hintTextSizeSp: Float? = null

    /**
     * 안내 문구(데이터 없을 때 표시).
     */
    fun setNoticeText(text: CharSequence): FilterSortNoticeHelper {
        noticeText = text
        noticeTextView.text = text
        return this
    }

    /**
     * 필터 힌트: 비활성 시 / 활성 시.
     */
    fun setFilterHints(disabled: CharSequence, enabled: CharSequence): FilterSortNoticeHelper {
        filterHintDisabled = disabled
        filterHintEnabled = enabled
        return this
    }

    /**
     * 힌트 텍스트만 작은 글자 크기(sp)로 표시. 설정 시 잘리지 않게 보이도록 함. null이면 EditText 기본 크기 사용.
     */
    fun setHintTextSizeSp(sizeSp: Float?): FilterSortNoticeHelper {
        hintTextSizeSp = sizeSp
        return this
    }

    /**
     * 비활성 상태에서 필터란 터치 시 표시할 토스트 문구. null이면 토스트 없음.
     */
    fun setToastOnDisabledTap(message: CharSequence?): FilterSortNoticeHelper {
        toastOnDisabledTap = message
        if (message != null) {
            filterEditText.setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_UP && !v.isEnabled) {
                    Toast.makeText(v.context, message, Toast.LENGTH_SHORT).show()
                    true
                } else false
            }
        } else {
            filterEditText.setOnTouchListener(null)
        }
        return this
    }

    /**
     * 데이터 유무에 따라 필터·정렬 활성/비활성, 안내 표시/숨김, 필터 힌트 갱신.
     */
    fun updateState(hasData: Boolean) {
        filterEditText.isEnabled = hasData
        sortSpinner.isEnabled = hasData
        val hint = if (hasData) filterHintEnabled else filterHintDisabled
        if (hintTextSizeSp != null) {
            val spannable = SpannableString(hint)
            val px = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                hintTextSizeSp!!,
                filterEditText.resources.displayMetrics
            ).toInt()
            spannable.setSpan(AbsoluteSizeSpan(px), 0, spannable.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            filterEditText.hint = spannable
        } else {
            filterEditText.hint = hint
        }
        noticeTextView.visibility = if (hasData) View.GONE else View.VISIBLE
    }

    companion object {
        /**
         * [include_filter_sort_notice_row] 인클루드 루트에 대해 헬퍼를 생성하고 문구를 설정.
         * 반환된 헬퍼에 [updateState]만 호출하면 됨.
         *
         * @param includeRoot [include_filter_sort_notice_row]의 루트 뷰 (layoutFilterSortNoticeRoot)
         * @param noticeText 데이터 없을 때 표시할 안내 문구
         * @param filterHintDisabled 비활성 시 필터 힌트
         * @param filterHintEnabled 활성 시 필터 힌트
         * @param toastOnDisabledTap 비활성 시 필터란 터치 토스트 (null 가능)
         * @param hintTextSizeSp 힌트만 작게 표시할 글자 크기(sp). null이면 기본 크기
         */
        @JvmStatic
        fun attach(
            includeRoot: View,
            noticeText: CharSequence,
            filterHintDisabled: CharSequence,
            filterHintEnabled: CharSequence,
            toastOnDisabledTap: CharSequence? = null,
            hintTextSizeSp: Float? = null
        ): FilterSortNoticeHelper {
            val et = includeRoot.findViewById<EditText>(com.pels.mobile.R.id.etFilterName)
            val spinner = includeRoot.findViewById<Spinner>(com.pels.mobile.R.id.spinnerSort)
            val tvNotice = includeRoot.findViewById<TextView>(com.pels.mobile.R.id.tvNotice)
            return FilterSortNoticeHelper(et, spinner, tvNotice)
                .setNoticeText(noticeText)
                .setFilterHints(filterHintDisabled, filterHintEnabled)
                .setToastOnDisabledTap(toastOnDisabledTap)
                .setHintTextSizeSp(hintTextSizeSp)
        }
    }
}
