package com.mpps.mobile.frame.utils

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.annotation.Px

/**
 * px ⇄ dp 변환 및 View/Layout 넓이·높이·패딩·마진 동적 처리용 유틸.
 * Activity, Fragment, 어디서든 Context 또는 View를 통해 사용 가능.
 * XML에서는 Data Binding + BindingAdapters 로 동일 기능 사용 (widthDp, heightDp, paddingDp, marginDp).
 */
object DimensionUtils {

    // --- px ⇄ dp 변환 (Context 기준 density 사용) ---

    @JvmStatic
    fun dpToPx(context: Context, dp: Int): Int =
        (dp * context.resources.displayMetrics.density).toInt()

    @JvmStatic
    fun dpToPx(context: Context, dp: Float): Int =
        (dp * context.resources.displayMetrics.density).toInt()

    @JvmStatic
    fun pxToDp(context: Context, @Px px: Int): Float =
        px / context.resources.displayMetrics.density

    @JvmStatic
    fun pxToDp(context: Context, @Px px: Float): Float =
        px / context.resources.displayMetrics.density

    // --- View 넓이/높이 (동적 설정) ---

    /** View 넓이를 dp 값으로 설정. */
    @JvmStatic
    fun setWidthDp(view: View, dp: Int) {
        view.layoutParams = (view.layoutParams ?: ViewGroup.LayoutParams(0, 0)).apply {
            width = dpToPx(view.context, dp)
        }
    }

    /** View 높이를 dp 값으로 설정. */
    @JvmStatic
    fun setHeightDp(view: View, dp: Int) {
        view.layoutParams = (view.layoutParams ?: ViewGroup.LayoutParams(0, 0)).apply {
            height = dpToPx(view.context, dp)
        }
    }

    /** View 넓이·높이를 dp 값으로 한 번에 설정. */
    @JvmStatic
    fun setSizeDp(view: View, widthDp: Int, heightDp: Int) {
        view.layoutParams = (view.layoutParams ?: ViewGroup.LayoutParams(0, 0)).apply {
            width = dpToPx(view.context, widthDp)
            height = dpToPx(view.context, heightDp)
        }
    }

    /** View 넓이를 px 값으로 설정. */
    @JvmStatic
    fun setWidthPx(view: View, @Px px: Int) {
        view.layoutParams = (view.layoutParams ?: ViewGroup.LayoutParams(0, 0)).apply {
            width = px
        }
    }

    /** View 높이를 px 값으로 설정. */
    @JvmStatic
    fun setHeightPx(view: View, @Px px: Int) {
        view.layoutParams = (view.layoutParams ?: ViewGroup.LayoutParams(0, 0)).apply {
            height = px
        }
    }

    // --- View 패딩 (동적 설정) ---

    /** View 패딩을 dp 값으로 설정 (left, top, right, bottom). */
    @JvmStatic
    fun setPaddingDp(view: View, leftDp: Int, topDp: Int, rightDp: Int, bottomDp: Int) {
        val c = view.context
        view.setPadding(
            dpToPx(c, leftDp),
            dpToPx(c, topDp),
            dpToPx(c, rightDp),
            dpToPx(c, bottomDp)
        )
    }

    /** View 패딩을 동일 dp 값으로 네 방향 설정. */
    @JvmStatic
    fun setPaddingDp(view: View, dp: Int) {
        setPaddingDp(view, dp, dp, dp, dp)
    }

    /** View 패딩을 px 값으로 설정. */
    @JvmStatic
    fun setPaddingPx(view: View, @Px left: Int, @Px top: Int, @Px right: Int, @Px bottom: Int) {
        view.setPadding(left, top, right, bottom)
    }

    // --- View 마진 (LayoutParams 가 MarginLayoutParams 인 경우) ---

    /** View 마진을 dp 값으로 설정. 부모가 MarginLayoutParams 를 쓰지 않으면 no-op. */
    @JvmStatic
    fun setMarginDp(view: View, leftDp: Int, topDp: Int, rightDp: Int, bottomDp: Int) {
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val c = view.context
        lp.setMargins(
            dpToPx(c, leftDp),
            dpToPx(c, topDp),
            dpToPx(c, rightDp),
            dpToPx(c, bottomDp)
        )
        view.layoutParams = lp
    }

    /** View 마진을 동일 dp 값으로 네 방향 설정. */
    @JvmStatic
    fun setMarginDp(view: View, dp: Int) {
        setMarginDp(view, dp, dp, dp, dp)
    }

    /** View 마진을 px 값으로 설정. */
    @JvmStatic
    fun setMarginPx(
        view: View,
        @Px left: Int,
        @Px top: Int,
        @Px right: Int,
        @Px bottom: Int
    ) {
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        lp.setMargins(left, top, right, bottom)
        view.layoutParams = lp
    }
}

// --- Kotlin 확장 함수 (Activity/Fragment 등 소스에서 view.setWidthDp(12) 형태로 사용) ---

fun View.setWidthDp(dp: Int) = DimensionUtils.setWidthDp(this, dp)
fun View.setHeightDp(dp: Int) = DimensionUtils.setHeightDp(this, dp)
fun View.setSizeDp(widthDp: Int, heightDp: Int) = DimensionUtils.setSizeDp(this, widthDp, heightDp)
fun View.setPaddingDp(dp: Int) = DimensionUtils.setPaddingDp(this, dp)
fun View.setPaddingDp(leftDp: Int, topDp: Int, rightDp: Int, bottomDp: Int) =
    DimensionUtils.setPaddingDp(this, leftDp, topDp, rightDp, bottomDp)

fun View.setMarginDp(dp: Int) = DimensionUtils.setMarginDp(this, dp)
fun View.setMarginDp(leftDp: Int, topDp: Int, rightDp: Int, bottomDp: Int) =
    DimensionUtils.setMarginDp(this, leftDp, topDp, rightDp, bottomDp)
