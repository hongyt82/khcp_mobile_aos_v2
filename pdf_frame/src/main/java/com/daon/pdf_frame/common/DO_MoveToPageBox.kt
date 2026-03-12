package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class DO_MoveToPageBox  @JvmOverloads constructor(
    context:Context,
    targetPageNo: Int = 0,
    attrs:AttributeSet? = null,
    defStyle: Int = 0
) : View(context, attrs, defStyle) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#e0e0e0")  // 회색선
        style = Paint.Style.STROKE
        strokeWidth = 4f //* resources.displayMetrics.density   // 2dp~4dp 선
    }

    init {
        //setBackgroundResource(R.drawable.pdf_search_highlight_bg)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val y = height - paint.strokeWidth / 2f - 10f*height/30   // 가장 아래선에 맞춰 그리기
        canvas.drawLine(
            0f,
            y,
            width.toFloat(),
            y,
            paint
        )
    }
}