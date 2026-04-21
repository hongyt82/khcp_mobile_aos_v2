package com.pels.mobile.frame.utils

import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import com.pels.mobile.datas.ViewLayoutInfo
import com.pels.mobile.datas.ViewLayoutInfoDp

/**
 * 기존 View/Layout 의 넓이·높이·패딩·마진·화면상 위치 등을 읽고,
 * 해당 정보 기준으로 화면에 그리거나 특정 순간 수치/배치를 변경해 반영하기 위한 공용 유틸.
 *
 * - [getViewLayoutInfo]: 현재 View의 레이아웃 정보 읽기
 * - [applyToView]: 읽은 정보(또는 수정한 정보)를 View에 반영
 * - [runAfterLayout]: 레이아웃 완료 후 특정 순간에 콜백 실행 (읽기/변경 반영용)
 * - [updateLayout]: 읽기 → 수정 → 반영을 한 번에 처리
 */
object ViewLayoutUtils {

    /**
     * 레이아웃 완료 후 한 번만 실행. 넓이/높이/위치가 확정된 뒤 읽기·변경 반영 시 사용.
     */
    @JvmStatic
    fun runAfterLayout(view: View, action: (View) -> Unit) {
        if (view.isLaidOut) {
            action(view)
            return
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(object :
            ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                view.viewTreeObserver.removeOnGlobalLayoutListener(this)
                action(view)
            }
        })
    }

    /**
     * View의 현재 레이아웃 정보를 읽어 반환. 레이아웃 전이면 measured/params 기준 값.
     */
    @JvmStatic
    fun getViewLayoutInfo(view: View): ViewLayoutInfo {
        val w = if (view.width > 0) view.width else view.measuredWidth
        val h = if (view.height > 0) view.height else view.measuredHeight
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val left = loc[0]
        val top = loc[1]
        val lp = view.layoutParams
        val (marginL, marginT, marginR, marginB) = if (lp is ViewGroup.MarginLayoutParams) {
            intArrayOf(lp.leftMargin, lp.topMargin, lp.rightMargin, lp.bottomMargin)
        } else {
            intArrayOf(0, 0, 0, 0)
        }
        return ViewLayoutInfo(
            widthPx = w.coerceAtLeast(0),
            heightPx = h.coerceAtLeast(0),
            paddingLeftPx = view.paddingLeft,
            paddingTopPx = view.paddingTop,
            paddingRightPx = view.paddingRight,
            paddingBottomPx = view.paddingBottom,
            marginLeftPx = marginL,
            marginTopPx = marginT,
            marginRightPx = marginR,
            marginBottomPx = marginB,
            locationOnScreenX = left,
            locationOnScreenY = top,
            leftOnScreen = left,
            topOnScreen = top,
            rightOnScreen = left + w.coerceAtLeast(0),
            bottomOnScreen = top + h.coerceAtLeast(0),
            layoutParamWidth = lp?.width ?: ViewGroup.LayoutParams.WRAP_CONTENT,
            layoutParamHeight = lp?.height ?: ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    /**
     * [ViewLayoutInfo]를 해당 View에 적용. 넓이·높이·패딩·마진을 한 번에 반영.
     */
    @JvmStatic
    fun applyToView(view: View, info: ViewLayoutInfo) {
        val lp = view.layoutParams ?: ViewGroup.LayoutParams(0, 0)
        lp.width = info.layoutParamWidth
        lp.height = info.layoutParamHeight
        if (lp is ViewGroup.MarginLayoutParams) {
            lp.setMargins(
                info.marginLeftPx,
                info.marginTopPx,
                info.marginRightPx,
                info.marginBottomPx
            )
        }
        view.layoutParams = lp
        view.setPadding(
            info.paddingLeftPx,
            info.paddingTopPx,
            info.paddingRightPx,
            info.paddingBottomPx
        )
    }

    /**
     * 현재 레이아웃 정보를 읽고, [block]으로 수정한 뒤 해당 View에 반영.
     * "특정 순간 자동으로 수치/배치 변경 반영" 시 사용.
     */
    @JvmStatic
    fun updateLayout(view: View, block: ViewLayoutInfo.() -> ViewLayoutInfo) {
        val current = getViewLayoutInfo(view)
        val modified = block(current)
        applyToView(view, modified)
    }

    /**
     * 화면 상의 사각형(bounds) 반환. 다른 View 배치나 오버레이 그리기 시 기준으로 사용.
     */
    @JvmStatic
    fun getBoundsOnScreen(view: View): Rect {
        val info = getViewLayoutInfo(view)
        return Rect(
            info.leftOnScreen,
            info.topOnScreen,
            info.rightOnScreen,
            info.bottomOnScreen
        )
    }

    /**
     * dp 단위로 변환한 레이아웃 정보. 읽기 전용 표시·계산용.
     */
    @JvmStatic
    fun getViewLayoutInfoDp(view: View, context: Context): ViewLayoutInfoDp {
        val px = getViewLayoutInfo(view)
        val density = context.resources.displayMetrics.density
        fun toDp(p: Int) = p / density
        return ViewLayoutInfoDp(
            widthDp = toDp(px.widthPx),
            heightDp = toDp(px.heightPx),
            paddingLeftDp = toDp(px.paddingLeftPx),
            paddingTopDp = toDp(px.paddingTopPx),
            paddingRightDp = toDp(px.paddingRightPx),
            paddingBottomDp = toDp(px.paddingBottomPx),
            marginLeftDp = toDp(px.marginLeftPx),
            marginTopDp = toDp(px.marginTopPx),
            marginRightDp = toDp(px.marginRightPx),
            marginBottomDp = toDp(px.marginBottomPx),
            locationOnScreenXDp = toDp(px.locationOnScreenX),
            locationOnScreenYDp = toDp(px.locationOnScreenY),
            leftOnScreenDp = toDp(px.leftOnScreen),
            topOnScreenDp = toDp(px.topOnScreen),
            rightOnScreenDp = toDp(px.rightOnScreen),
            bottomOnScreenDp = toDp(px.bottomOnScreen)
        )
    }
}

// --- Kotlin 확장 (Activity/Fragment 등에서 view.readLayoutInfo() 형태로 사용) ---

fun View.readLayoutInfo(): ViewLayoutInfo = ViewLayoutUtils.getViewLayoutInfo(this)
fun View.readLayoutInfoDp(context: Context): ViewLayoutInfoDp =
    ViewLayoutUtils.getViewLayoutInfoDp(this, context)

fun View.applyLayoutInfo(info: ViewLayoutInfo) = ViewLayoutUtils.applyToView(this, info)
fun View.updateLayout(block: ViewLayoutInfo.() -> ViewLayoutInfo) =
    ViewLayoutUtils.updateLayout(this, block)

fun View.boundsOnScreen(): Rect = ViewLayoutUtils.getBoundsOnScreen(this)
fun View.runAfterLayout(action: (View) -> Unit) = ViewLayoutUtils.runAfterLayout(this, action)
