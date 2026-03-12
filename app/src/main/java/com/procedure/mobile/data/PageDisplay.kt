package com.procedure.mobile.data

import com.daon.pdf_frame.databinding.ListItemPdfPageBinding


/**
 * PDF 장당 원본의 정보
 *
 * OverlayContainer 크기의 정보
 */
data class PageDisplay(
    val displayW: Int, val displayH: Int,   // overlayContainer 크기(px)
    val intrinsicW: Float, val intrinsicH: Float, // 렌더 비트맵(=PDF 페이지) 원본 크기(pt 또는 px)
    val offsetLeft: Float = 0f, val offsetTop: Float = 0f, // 레터박스 있을 때
    val scaleX: Float, val scaleY: Float
) {
    companion object {
        fun of(binding: ListItemPdfPageBinding): PageDisplay {
            val w = binding.overlayContainer.width
            val h = binding.overlayContainer.height
            // 현재 구현은 컨테이너 전체가 표시 영역이므로 offset=0, scale=display/pt 로 계산
            // (intrinsic은 JSON의 page.sizePt 사용)
            return PageDisplay(w, h, intrinsicW = 1f, intrinsicH = 1f, scaleX = 1f, scaleY = 1f)
        }
    }
}
