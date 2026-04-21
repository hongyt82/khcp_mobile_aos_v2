package com.pels.mobile.frame.utils

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText

/**
 * IME(키보드) 액션·표시 연동 유틸.
 * 여러 화면에서 공통으로 사용할 수 있도록 제공한다.
 */
object ImeUtils {

    /**
     * 지정한 뷰에 포커스를 주고 소프트 키보드를 올린다.
     * 로그인 화면 등 최초 진입 시 입력란 포커스·키패드 자동 표시에 사용.
     */
    fun showKeyboard(activity: Activity, view: View) {
        view.requestFocus()
        val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
    }

    /**
     * 소프트 키보드를 내린다. 포커스된 뷰 또는 윈도우에 대해 동작하며,
     * 드로어 열기·화면 전환 등에서 공통으로 호출하면 된다.
     */
    fun hideKeyboard(activity: Activity) {
        val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        val view = activity.currentFocus ?: activity.window.decorView
        imm.hideSoftInputFromWindow(view.windowToken, 0)
        activity.currentFocus?.clearFocus()
    }

    /**
     * EditText에서 키보드 "검색" 액션(IME_ACTION_SEARCH) 시 [onSearch] 콜백을 실행하도록 연결한다.
     * 레이아웃에서 해당 EditText에 android:imeOptions="actionSearch" 설정이 필요하다.
     */
    fun attachSearchAction(editText: EditText, onSearch: () -> Unit) {
        editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                onSearch()
                true
            } else false
        }
    }
}
