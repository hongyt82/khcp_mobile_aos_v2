package com.pels.mobile.datas

import androidx.annotation.Px

/**
 * View/Layout 의 수치·위치 정보 (px). 읽기 및 ViewLayoutUtils.applyToView 반영용.
 */
data class ViewLayoutInfo(
    @param:Px val widthPx: Int,
    @param:Px val heightPx: Int,
    @param:Px val paddingLeftPx: Int,
    @param:Px val paddingTopPx: Int,
    @param:Px val paddingRightPx: Int,
    @param:Px val paddingBottomPx: Int,
    @param:Px val marginLeftPx: Int,
    @param:Px val marginTopPx: Int,
    @param:Px val marginRightPx: Int,
    @param:Px val marginBottomPx: Int,
    @param:Px val locationOnScreenX: Int,
    @param:Px val locationOnScreenY: Int,
    @param:Px val leftOnScreen: Int,
    @param:Px val topOnScreen: Int,
    @param:Px val rightOnScreen: Int,
    @param:Px val bottomOnScreen: Int,
    val layoutParamWidth: Int,
    val layoutParamHeight: Int
) {
    /** 넓이·높이만 px로 변경한 복사본. applyToView 시 layoutParamWidth/Height 도 동일 값으로 설정. */
    fun copySize(@Px widthPx: Int, @Px heightPx: Int) = copy(
        widthPx = widthPx,
        heightPx = heightPx,
        layoutParamWidth = widthPx,
        layoutParamHeight = heightPx
    )

    /** 패딩만 변경한 복사본. */
    fun copyPadding(
        @Px left: Int = paddingLeftPx,
        @Px top: Int = paddingTopPx,
        @Px right: Int = paddingRightPx,
        @Px bottom: Int = paddingBottomPx
    ) = copy(
        paddingLeftPx = left,
        paddingTopPx = top,
        paddingRightPx = right,
        paddingBottomPx = bottom
    )

    /** 마진만 변경한 복사본. */
    fun copyMargin(
        @Px left: Int = marginLeftPx,
        @Px top: Int = marginTopPx,
        @Px right: Int = marginRightPx,
        @Px bottom: Int = marginBottomPx
    ) = copy(
        marginLeftPx = left,
        marginTopPx = top,
        marginRightPx = right,
        marginBottomPx = bottom
    )
}

/**
 * View/Layout 정보의 dp 버전. 표시·계산용 읽기 전용.
 */
data class ViewLayoutInfoDp(
    val widthDp: Float,
    val heightDp: Float,
    val paddingLeftDp: Float,
    val paddingTopDp: Float,
    val paddingRightDp: Float,
    val paddingBottomDp: Float,
    val marginLeftDp: Float,
    val marginTopDp: Float,
    val marginRightDp: Float,
    val marginBottomDp: Float,
    val locationOnScreenXDp: Float,
    val locationOnScreenYDp: Float,
    val leftOnScreenDp: Float,
    val topOnScreenDp: Float,
    val rightOnScreenDp: Float,
    val bottomOnScreenDp: Float
)
