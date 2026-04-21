package com.pels.mobile.frame.utils

import android.app.Activity
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.ColorRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.pels.mobile.R

/**
 * Status bar 색상·아이콘 스타일 적용 유틸.
 * 테마만으로 반영되지 않는 기기에서 코드로 강제 적용할 때 사용.
 * Android 15(API 35) 이상에서는 edge-to-edge 방식으로 status bar 영역에 색을 그림.
 */
object PelsStatusBarUtil {

    private const val TAG_STATUS_BAR_VIEW = "StatusBarUtil"

    /**
     * Main/Login 화면용 스타일 적용: 파란색 배경(#1976D2), 흰색 아이콘.
     */
    @JvmStatic
    fun applyMainStyle(activity: AppCompatActivity) {
        apply(
            activity = activity,
            colorResId = R.color.status_bar_main,
            lightStatusBarIcons = false
        )
    }

    /**
     * 리소스 색상과 아이콘 밝기로 Status bar 적용.
     *
     * @param activity Activity (window·context용)
     * @param colorResId status bar 배경 색상 리소스 (예: R.color.status_bar_main)
     * @param lightStatusBarIcons true: 검정 아이콘, false: 흰색 아이콘
     */
    @JvmStatic
    fun apply(
        activity: Activity,
        @ColorRes colorResId: Int,
        lightStatusBarIcons: Boolean
    ) {
        val color = ContextCompat.getColor(activity, colorResId)
        applyWithColor(activity, color, lightStatusBarIcons)
    }

    /**
     * 색상값과 아이콘 밝기로 Status bar 적용.
     * API 35+ 에서는 [window.statusBarColor] 대신 edge-to-edge + 상단 뷰로 색상 표시.
     *
     * @param activity Activity (window용)
     * @param color status bar 배경 색상 (ARGB)
     * @param lightStatusBarIcons true: 검정 아이콘, false: 흰색 아이콘
     */
    @JvmStatic
    fun applyWithColor(
        activity: Activity,
        color: Int,
        lightStatusBarIcons: Boolean
    ) {
        val window = activity.window
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = lightStatusBarIcons

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            applyStatusBarColorEdgeToEdge(activity, color)
        } else {
            @Suppress("DEPRECATION")
            window.statusBarColor = color
        }
    }

    /**
     * Android 15(API 35)+: edge-to-edge 설정 후 content 상단에 status bar 높이만큼 색상 뷰 추가.
     * 뷰를 마지막 자식으로 추가하여 루트 콘텐츠 위에 그려지도록 해 파란색이 보이게 한다.
     */
    private fun applyStatusBarColorEdgeToEdge(activity: Activity, color: Int) {
        val window = activity.window
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val content = window.decorView.findViewById<ViewGroup>(android.R.id.content)

        ViewCompat.setOnApplyWindowInsetsListener(content) { _, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            var barView = content.findViewWithTag<View>(TAG_STATUS_BAR_VIEW)
            if (barView == null) {
                barView = View(activity).apply {
                    tag = TAG_STATUS_BAR_VIEW
                    setBackgroundColor(color)
                }
                content.addView(
                    barView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        statusBars.top
                    ).apply { gravity = Gravity.TOP }
                )
            } else {
                barView.updateLayoutParams<FrameLayout.LayoutParams> {
                    height = statusBars.top
                }
            }
            insets
        }
        ViewCompat.requestApplyInsets(content)
    }
}
