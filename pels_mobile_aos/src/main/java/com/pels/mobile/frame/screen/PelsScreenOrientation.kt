package com.pels.mobile.frame.screen

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo

/**
 * 화면 방향 상수 및 Activity 적용 유틸.
 * 필요한 곳에서 [applyPortrait] 또는 상수를 가져다 사용.
 */
object PelsScreenOrientation {

    /** 세로 고정 (ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) */
    const val PORTRAIT: Int = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

    /** 가로 고정 (ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) */
    const val LANDSCAPE: Int = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

    /** 센서 따라 회전 (ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) */
    val UNSPECIFIED: Int = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

    /**
     * Activity 를 세로로 고정. onCreate 등에서 호출.
     * 린트 경고는 내부에서 억제.
     */
    @SuppressLint("SourceLockedOrientationActivity")
    fun applyPortrait(activity: Activity) {
        activity.requestedOrientation = PORTRAIT
    }

    /**
     * Activity 를 가로로 고정. onCreate 등에서 호출.
     * 린트 경고는 내부에서 억제.
     */
    @SuppressLint("SourceLockedOrientationActivity")
    fun applyLandScape(activity: Activity) {
        activity.requestedOrientation = LANDSCAPE
    }
}
