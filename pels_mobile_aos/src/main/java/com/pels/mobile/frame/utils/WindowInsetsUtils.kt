package com.pels.mobile.frame.utils

import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowManager

/**
 * 키보드(IME) 표시 시 레이아웃 조정을 위한 WindowInsets 유틸.
 * 다이얼로그·액티비티 등에서 공통 사용.
 */
object WindowInsetsUtils {

    /**
     * API 30+: 루트 뷰에 IME insets를 반영해 하단 패딩으로 적용한다.
     * SOFT_INPUT_ADJUST_RESIZE 대체용. [setupWindowForKeyboardResize]와 함께 사용한다.
     * API 30 미만에서는 아무 동작도 하지 않는다.
     */
    fun applyImeInsetsToView(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.setOnApplyWindowInsetsListener { v, insets ->
                val ime = insets.getInsets(WindowInsets.Type.ime())
                v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, ime.bottom)
                insets
            }
            view.requestApplyInsets()
        }
    }

    /**
     * 다이얼로그/윈도우에서 키보드 노출 시 리사이즈되도록 설정한다.
     * API 30+: setDecorFitsSystemWindows(false).
     * API 30 미만: setSoftInputMode(SOFT_INPUT_ADJUST_RESIZE).
     */
    fun setupWindowForKeyboardResize(window: Window) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
    }
}
